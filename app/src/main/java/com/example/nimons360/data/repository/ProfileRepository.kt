package com.example.nimons360.data.repository

import com.example.nimons360.data.api.ApiService
import com.example.nimons360.data.api.dto.ProfileResponse
import com.example.nimons360.data.api.dto.UpdateProfileRequest
import javax.inject.Inject

interface IProfileRepository {
    suspend fun getProfile(): ProfileResult
    suspend fun updateProfile(fullName: String): UpdateProfileResult
}

sealed interface ProfileResult {
    data class Success(val profile: ProfileResponse) : ProfileResult
    data class Error(val message: String) : ProfileResult
}

sealed interface UpdateProfileResult {
    data object Success : UpdateProfileResult
    data class Error(val message: String) : UpdateProfileResult
}

class ProfileRepository @Inject constructor(
    private val apiService: ApiService,
    private val deviceStatusRepository: IDeviceStatusRepository
) : IProfileRepository {

    override suspend fun getProfile(): ProfileResult {
        if (!deviceStatusRepository.isOnline()) {
            return ProfileResult.Error(NO_INTERNET_MESSAGE)
        }

        return try {
            val response = apiService.getProfile()
            if (response.isSuccessful) {
                val data = response.body()?.data
                if (data != null) {
                    ProfileResult.Success(data)
                } else {
                    ProfileResult.Error("Empty response body")
                }
            } else {
                ProfileResult.Error("Failed to fetch profile: ${response.message()}")
            }
        } catch (e: Exception) {
            ProfileResult.Error(e.localizedMessage ?: "Unknown error")
        }
    }

    override suspend fun updateProfile(fullName: String): UpdateProfileResult {
        if (!deviceStatusRepository.isOnline()) {
            return UpdateProfileResult.Error(NO_INTERNET_MESSAGE)
        }

        return try {
            val request = UpdateProfileRequest(fullName = fullName)
            val response = apiService.updateProfile(request)
            if (response.isSuccessful) {
                UpdateProfileResult.Success
            } else {
                UpdateProfileResult.Error("Update failed: ${response.message()}")
            }
        } catch (e: Exception) {
            UpdateProfileResult.Error(e.localizedMessage ?: "Unknown error")
        }
    }
}
