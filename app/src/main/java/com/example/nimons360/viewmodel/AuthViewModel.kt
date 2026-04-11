package com.example.nimons360.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.data.api.ApiService
import com.example.nimons360.data.api.dto.LoginRequest
import com.example.nimons360.data.storage.DataStoreManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class AuthState {
    data object Idle : AuthState()
    data object Loading : AuthState()
    data object Success : AuthState()
    data class Error(val message: String) : AuthState()
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val apiService: ApiService,
    private val dataStoreManager: DataStoreManager
) : ViewModel() {

    private val _loginState = MutableStateFlow<AuthState>(AuthState.Idle)
    val loginState: StateFlow<AuthState> = _loginState.asStateFlow()

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _loginState.value = AuthState.Error("Email and NIM cannot be empty")
            return
        }

        _loginState.value = AuthState.Loading

        viewModelScope.launch {
            try {
                val request = LoginRequest(email = email, password = password)
                val response = apiService.login(request)
                if (response.isSuccessful) {
                    val loginData = response.body()?.data
                    if (loginData != null) {
                        dataStoreManager.saveToken(loginData.token)
                        _loginState.value = AuthState.Success
                    }
                } else {
                    _loginState.value = AuthState.Error("Login failed: ${response.message()}")
                }
            } catch (e: Exception) {
                _loginState.value = AuthState.Error("An error occurred: ${e.localizedMessage}")
            }
        }
    }
}
