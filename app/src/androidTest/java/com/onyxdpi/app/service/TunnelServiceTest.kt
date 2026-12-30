package com.onyxdpi.app.service

import android.content.Intent
import android.net.VpnService
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.onyxdpi.app.MainActivity
import com.onyxdpi.app.model.TunnelState
import com.onyxdpi.app.model.TunnelStatus
import com.onyxdpi.app.nativeengine.ByeDpiBridge
import com.onyxdpi.app.nativeengine.HevTunnelBridge
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs the real VPN service on a device or emulator with internet access. */
@RunWith(AndroidJUnit4::class)
class TunnelServiceTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Before
    fun grantVpnConsent() {
        shell("appops set ${context.packageName} ACTIVATE_VPN allow")
        shell("pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS")
        assertTrue("VPN consent", TunnelController.hasVpnConsent(context))
        TunnelController.setUiVisible(true)
    }

    @After
    fun stop() {
        TunnelController.setUiVisible(false)
        TunnelController.stopTunnel(context)
        await { !it.isRunning }
    }

    @Test
    fun lookupsFromOtherAppsAreAnsweredThroughTheTunnel() {
        start()
        // The shell user goes through the VPN; this app itself does not. Android needs a moment to
        // move it there, and unique names keep the system DNS cache from answering.
        for (attempt in 1..5) {
            Thread.sleep(2000)
            shell("ping -c 1 -W 1 t${System.nanoTime()}-$attempt.example.com")
            if (TunnelController.state.value.stats.dnsQueriesResolved > 0) break
        }
        assertTrue("no lookup reached the tunnel", TunnelController.state.value.stats.dnsQueriesResolved > 0)

        // Android repeats an unanswered query after 5 seconds, so a slower lookup means a lost answer.
        // Ping itself adds up to 1 second.
        val results = listOf("wikipedia.org", "discord.com", "kernel.org", "python.org", "nginx.org").map { name ->
            val started = System.nanoTime()
            val output = shell("ping -c 1 -W 1 $name")
            val millis = (System.nanoTime() - started) / 1_000_000
            Log.i("TunnelServiceTest", "$name took $millis ms")
            Triple(name, millis, output.contains(Regex("""PING \S+ \(\d""")))
        }
        assertTrue(results.toString(), results.all { it.third && it.second < 4500 })
        assertTrue(!TunnelController.state.value.dnsFailing)
    }

    @Test
    fun alwaysOnStartActionConnects() {
        context.startForegroundService(
            Intent(context, OnyxTunnelService::class.java).setAction(VpnService.SERVICE_INTERFACE)
        )
        await { it.status == TunnelStatus.CONNECTED }
        assertEnginesRunning()
    }

    @Test
    fun startRightAfterStopLeavesTheTunnelRunning() {
        repeat(5) {
            start()
            TunnelController.stopTunnel(context)
            TunnelController.startTunnel(context, showNotification = true)
            await { it.status == TunnelStatus.DISCONNECTED || it.status == TunnelStatus.CONNECTING }
            await { it.status == TunnelStatus.CONNECTED }
            Thread.sleep(1500) // a late service shutdown would hit here
            assertTrue(TunnelController.state.value.status == TunnelStatus.CONNECTED)
            assertEnginesRunning()
        }
    }

    @Test
    fun quickSettingChangesCauseOneRestart() {
        start()
        val firstStart = TunnelController.state.value.stats.connectedSinceEpochMs
        repeat(4) {
            TunnelController.restartIfRunning(context, showNotification = true)
            Thread.sleep(200)
            assertTrue(TunnelController.state.value.stats.connectedSinceEpochMs == firstStart)
        }
        await { it.status == TunnelStatus.CONNECTED && it.stats.connectedSinceEpochMs > firstStart }
        assertEnginesRunning()
    }

    @Test
    fun engineDyingRightAfterStartIsReported() {
        start()
        ByeDpiBridge.nativeStop()
        await { it.status == TunnelStatus.ERROR && it.errorMessage != null }
        assertFalse(HevTunnelBridge.TProxyIsRunning())
    }

    @Test
    fun engineDyingInTheBackgroundIsRestarted() {
        start()
        val firstStart = TunnelController.state.value.stats.connectedSinceEpochMs
        TunnelController.setUiVisible(false)
        Thread.sleep(2000)
        ByeDpiBridge.nativeStop()
        await(timeoutMs = 75_000) {
            it.status == TunnelStatus.CONNECTED && it.stats.connectedSinceEpochMs > firstStart
        }
        assertEnginesRunning()
    }

    @Test
    fun rotationDoesNotRestartAStoppedTunnel() {
        val launch = Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_AUTO_START, true)
        ActivityScenario.launch<MainActivity>(launch).use { scenario ->
            await { it.status == TunnelStatus.CONNECTED }
            TunnelController.stopTunnel(context)
            await { it.status == TunnelStatus.DISCONNECTED }
            scenario.recreate()
            Thread.sleep(3000)
            assertTrue(TunnelController.state.value.status == TunnelStatus.DISCONNECTED)
        }
    }

    private fun start() {
        TunnelController.startTunnel(context, showNotification = true)
        await { it.status == TunnelStatus.CONNECTED }
    }

    private fun assertEnginesRunning() {
        assertTrue("ByeDPI running", ByeDpiBridge.nativeIsRunning())
        assertTrue("hev running", HevTunnelBridge.TProxyIsRunning())
    }

    private fun await(timeoutMs: Long = 15_000, condition: (TunnelState) -> Boolean) = runBlocking {
        withTimeout(timeoutMs) { TunnelController.state.first(condition) }
    }

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(instrumentation.uiAutomation.executeShellCommand(command))
            .bufferedReader().use { it.readText() }
}
