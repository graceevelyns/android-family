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

        if (chain.request().header(NO_AUTH_HEADER) == "true") {
            requestBuilder.removeHeader(NO_AUTH_HEADER)
            return chain.proceed(requestBuilder.build())
        }

        val hasAuthorizationHeader = chain.request().header("Authorization") != null
        val normalizedToken = token?.removePrefix("Bearer ")?.trim()

        if (!normalizedToken.isNullOrEmpty() && !hasAuthorizationHeader) {
            requestBuilder.header("Authorization", "Bearer $normalizedToken")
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

    private companion object {
        const val NO_AUTH_HEADER = "No-Authentication"
    }
}
