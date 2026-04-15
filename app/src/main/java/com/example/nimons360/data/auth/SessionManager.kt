package com.example.nimons360.data.auth

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionManager @Inject constructor() {
    private val isSessionExpiredEmitted = AtomicBoolean(false)
    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpired: SharedFlow<Unit> = _sessionExpired

    fun notifySessionExpired() {
        if (isSessionExpiredEmitted.compareAndSet(false, true)) {
            _sessionExpired.tryEmit(Unit)
        }
    }

    fun resetSessionExpiredFlag() {
        isSessionExpiredEmitted.set(false)
    }
}

