package com.onyxdpi.app.service

import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.IpPrefix
import android.net.LinkProperties
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import com.onyxdpi.app.data.SettingsRepository
import com.onyxdpi.app.dns.LocalDohProxy
import com.onyxdpi.app.model.AppFilterMode
import com.onyxdpi.app.model.OnyxSettings
import com.onyxdpi.app.model.TunnelState
import com.onyxdpi.app.model.TunnelStatus
import com.onyxdpi.app.model.WebsiteFilterMode
import com.onyxdpi.app.nativeengine.ByeDpiBridge
import com.onyxdpi.app.nativeengine.HevTunnelBridge
import com.onyxdpi.app.util.CommandLineSplitter
import com.onyxdpi.app.util.DomainHelper
import com.onyxdpi.app.util.PublicRouteTable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.net.Inet6Address
import java.net.InetAddress
import java.net.ServerSocket

/**
 * Local-only Android VpnService that bridges all selected device traffic through:
 *   Android TUN -> hev-socks5-tunnel (lwIP) -> local ByeDPI engine -> real Wi-Fi/4.5G/5G
 *   plus UDP/53 -> LocalDohProxy (encrypted HTTPS DNS) to defeat Turkish ISP DNS hijacking.
 *
 * Traffic never leaves the device to any remote VPN server: zero speed loss, zero extra ping.
 */
class OnyxTunnelService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var settingsRepo: SettingsRepository

    private var tunInterface: ParcelFileDescriptor? = null
    private var dohProxy: LocalDohProxy? = null
    private var statsJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var connectedSinceMs: Long = 0L
    private var activeSettings: OnyxSettings = OnyxSettings()
    private var isInForeground = false
    private var activeIpv6 = false
    private var startedAtElapsedMs = 0L
    private var handledStartId = 0

    @Volatile
    private var ipv6RecheckJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        settingsRepo = SettingsRepository(applicationContext)
        OnyxNotificationManager.ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                serviceScope.launch {
                    lifecycleMutex.withLock {
                        handledStartId = startId
                        val snapshot = settingsRepo.getSnapshot()
                        stopEngineLocked(showStandbyIfEnabled = snapshot.showNotification)
                        // By id, so a start that arrived meanwhile keeps the service alive
                        stopSelfResult(startId)
                    }
                }
                return START_NOT_STICKY
            }

            ACTION_UPDATE_NOTIFICATION -> {
                val show = intent.getBooleanExtra(EXTRA_SHOW_NOTIFICATION, true)
                serviceScope.launch {
                    lifecycleMutex.withLock {
                        handledStartId = startId
                        if (engineOwner !== this@OnyxTunnelService) {
                            stopSelfResult(startId)
                            return@withLock
                        }
                        activeSettings = activeSettings.copy(showNotification = show)
                        applyNotificationVisibilityLocked(show)
                    }
                }
                return START_STICKY
            }

            ACTION_RESTART -> {
                val mustEnterFg = intent.getBooleanExtra(EXTRA_STARTED_AS_FOREGROUND, false) ||
                    intent.getBooleanExtra(EXTRA_SHOW_NOTIFICATION, true)
                if (mustEnterFg) {
                    enterForegroundLocked(
                        OnyxNotificationManager.buildActiveNotification(
                            this,
                            activeSettings.profile,
                            isConnecting = true
                        )
                    )
                }
                serviceScope.launch {
                    lifecycleMutex.withLock {
                        handledStartId = startId
                        restartEngineLocked(settingsRepo.getSnapshot())
                    }
                }
                return START_STICKY
            }

            // SERVICE_INTERFACE is how Android itself starts an always-on VPN
            ACTION_START, SERVICE_INTERFACE, null -> {
                val mustEnterFg = (intent?.getBooleanExtra(EXTRA_STARTED_AS_FOREGROUND, false) == true) ||
                    (intent?.getBooleanExtra(EXTRA_SHOW_NOTIFICATION, true) ?: true)
                if (mustEnterFg) {
                    enterForegroundLocked(
                        OnyxNotificationManager.buildActiveNotification(
                            this,
                            activeSettings.profile,
                            isConnecting = true
                        )
                    )
                }
                serviceScope.launch {
                    lifecycleMutex.withLock {
                        handledStartId = startId
                        val snapshot = settingsRepo.getSnapshot()
                        if (engineOwner === this@OnyxTunnelService &&
                            TunnelController.state.value.status == TunnelStatus.CONNECTED
                        ) {
                            applyNotificationVisibilityLocked(snapshot.showNotification)
                            return@withLock
                        }
                        startEngineLocked(snapshot)
                    }
                }
                return START_STICKY
            }
        }
        return START_NOT_STICKY
    }

    override fun onRevoke() {
        Log.i(TAG, "VPN permission revoked by system")
        serviceScope.launch {
            lifecycleMutex.withLock {
                val snapshot = settingsRepo.getSnapshot()
                stopEngineLocked(showStandbyIfEnabled = snapshot.showNotification)
                stopSelfResult(handledStartId)
            }
        }
        // No super call: it stops the service at once and would cancel the cleanup above
    }

    override fun onDestroy() {
        unregisterNetworkWatcher()
        serviceScope.cancel()

        // Offload native pthread_join cleanup off the main thread to guarantee zero ANR
        Thread({
            runBlocking {
                lifecycleMutex.withLock {
                    // The engines are process-wide: leave them alone if a newer service owns them
                    if (engineOwner === this@OnyxTunnelService) {
                        releaseEngineLocked()
                        TunnelController.setState(
                            TunnelState(activeProfile = activeSettings.profile)
                        )
                    }
                }
            }
        }, "onyxdpi-cleanup").start()

        super.onDestroy()
    }

    private fun restartEngineLocked(settings: OnyxSettings) {
        // Android 12+ may refuse to re-enter the foreground from the background, so stay in it
        stopEngineLocked(showStandbyIfEnabled = false, keepForeground = true)
        startEngineLocked(settings)
    }

    private fun startEngineLocked(settings: OnyxSettings) {
        engineOwner?.releaseEngineLocked()
        engineOwner = this
        activeSettings = settings
        TunnelController.setState(
            TunnelState(
                status = TunnelStatus.CONNECTING,
                activeProfile = settings.profile
            )
        )
        TunnelController.requestTileRefresh(this)

        if (settings.showNotification) {
            enterForegroundLocked(
                OnyxNotificationManager.buildActiveNotification(
                    this,
                    settings.profile,
                    isConnecting = true
                )
            )
        } else {
            exitForegroundLocked()
        }

        try {
            // 1. Start local encrypted DoH DNS resolver on an ephemeral loopback port
            val localDoh = LocalDohProxy(settings.dohProvider)
            val dohPort = localDoh.start()
            dohProxy = localDoh

            // 2. Pick a free local loopback TCP port for ByeDPI SOCKS5 engine and apply website rules
            val socksPort = allocateLoopbackPort()
            val hostsFilePath = writeHostsFileIfNeeded(settings)
            val effectiveArgs = DomainHelper.applyWebsiteFilterToArgs(
                baseArgs = settings.effectiveByeDpiArgs(),
                mode = settings.websiteFilterMode,
                hostsFilePath = hostsFilePath,
                domains = settings.customWebsites
            )
            val argv = CommandLineSplitter.buildByeDpiArgv(
                rawArgs = effectiveArgs,
                listenHost = "127.0.0.1",
                listenPort = socksPort
            )

            // 3. Launch native ByeDPI C engine
            val byeDpiStarted = ByeDpiBridge.nativeStart(argv, dohPort, settings.blockQuic)
            if (!byeDpiStarted) {
                throw IllegalStateException("ByeDPI motoru başlatılamadı. Özel komut satırı parametrelerini kontrol et.")
            }

            // 4. Establish local Android TUN interface (excludes Hotspot/LAN & only enables IPv6 when real IPv6 exists)
            val enableIpv6 = hasGlobalIpv6OnActiveNetwork() == true
            activeIpv6 = enableIpv6
            val pfd = establishTunnel(settings, enableIpv6)
                ?: throw IllegalStateException("Yerel tünel izni alınamadı. Lütfen tekrar Başlat'a dokun.")
            tunInterface = pfd

            // Let Android automatically bind the TUN to whichever underlying network (Wi-Fi / 4.5G / 5G) is active
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                setUnderlyingNetworks(null)
            }
            registerNetworkWatcher()

            // 5. Write hev-socks5-tunnel YAML config and start lwIP userspace bridge
            val configFile = writeHevConfig(socksPort, enableIpv6)
            val tunnelStarted = HevTunnelBridge.TProxyStartService(configFile.absolutePath, pfd.fd)
            if (!tunnelStarted) {
                throw IllegalStateException("Yerel tünel köprüsü (lwIP) başlatılamadı.")
            }

            connectedSinceMs = System.currentTimeMillis()
            startedAtElapsedMs = SystemClock.elapsedRealtime()
            TunnelController.setState(
                TunnelState(
                    status = TunnelStatus.CONNECTED,
                    activeProfile = settings.profile,
                    stats = TunnelController.state.value.stats.copy(
                        connectedSinceEpochMs = connectedSinceMs
                    )
                )
            )
            TunnelController.requestTileRefresh(this)

            if (settings.showNotification) {
                enterForegroundLocked(
                    OnyxNotificationManager.buildActiveNotification(
                        this,
                        settings.profile,
                        isConnecting = false
                    )
                )
            }

            startStatsLoop()
            Log.i(
                TAG,
                "OnyxDPI started cleanly (profile=${settings.profile.id}, socksPort=$socksPort, dohPort=$dohPort, blockQuic=${settings.blockQuic})"
            )
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to start OnyxDPI engine", t)
            stopEngineLocked(showStandbyIfEnabled = settings.showNotification)
            TunnelController.setState(
                TunnelState(
                    status = TunnelStatus.ERROR,
                    activeProfile = settings.profile,
                    errorMessage = t.message ?: "Bilinmeyen başlatma hatası"
                )
            )
            TunnelController.requestTileRefresh(this)
            stopSelfResult(handledStartId)
        }
    }

    /** Restarts a crashed engine once; if it dies again soon after, reports the failure. */
    private suspend fun recoverFromEngineDeath() {
        lifecycleMutex.withLock {
            if (engineOwner !== this) return
            Log.w(TAG, "Native engine stopped unexpectedly")
            if (SystemClock.elapsedRealtime() - startedAtElapsedMs >= MIN_UPTIME_FOR_RESTART_MS) {
                restartEngineLocked(settingsRepo.getSnapshot())
                return
            }
            stopEngineLocked(showStandbyIfEnabled = false)
            TunnelController.setState(
                TunnelState(
                    status = TunnelStatus.ERROR,
                    activeProfile = activeSettings.profile,
                    errorMessage = "Yerel motor beklenmedik şekilde durdu. Tekrar Başlat'a dokun veya farklı bir profil dene."
                )
            )
            TunnelController.requestTileRefresh(this)
            OnyxNotificationManager.showStandbyNotification(this, stoppedUnexpectedly = true)
            stopSelfResult(handledStartId)
        }
    }

    private fun releaseEngineLocked() {
        unregisterNetworkWatcher()
        statsJob?.cancel()
        statsJob = null

        try {
            HevTunnelBridge.TProxyStopService()
        } catch (e: Exception) {
            Log.w(TAG, "HevTunnel stop warning: ${e.message}")
        }

        try {
            tunInterface?.close()
        } catch (_: Exception) {
        }
        tunInterface = null

        try {
            ByeDpiBridge.nativeStop()
        } catch (e: Exception) {
            Log.w(TAG, "ByeDPI stop warning: ${e.message}")
        }

        dohProxy?.stop()
        dohProxy = null
        connectedSinceMs = 0L
        if (engineOwner === this) engineOwner = null
    }

    private fun stopEngineLocked(showStandbyIfEnabled: Boolean, keepForeground: Boolean = false) {
        releaseEngineLocked()

        if (!keepForeground) {
            exitForegroundLocked()
            if (showStandbyIfEnabled) {
                OnyxNotificationManager.showStandbyNotification(this)
            } else {
                OnyxNotificationManager.cancelAll(this)
            }
        }

        TunnelController.setState(
            TunnelState(
                status = TunnelStatus.DISCONNECTED,
                activeProfile = activeSettings.profile
            )
        )
        TunnelController.requestTileRefresh(this)
    }

    private fun applyNotificationVisibilityLocked(show: Boolean) {
        if (show) {
            val connecting = TunnelController.state.value.status == TunnelStatus.CONNECTING
            enterForegroundLocked(
                OnyxNotificationManager.buildActiveNotification(
                    this,
                    activeSettings.profile,
                    isConnecting = connecting
                )
            )
        } else {
            exitForegroundLocked()
            OnyxNotificationManager.cancelAll(this)
        }
    }

    private fun enterForegroundLocked(notification: android.app.Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    OnyxNotificationManager.NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(OnyxNotificationManager.NOTIFICATION_ID, notification)
            }
            isInForeground = true
        } catch (e: Exception) {
            Log.w(TAG, "startForeground warning: ${e.message}")
        }
    }

    private fun exitForegroundLocked() {
        if (isInForeground) {
            try {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } catch (_: Exception) {
            }
            isInForeground = false
        }
    }

    private fun writeHostsFileIfNeeded(settings: OnyxSettings): String? {
        if (settings.websiteFilterMode == WebsiteFilterMode.ALL_SITES || settings.customWebsites.isEmpty()) {
            return null
        }
        val cleanDomains = settings.customWebsites
            .mapNotNull { DomainHelper.normalizeDomain(it) }
            .distinct()
            .sorted()
        if (cleanDomains.isEmpty()) return null
        val file = File(cacheDir, "onyxdpi_hosts.txt")
        file.writeText(cleanDomains.joinToString("\n") + "\n")
        return file.absolutePath
    }

    /** Null when there is no usable network to judge by. */
    private fun hasGlobalIpv6OnActiveNetwork(): Boolean? {
        return try {
            val cm = getSystemService(ConnectivityManager::class.java) ?: return null
            val activeNet = cm.activeNetwork ?: return null
            val caps = cm.getNetworkCapabilities(activeNet) ?: return null
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) return null
            val lp = cm.getLinkProperties(activeNet) ?: return null
            lp.linkAddresses.any { linkAddr ->
                val addr = linkAddr.address
                if (addr is Inet6Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress && !addr.isSiteLocalAddress && !addr.isMulticastAddress) {
                    val b0 = addr.address[0].toInt() and 0xFF
                    // Exclude Unique Local (fc00::/7); accept global unicast (2000::/3)
                    (b0 and 0xE0) == 0x20
                } else {
                    false
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * The tunnel's IPv6 route is fixed when it is created. Moving between an IPv6 mobile network
     * and IPv4-only Wi-Fi would leave apps connecting to dead IPv6 addresses, so rebuild it.
     */
    private fun scheduleIpv6Recheck() {
        ipv6RecheckJob?.cancel()
        ipv6RecheckJob = serviceScope.launch {
            delay(IPV6_RECHECK_DELAY_MS)
            lifecycleMutex.withLock {
                val hasIpv6 = hasGlobalIpv6OnActiveNetwork() ?: return@withLock
                if (engineOwner === this@OnyxTunnelService && hasIpv6 != activeIpv6) {
                    Log.i(TAG, "IPv6 availability changed to $hasIpv6, rebuilding tunnel")
                    restartEngineLocked(settingsRepo.getSnapshot())
                }
            }
        }
    }

    private fun establishTunnel(settings: OnyxSettings, enableIpv6: Boolean): ParcelFileDescriptor? {
        val builder = Builder()
            .setSession("OnyxDPI")
            .setMtu(TUN_MTU)
            .addAddress(TUN_IPV4, 30)
            .addDnsServer(TUN_DNS_IPV4)
            .allowBypass()

        // Route ONLY public internet into the TUN so Wi-Fi Hotspot (192.168.43.x / 192.168.x.x /
        // 172.16.x.x / 10.x.x.x), USB tethering, Chromecast, and local routers work untouched.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            builder.addRoute("0.0.0.0", 0)
            for (cidr in PublicRouteTable.EXCLUDED_IPV4_SUBNETS) {
                try {
                    builder.excludeRoute(IpPrefix(InetAddress.getByName(cidr.address), cidr.prefixLength))
                } catch (_: Exception) {
                }
            }
        } else {
            for (cidr in PublicRouteTable.PUBLIC_IPV4_ROUTES) {
                builder.addRoute(cidr.address, cidr.prefixLength)
            }
        }

        // Only attach IPv6 when the real underlying network actually has global routable IPv6
        // (prevents ENETUNREACH website stalls on IPv4-only Turkish Wi-Fi & 4.5G networks)
        if (enableIpv6) {
            builder.addAddress(TUN_IPV6, 120)
            builder.addRoute("2000::", 3)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setMetered(false)
        }

        when (settings.appFilterMode) {
            AppFilterMode.ALL_APPS -> {
                safeAddDisallowed(builder, packageName)
                disallowTetheringPackages(builder)
            }

            AppFilterMode.ONLY_SELECTED -> {
                val allowed = settings.selectedPackages.filter { it != packageName }
                if (allowed.isEmpty()) {
                    safeAddDisallowed(builder, packageName)
                    disallowTetheringPackages(builder)
                } else {
                    var addedAny = false
                    for (pkg in allowed) {
                        if (safeAddAllowed(builder, pkg)) {
                            addedAny = true
                        }
                    }
                    if (!addedAny) {
                        safeAddDisallowed(builder, packageName)
                        disallowTetheringPackages(builder)
                    }
                }
            }

            AppFilterMode.EXCLUDE_SELECTED -> {
                safeAddDisallowed(builder, packageName)
                disallowTetheringPackages(builder)
                for (pkg in settings.selectedPackages) {
                    if (pkg != packageName) {
                        safeAddDisallowed(builder, pkg)
                    }
                }
            }
        }

        return builder.establish()
    }

    private fun disallowTetheringPackages(builder: Builder) {
        for (pkg in PublicRouteTable.TETHERING_SYSTEM_PACKAGES) {
            safeAddDisallowed(builder, pkg)
        }
    }

    private fun safeAddAllowed(builder: Builder, pkg: String): Boolean {
        return try {
            builder.addAllowedApplication(pkg)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun safeAddDisallowed(builder: Builder, pkg: String) {
        try {
            builder.addDisallowedApplication(pkg)
        } catch (_: Exception) {
        }
    }

    private fun writeHevConfig(socksPort: Int, enableIpv6: Boolean): File {
        val ipv6Line = if (enableIpv6) "\n              ipv6: '$TUN_IPV6'" else ""
        val yaml = """
            tunnel:
              mtu: $TUN_MTU
              ipv4: $TUN_IPV4$ipv6Line
            socks5:
              port: $socksPort
              address: 127.0.0.1
              udp: 'udp'
            misc:
              task-stack-size: 65536
              tcp-buffer-size: 65536
              udp-recv-buffer-size: 131072
              max-session-count: 512
              connect-timeout: 10000
              tcp-read-write-timeout: 120000
              udp-read-write-timeout: 45000
              log-level: warn
        """.trimIndent()

        val file = File(cacheDir, "onyxdpi_hev_tunnel.yml")
        file.writeText(yaml)
        return file
    }

    private fun allocateLoopbackPort(): Int {
        return try {
            ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { it.localPort }
        } catch (_: Exception) {
            10808
        }
    }

    private fun registerNetworkWatcher() {
        unregisterNetworkWatcher()
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                dohProxy?.onNetworkChanged()
                scheduleIpv6Recheck()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    try {
                        // Let Android track its validated default network seamlessly (never pin to a dead link)
                        setUnderlyingNetworks(null)
                    } catch (_: Exception) {
                    }
                }
            }

            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) {
                scheduleIpv6Recheck()
            }

            override fun onLost(network: Network) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                    try {
                        setUnderlyingNetworks(null)
                    } catch (_: Exception) {
                    }
                }
            }
        }
        try {
            cm.registerNetworkCallback(request, cb)
            networkCallback = cb
        } catch (_: Exception) {
        }
    }

    private fun unregisterNetworkWatcher() {
        val cb = networkCallback ?: return
        networkCallback = null
        try {
            getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cb)
        } catch (_: Exception) {
        }
    }

    private fun startStatsLoop() {
        statsJob?.cancel()
        statsJob = serviceScope.launch {
            while (isActive) {
                // While the UI is hidden only check that the engines are alive, once a minute.
                // This holds no wake lock, so it never wakes a sleeping phone.
                if (!TunnelController.isUiVisible) {
                    withTimeoutOrNull(HIDDEN_HEALTH_CHECK_MS) {
                        TunnelController.uiVisibleFlow.first { it }
                    }
                }
                if (!ByeDpiBridge.nativeIsRunning() || !HevTunnelBridge.TProxyIsRunning()) {
                    serviceScope.launch { recoverFromEngineDeath() }
                    break
                }
                if (!TunnelController.isUiVisible) continue
                val tunStats = try {
                    HevTunnelBridge.TProxyGetStats()
                } catch (_: Exception) {
                    longArrayOf(0, 0, 0, 0)
                }
                val dpiStats = try {
                    ByeDpiBridge.nativeGetStats()
                } catch (_: Exception) {
                    longArrayOf(0, 0)
                }

                val txBytes = tunStats.getOrElse(1) { 0L }
                val rxBytes = tunStats.getOrElse(3) { 0L }
                val dnsCount = maxOf(dpiStats.getOrElse(0) { 0L }, dohProxy?.queriesResolved ?: 0L)
                val quicBlocked = dpiStats.getOrElse(1) { 0L }
                val dnsFailing = dohProxy?.isFailing == true

                TunnelController.updateState { current ->
                    if (current.status != TunnelStatus.CONNECTED) current
                    else current.copy(
                        dnsFailing = dnsFailing,
                        stats = current.stats.copy(
                            txBytes = txBytes,
                            rxBytes = rxBytes,
                            dnsQueriesResolved = dnsCount,
                            quicPacketsBlocked = quicBlocked,
                            connectedSinceEpochMs = connectedSinceMs
                        )
                    )
                }
                delay(1500L)
            }
        }
    }

    companion object {
        private const val TAG = "OnyxDPI-Service"
        private const val HIDDEN_HEALTH_CHECK_MS = 60_000L
        private const val MIN_UPTIME_FOR_RESTART_MS = 60_000L
        private const val IPV6_RECHECK_DELAY_MS = 2_000L

        // The native engines are process-wide, so the lock and their owner must be too
        private val lifecycleMutex = Mutex()
        private var engineOwner: OnyxTunnelService? = null

        private const val TUN_MTU = 1500
        private const val TUN_IPV4 = "198.18.0.1"
        private const val TUN_DNS_IPV4 = "198.18.0.2"
        private const val TUN_IPV6 = "fd00:10:10::1"

        const val ACTION_START = "com.onyxdpi.app.ACTION_START"
        const val ACTION_STOP = "com.onyxdpi.app.ACTION_STOP"
        const val ACTION_RESTART = "com.onyxdpi.app.ACTION_RESTART"
        const val ACTION_UPDATE_NOTIFICATION = "com.onyxdpi.app.ACTION_UPDATE_NOTIFICATION"
        const val EXTRA_SHOW_NOTIFICATION = "extra_show_notification"
        const val EXTRA_STARTED_AS_FOREGROUND = "extra_started_as_foreground"
    }
}
