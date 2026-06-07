package com.example.nimons360.viewmodel

import android.content.Context
import com.example.nimons360.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.data.api.dto.ProfileResponse
import com.example.nimons360.data.repository.IProfileRepository
import com.example.nimons360.data.repository.ProfileResult
import com.example.nimons360.data.repository.UpdateProfileResult
import com.example.nimons360.data.storage.DataStoreManager
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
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
    private val profileRepository: IProfileRepository,
    private val dataStoreManager: DataStoreManager,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _profileState = MutableStateFlow<ProfileState>(ProfileState.Idle)
    val profileState: StateFlow<ProfileState> = _profileState.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateProfileState>(UpdateProfileState.Idle)
    val updateState: StateFlow<UpdateProfileState> = _updateState.asStateFlow()

    val shareLocationEnabled: StateFlow<Boolean> = dataStoreManager.getShareLocation()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    fun getProfile() {
        _profileState.value = ProfileState.Loading
        viewModelScope.launch {
            when (val result = profileRepository.getProfile()) {
                is ProfileResult.Success -> {
                    _profileState.value = ProfileState.Success(result.profile)
                }
                is ProfileResult.Error -> {
                    _profileState.value = ProfileState.Error(
                        result.error.toUserMessage(context, R.string.error_load_profile_format)
                    )
                }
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
            when (val result = profileRepository.updateProfile(fullName)) {
                is UpdateProfileResult.Success -> {
                    _updateState.value = UpdateProfileState.Success
                    getProfile()
                }
                is UpdateProfileResult.Error -> {
                    _updateState.value = UpdateProfileState.Error(
                        result.error.toUserMessage(context, R.string.error_update_profile_format)
                    )
                }
            }
        }
    }

    fun uploadPhoto(imageBytes: ByteArray) {
        _updateState.value = UpdateProfileState.Loading
        viewModelScope.launch {
            when (val result = profileRepository.uploadPhoto(imageBytes)) {
                is UpdateProfileResult.Success -> {
                    _updateState.value = UpdateProfileState.Success
                    getProfile()
                }
                is UpdateProfileResult.Error -> {
                    _updateState.value = UpdateProfileState.Error(
                        result.error.toUserMessage(context, R.string.error_update_profile_format)
                    )
                }
            }
        }
    }

    fun setShareLocation(enabled: Boolean) {
        viewModelScope.launch {
            dataStoreManager.saveShareLocation(enabled)
        }
    }

    fun resetUpdateState() {
        _updateState.value = UpdateProfileState.Idle
    }

    fun signOut(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            dataStoreManager.clearToken()
            onDone()
        }
    }
}
