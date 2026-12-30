package com.example.core

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

data class NetworkStatus(
    val isOnline: Boolean = true,
    val isMetered: Boolean = false,
) {
    val statusLabelAr: String
        get() = when {
            !isOnline -> "غير متصل بالإنترنت"
            isMetered -> "متصل عبر بيانات الهاتف"
            else -> "متصل بشبكة Wi-Fi"
        }
}

object ConnectivityHelper {
    fun currentStatus(context: Context): NetworkStatus {
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return NetworkStatus(isOnline = true, isMetered = false)
            val active = cm.activeNetwork ?: return NetworkStatus(isOnline = false, isMetered = false)
            val caps = cm.getNetworkCapabilities(active) ?: return NetworkStatus(isOnline = false, isMetered = false)
            val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val metered = !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            NetworkStatus(isOnline = online, isMetered = metered)
        }.getOrElse { NetworkStatus(isOnline = true, isMetered = false) }
    }
}

@Composable
fun rememberNetworkStatus(): State<NetworkStatus> {
    val context = LocalContext.current
    val state = remember { mutableStateOf(ConnectivityHelper.currentStatus(context)) }

    DisposableEffect(context) {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            onDispose {}
        } else {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    state.value = ConnectivityHelper.currentStatus(context)
                }

                override fun onLost(network: Network) {
                    state.value = ConnectivityHelper.currentStatus(context)
                }

                override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                    val online = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                        networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                    val metered = !networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                    state.value = NetworkStatus(isOnline = online, isMetered = metered)
                }
            }
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            runCatching { cm.registerNetworkCallback(request, callback) }
            onDispose {
                runCatching { cm.unregisterNetworkCallback(callback) }
            }
        }
    }

    return state
}
