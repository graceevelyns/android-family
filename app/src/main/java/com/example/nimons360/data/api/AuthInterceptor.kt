package com.example.nimons360.data.api

import com.example.nimons360.data.auth.SessionManager
import com.example.nimons360.data.storage.DataStoreManager
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class AuthInterceptor @Inject constructor(
    private val dataStoreManager: DataStoreManager,
    private val sessionManager: SessionManager
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token =  runBlocking {
            dataStoreManager.getToken().firstOrNull()
        }

        val requestBuilder = chain.request().newBuilder()

        if (!token.isNullOrEmpty()) {
            requestBuilder.addHeader("Authorization", "Bearer $token")
        }

        val response = chain.proceed(requestBuilder.build())

        // Expired token handling
        if (response.code == 409 && !token.isNullOrEmpty()) {
            runBlocking {
                dataStoreManager.clearToken()
            }
            sessionManager.notifySessionExpired()
        }

        return response
    }
}
