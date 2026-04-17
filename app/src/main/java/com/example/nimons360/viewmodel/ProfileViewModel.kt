package com.example.nimons360.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.data.api.ApiService
import com.example.nimons360.data.api.dto.ProfileResponse
import com.example.nimons360.data.api.dto.UpdateProfileRequest
import com.example.nimons360.data.storage.DataStoreManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class ProfileState {
    data object Idle : ProfileState()
    data object Loading : ProfileState()
    data class Success(val profile: ProfileResponse) : ProfileState()
    data class Error(val message: String) : ProfileState()
}

sealed class UpdateProfileState {
    data object Idle : UpdateProfileState()
    data object Loading : UpdateProfileState()
    data object Success : UpdateProfileState()
    data class Error(val message: String) : UpdateProfileState()
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val apiService: ApiService,
    private val dataStoreManager: DataStoreManager
) : ViewModel() {

    private val _profileState = MutableStateFlow<ProfileState>(ProfileState.Idle)
    val profileState: StateFlow<ProfileState> = _profileState.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateProfileState>(UpdateProfileState.Idle)
    val updateState: StateFlow<UpdateProfileState> = _updateState.asStateFlow()

    fun getProfile() {
        _profileState.value = ProfileState.Loading
        viewModelScope.launch {
            try {
                val response = apiService.getProfile()
                if (response.isSuccessful) {
                    response.body()?.data?.let {
                        _profileState.value = ProfileState.Success(it)
                    } ?: run {
                        _profileState.value = ProfileState.Error("Empty response")
                    }
                } else {
                    _profileState.value = ProfileState.Error("Failed to fetch profile: ${response.message()}")
                }
            } catch (e: Exception) {
                _profileState.value = ProfileState.Error(e.localizedMessage ?: "Unknown error")
            }
        }
    }

    fun updateProfile(fullName: String) {
        if (fullName.isBlank()) {
            _updateState.value = UpdateProfileState.Error("Name cannot be empty")
            return
        }

        _updateState.value = UpdateProfileState.Loading
        viewModelScope.launch {
            try {
                val request = UpdateProfileRequest(fullName = fullName)
                val response = apiService.updateProfile(request)
                if (response.isSuccessful) {
                    _updateState.value = UpdateProfileState.Success
                    getProfile()
                } else {
                    _updateState.value = UpdateProfileState.Error("Update failed: ${response.message()}")
                }
            } catch (e: Exception) {
                _updateState.value = UpdateProfileState.Error(e.localizedMessage ?: "Unknown error")
            }
        }
    }

    fun resetUpdateState() {
        _updateState.value = UpdateProfileState.Idle
    }

    fun signOut() {
        viewModelScope.launch {
            dataStoreManager.clearToken()
        }
    }
}