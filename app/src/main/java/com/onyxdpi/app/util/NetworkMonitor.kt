package com.onyxdpi.app.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class ActiveNetworkType(val label: String) {
    WIFI("Wi-Fi"),
    CELLULAR("Mobil Veri"),
    ETHERNET("Ethernet"),
    NONE("Çevrimdışı")
}

object NetworkMonitor {

    fun currentNetworkType(context: Context): ActiveNetworkType {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return ActiveNetworkType.NONE
        val active = cm.activeNetwork
        val activeCaps = active?.let { cm.getNetworkCapabilities(it) }
        if (activeCaps != null && activeCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            if (activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return ActiveNetworkType.WIFI
            if (activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) return ActiveNetworkType.ETHERNET
            if (activeCaps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) return ActiveNetworkType.CELLULAR
        }
        @Suppress("DEPRECATION")
        val networks = cm.allNetworks
        var hasCell = false
        var hasEth = false
        for (network in networks) {
            val caps = cm.getNetworkCapabilities(network) ?: continue
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) continue
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)) continue
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) return ActiveNetworkType.WIFI
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) hasCell = true
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) hasEth = true
        }
        return when {
            hasEth -> ActiveNetworkType.ETHERNET
            hasCell -> ActiveNetworkType.CELLULAR
            else -> ActiveNetworkType.NONE
        }
    }

    fun observeNetworkType(context: Context): Flow<ActiveNetworkType> = callbackFlow {
        val cm = context.getSystemService(ConnectivityManager::class.java)
        trySend(currentNetworkType(context))
        if (cm == null) {
            awaitClose { }
            return@callbackFlow
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
            .build()

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(currentNetworkType(context))
            }

            override fun onLost(network: Network) {
                trySend(currentNetworkType(context))
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(currentNetworkType(context))
            }
        }

        try {
            cm.registerNetworkCallback(request, callback)
        } catch (_: Exception) {
        }

        awaitClose {
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }.distinctUntilChanged()
}
