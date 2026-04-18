package com.example.nimons360.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.nimons360.R
import com.example.nimons360.data.model.PresenceUpdateInput
import com.example.nimons360.data.repository.ICompassRepository
import com.example.nimons360.data.repository.IDeviceStatusRepository
import com.example.nimons360.data.repository.ILiveTrackingRepository
import com.example.nimons360.data.repository.ILocationRepository
import com.example.nimons360.data.repository.IProfileRepository
import com.example.nimons360.data.repository.ProfileResult
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@AndroidEntryPoint
class LiveTrackingForegroundService : Service() {

    @Inject
    lateinit var locationRepository: ILocationRepository

    @Inject
    lateinit var compassRepository: ICompassRepository

    @Inject
    lateinit var deviceStatusRepository: IDeviceStatusRepository

    @Inject
    lateinit var profileRepository: IProfileRepository

    @Inject
    lateinit var liveTrackingRepository: ILiveTrackingRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val currentUserName = MutableStateFlow(DEFAULT_USER_NAME)
    private var isTrackingStarted = false

    override fun onCreate() {
        super.onCreate()
        createNotificationChannelIfNeeded()
        startForeground(NOTIFICATION_ID, createNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startTrackingIfNeeded()
        return START_STICKY
    }

    override fun onDestroy() {
        if (isTrackingStarted) {
            liveTrackingRepository.stopLiveTracking()
            isTrackingStarted = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startTrackingIfNeeded() {
        if (isTrackingStarted) return
        isTrackingStarted = true

        serviceScope.launch {
            when (val result = profileRepository.getProfile()) {
                is ProfileResult.Success -> {
                    val fullName = result.profile.fullName.trim()
                    if (fullName.isNotEmpty()) {
                        currentUserName.value = fullName
                    }
                }
                is ProfileResult.Error -> Unit
            }
        }

        liveTrackingRepository.startLiveTracking(buildPresenceUpdatesFlow())
    }

    private fun buildPresenceUpdatesFlow(): Flow<PresenceUpdateInput> {
        val baseFlow = combine(
            locationRepository.getLocationUpdates(),
            compassRepository.getHeadingUpdates(),
            deviceStatusRepository.getBatteryLevelUpdates(),
            deviceStatusRepository.getChargingStateUpdates(),
            deviceStatusRepository.getNetworkTypeUpdates()
        ) { location, heading, batteryLevel, isCharging, networkType ->
            DeviceSnapshot(
                latitude = location.latitude,
                longitude = location.longitude,
                rotation = heading.toDouble(),
                batteryLevel = batteryLevel,
                isCharging = isCharging,
                internetStatus = networkType.toSocketInternetStatus()
            )
        }

        return combine(baseFlow, currentUserName) { snapshot, userName ->
            PresenceUpdateInput(
                name = userName,
                latitude = snapshot.latitude,
                longitude = snapshot.longitude,
                rotation = snapshot.rotation,
                batteryLevel = snapshot.batteryLevel,
                isCharging = snapshot.isCharging,
                internetStatus = snapshot.internetStatus,
                metadata = emptyMap()
            )
        }.distinctUntilChanged()
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle("Live tracking active")
            .setContentText("Updating your family location in background")
            .setSmallIcon(R.drawable.ic_map_pin_24)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannelIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            NOTIFICATION_CHANNEL_ID,
            "Live Tracking",
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)
    }

    private fun String.toSocketInternetStatus(): String {
        return if (equals("Wi-Fi", ignoreCase = true)) "wifi" else "mobile"
    }

    private data class DeviceSnapshot(
        val latitude: Double,
        val longitude: Double,
        val rotation: Double,
        val batteryLevel: Int,
        val isCharging: Boolean,
        val internetStatus: String
    )

    companion object {
        private const val ACTION_START = "action_start_tracking"
        private const val ACTION_STOP = "action_stop_tracking"
        private const val NOTIFICATION_ID = 3100
        private const val NOTIFICATION_CHANNEL_ID = "live_tracking_channel"
        private const val DEFAULT_USER_NAME = "Nimons User"

        fun start(context: Context) {
            val intent = Intent(context, LiveTrackingForegroundService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, LiveTrackingForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}

