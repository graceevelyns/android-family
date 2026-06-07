package com.example.nimons360.data.repository

import android.util.Log
import com.example.nimons360.data.api.ApiService
import com.example.nimons360.data.api.dto.SendFamilyNotificationRequest
import com.example.nimons360.data.api.dto.SendGreetingRequest
import com.example.nimons360.data.api.dto.SubscribeNotificationRequest
import com.example.nimons360.data.storage.DataStoreManager
import com.example.nimons360.data.storage.NotificationPreferences
import com.google.firebase.messaging.FirebaseMessaging
import javax.inject.Inject
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

interface INotificationRepository {
    fun isEnabled(): Boolean
    suspend fun subscribeCurrentDevice(): NotificationActionResult
    suspend fun subscribeTokenIfEnabled(fcmToken: String): NotificationActionResult
    suspend fun syncSubscriptionIfEnabled()
    suspend fun unsubscribeCurrentDevice(): NotificationActionResult
    suspend fun sendBroadcast(familyId: Int, message: String): NotificationActionResult
    suspend fun sendGreeting(familyId: Int, targetUserId: Int, message: String): NotificationActionResult
}

sealed interface NotificationActionResult {
    data object Success : NotificationActionResult
    data class Error(val error: AppError) : NotificationActionResult
}

class NotificationRepository @Inject constructor(
    private val apiService: ApiService,
    private val deviceStatusRepository: IDeviceStatusRepository,
    private val dataStoreManager: DataStoreManager,
    private val preferences: NotificationPreferences
) : INotificationRepository {

    override fun isEnabled(): Boolean = preferences.isEnabled()

    override suspend fun subscribeCurrentDevice(): NotificationActionResult {
        val token = try {
            FirebaseMessaging.getInstance().token.await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get FCM token", e)
            return NotificationActionResult.Error(AppError.Unknown(e.localizedMessage))
        }
        return subscribeToken(token, persistEnabled = true)
    }

    override suspend fun subscribeTokenIfEnabled(fcmToken: String): NotificationActionResult {
        if (!preferences.isEnabled()) return NotificationActionResult.Success
        return subscribeToken(fcmToken, persistEnabled = false)
    }

    override suspend fun syncSubscriptionIfEnabled() {
        if (preferences.isEnabled() && hasSession()) {
            subscribeCurrentDevice()
        }
    }

    override suspend fun unsubscribeCurrentDevice(): NotificationActionResult {
        preferences.setEnabled(false)
        if (!hasSession()) return NotificationActionResult.Success
        if (!deviceStatusRepository.isOnline()) {
            return NotificationActionResult.Error(AppError.Offline)
        }
        return try {
            val response = apiService.unsubscribeNotifications()
            if (response.isSuccessful && response.body()?.data?.unsubscribed == true) {
                Log.d(TAG, "FCM token unsubscribed")
                NotificationActionResult.Success
            } else {
                Log.w(TAG, "Unsubscribe failed: HTTP ${response.code()}")
                NotificationActionResult.Error(response.toHttpError())
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unsubscribe failed", e)
            NotificationActionResult.Error(AppError.Unknown(e.localizedMessage))
        }
    }

    override suspend fun sendBroadcast(familyId: Int, message: String): NotificationActionResult {
        return execute {
            apiService.sendFamilyNotification(
                SendFamilyNotificationRequest(familyId = familyId, message = message)
            ).let { response ->
                (response.isSuccessful && response.body()?.data?.sent == true) to response
            }
        }
    }

    override suspend fun sendGreeting(
        familyId: Int,
        targetUserId: Int,
        message: String
    ): NotificationActionResult {
        return execute {
            apiService.sendGreeting(
                SendGreetingRequest(
                    familyId = familyId,
                    targetUserId = targetUserId,
                    message = message
                )
            ).let { response ->
                (response.isSuccessful && response.body()?.data?.delivered == true) to response
            }
        }
    }

    private suspend fun subscribeToken(
        fcmToken: String,
        persistEnabled: Boolean
    ): NotificationActionResult {
        if (!deviceStatusRepository.isOnline()) {
            return NotificationActionResult.Error(AppError.Offline)
        }
        if (!hasSession()) {
            return NotificationActionResult.Error(AppError.Unknown("No active session"))
        }
        return try {
            val response = apiService.subscribeNotifications(SubscribeNotificationRequest(fcmToken))
            if (response.isSuccessful && response.body()?.data?.subscribed == true) {
                if (persistEnabled) preferences.setEnabled(true)
                Log.d(TAG, "FCM token subscribed: ${fcmToken.take(12)}...")
                NotificationActionResult.Success
            } else {
                Log.w(TAG, "Subscribe failed: HTTP ${response.code()}")
                NotificationActionResult.Error(response.toHttpError())
            }
        } catch (e: Exception) {
            Log.w(TAG, "Subscribe failed", e)
            NotificationActionResult.Error(AppError.Unknown(e.localizedMessage))
        }
    }

    private suspend fun execute(
        request: suspend () -> Pair<Boolean, retrofit2.Response<*>>
    ): NotificationActionResult {
        if (!deviceStatusRepository.isOnline()) {
            return NotificationActionResult.Error(AppError.Offline)
        }
        return try {
            val (success, response) = request()
            if (success) NotificationActionResult.Success
            else NotificationActionResult.Error(response.toHttpError())
        } catch (e: Exception) {
            NotificationActionResult.Error(AppError.Unknown(e.localizedMessage))
        }
    }

    private suspend fun hasSession(): Boolean {
        return !dataStoreManager.getToken().firstOrNull().isNullOrBlank()
    }

    private companion object {
        const val TAG = "NimonsNotification"
    }
}

private suspend fun <T> com.google.android.gms.tasks.Task<T>.await(): T {
    return suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            when {
                task.isSuccessful -> continuation.resume(task.result)
                else -> continuation.resumeWithException(
                    task.exception ?: IllegalStateException("Firebase task failed")
                )
            }
        }
    }
}
