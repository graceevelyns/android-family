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
    data class Error(val message: String) : LoginResult
}

class AuthRepository @Inject constructor(
    private val apiService: ApiService,
    private val dataStoreManager: DataStoreManager,
    private val deviceStatusRepository: IDeviceStatusRepository
) : IAuthRepository {
    override suspend fun login(email: String, password: String): LoginResult {
        if (!deviceStatusRepository.isOnline()) {
            return LoginResult.Error(NO_INTERNET_MESSAGE)
        }

        return try {
            val response = apiService.login(LoginRequest(email = email, password = password))
            if (response.isSuccessful) {
                val loginData = response.body()?.data
                if (loginData != null) {
                    dataStoreManager.saveToken(loginData.token)
                    LoginResult.Success
                } else {
                    LoginResult.Error("Login failed: Empty response body")
                }
            } else {
                LoginResult.Error("Login failed: ${response.message()}")
            }
        } catch (e: Exception) {
            LoginResult.Error("An error occurred: ${e.localizedMessage ?: "Unknown error"}")
        }
    }
}
