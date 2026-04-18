package com.example.nimons360.data.repository

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject

interface IDeviceStatusRepository {
    fun getBatteryLevelUpdates(): Flow<Int>
    fun getChargingStateUpdates(): Flow<Boolean>
    fun getNetworkTypeUpdates(): Flow<String>
    fun observeIsOnline(): Flow<Boolean>
    fun isOnline(): Boolean
}

class DeviceStatusRepository @Inject constructor(
    @ApplicationContext private val context: Context
) : IDeviceStatusRepository {

    private val connectivityManager: ConnectivityManager
        get() = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    override fun getBatteryLevelUpdates(): Flow<Int> = callbackFlow {
        fun emitBatteryLevel(intent: Intent?) {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) {
                val percentage = ((level * 100f) / scale).toInt()
                trySend(percentage)
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                emitBatteryLevel(intent)
            }
        }

        val stickyIntent = context.registerReceiver(receiver, filter)
        emitBatteryLevel(stickyIntent)

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    override fun getNetworkTypeUpdates(): Flow<String> = callbackFlow {
        trySend(currentNetworkType())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(currentNetworkType())
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(currentNetworkType())
            }

            override fun onLost(network: Network) {
                trySend(currentNetworkType())
            }
        }

        connectivityManager.registerDefaultNetworkCallback(callback)

        awaitClose {
            runCatching { connectivityManager.unregisterNetworkCallback(callback) }
        }
    }

    override fun observeIsOnline(): Flow<Boolean> {
        return getNetworkTypeUpdates()
            .map { it != "Offline" }
            .distinctUntilChanged()
    }

    override fun isOnline(): Boolean = currentNetworkType() != "Offline"

    private fun currentNetworkType(): String {
        val network = connectivityManager.activeNetwork ?: return "Offline"
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return "Offline"
        val hasInternet =
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

        if (!hasInternet) {
            return "Offline"
        }

        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile"
            else -> "Online"
        }
    }

    override fun getChargingStateUpdates(): Flow<Boolean> = callbackFlow {
        fun emitChargingState(intent: Intent?) {
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            trySend(isCharging)
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                emitChargingState(intent)
            }
        }

        val stickyIntent = context.registerReceiver(receiver, filter)
        emitChargingState(stickyIntent)

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
}
