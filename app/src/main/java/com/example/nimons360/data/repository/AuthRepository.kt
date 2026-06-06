package com.example.nimons360.data.repository

import com.example.nimons360.data.api.ApiService
import com.example.nimons360.data.api.dto.LoginRequest
import com.example.nimons360.data.storage.DataStoreManager
import javax.inject.Inject

interface IAuthRepository {
    suspend fun login(email: String, password: String): LoginResult
}

sealed interface LoginResult {
    data object Success : LoginResult
    data class Error(val error: AppError) : LoginResult
}

class AuthRepository @Inject constructor(
    private val apiService: ApiService,
    private val dataStoreManager: DataStoreManager,
    private val deviceStatusRepository: IDeviceStatusRepository
) : IAuthRepository {
    override suspend fun login(email: String, password: String): LoginResult {
        val normalizedEmail = email.trim()
        val normalizedPassword = password.trim()

        if (!deviceStatusRepository.isOnline()) {
            return LoginResult.Error(AppError.Offline)
        }

        return try {
            val response = apiService.login(
                LoginRequest(email = normalizedEmail, password = normalizedPassword)
            )
            if (response.isSuccessful) {
                val loginData = response.body()?.data
                if (loginData != null) {
                    dataStoreManager.saveToken(loginData.token)
                    LoginResult.Success
                } else {
                    LoginResult.Error(AppError.EmptyResponse)
                }
            } else {
                LoginResult.Error(response.toHttpError())
            }
        } catch (e: Exception) {
            LoginResult.Error(AppError.Unknown(e.localizedMessage))
        }
    }
}
