package com.example.nimons360.data.repository

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.nimons360.data.api.ApiService
import com.example.nimons360.data.api.dto.ProfileResponse
import com.example.nimons360.data.api.dto.UpdateProfileRequest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

interface IProfileRepository {
    val profileUpdates: StateFlow<ProfileResponse?>
    suspend fun getProfile(): ProfileResult
    suspend fun updateProfile(fullName: String): UpdateProfileResult
    suspend fun uploadPhoto(imageBytes: ByteArray): UpdateProfileResult
}

sealed interface ProfileResult {
    data class Success(val profile: ProfileResponse) : ProfileResult
    data class Error(val error: AppError) : ProfileResult
}

sealed interface UpdateProfileResult {
    data object Success : UpdateProfileResult
    data class Error(val error: AppError) : UpdateProfileResult
}

class ProfileRepository @Inject constructor(
    private val apiService: ApiService,
    private val deviceStatusRepository: IDeviceStatusRepository
) : IProfileRepository {

    private val _profileUpdates = MutableStateFlow<ProfileResponse?>(null)
    override val profileUpdates: StateFlow<ProfileResponse?> = _profileUpdates.asStateFlow()

    override suspend fun getProfile(): ProfileResult {
        if (!deviceStatusRepository.isOnline()) {
            return ProfileResult.Error(AppError.Offline)
        }

        return try {
            val response = apiService.getProfile()
            if (response.isSuccessful) {
                val data = response.body()?.data
                if (data != null) {
                    _profileUpdates.value = data
                    ProfileResult.Success(data)
                } else {
                    ProfileResult.Error(AppError.EmptyResponse)
                }
            } else {
                ProfileResult.Error(response.toHttpError())
            }
        } catch (e: Exception) {
            ProfileResult.Error(AppError.Unknown(e.localizedMessage))
        }
    }

    override suspend fun updateProfile(fullName: String): UpdateProfileResult {
        if (!deviceStatusRepository.isOnline()) {
            return UpdateProfileResult.Error(AppError.Offline)
        }

        return try {
            val request = UpdateProfileRequest(fullName = fullName)
            val response = apiService.updateProfile(request)
            if (response.isSuccessful) {
                response.body()?.data?.let { _profileUpdates.value = it }
                UpdateProfileResult.Success
            } else {
                UpdateProfileResult.Error(response.toHttpError())
            }
        } catch (e: Exception) {
            UpdateProfileResult.Error(AppError.Unknown(e.localizedMessage))
        }
    }

    override suspend fun uploadPhoto(imageBytes: ByteArray): UpdateProfileResult {
        if (!deviceStatusRepository.isOnline()) {
            return UpdateProfileResult.Error(AppError.Offline)
        }

        return try {
            val finalBytes = compressImageIfNeeded(imageBytes)
            
            val requestFile = finalBytes.toRequestBody("image/*".toMediaTypeOrNull())
            val body = MultipartBody.Part.createFormData("photo", "profile.jpg", requestFile)

            val response = apiService.uploadPhoto(body)
            if (response.isSuccessful) {
                response.body()?.data?.let { _profileUpdates.value = it }
                UpdateProfileResult.Success
            } else {
                UpdateProfileResult.Error(response.toHttpError())
            }
        } catch (e: Exception) {
            UpdateProfileResult.Error(AppError.Unknown(e.localizedMessage))
        }
    }

    private fun compressImageIfNeeded(imageBytes: ByteArray): ByteArray {
        val maxSizeBytes = 500 * 1024 // 500 KB
        if (imageBytes.size <= maxSizeBytes) return imageBytes

        var quality = 90
        var resultBytes = imageBytes
        val bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size) ?: return imageBytes

        while (resultBytes.size > maxSizeBytes && quality > 10) {
            val outputStream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
            resultBytes = outputStream.toByteArray()
            quality -= 10
        }
        return resultBytes
    }
}
