package com.example.nimons360.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.nimons360.R
import com.example.nimons360.data.repository.INotificationRepository
import com.example.nimons360.data.storage.NotificationPreferences
import com.example.nimons360.ui.auth.LoginActivity
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@AndroidEntryPoint
class NimonsFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var notificationRepository: INotificationRepository

    @Inject
    lateinit var notificationPreferences: NotificationPreferences

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM token refreshed: ${token.take(12)}...")
        serviceScope.launch {
            notificationRepository.subscribeTokenIfEnabled(token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d(
            TAG,
            "FCM message received title=${message.notification?.title}, body=${message.notification?.body}, data=${message.data}"
        )
        if (!notificationPreferences.isEnabled()) {
            Log.d(TAG, "Notification ignored because local preference is disabled")
            return
        }

        val body = message.notification?.body
            ?: message.data["message"]
            ?: message.data["body"]
            ?: run {
                Log.w(TAG, "Notification ignored because body is empty")
                return
            }
        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.family_notification)

        showNotification(title = title, body = body)
    }

    private fun showNotification(title: String, body: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            notificationManager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.family_notifications_channel),
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        val intent = Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_groups_24)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }

    private companion object {
        const val CHANNEL_ID = "family_notifications"
        const val TAG = "NimonsNotification"
    }
}
