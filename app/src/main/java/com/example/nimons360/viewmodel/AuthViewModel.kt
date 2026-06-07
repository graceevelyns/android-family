package com.example.nimons360.viewmodel

import android.content.Context
import com.example.nimons360.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.data.repository.IAuthRepository
import com.example.nimons360.data.repository.LoginResult
import dagger.hilt.android.qualifiers.ApplicationContext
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
    private val authRepository: IAuthRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _loginState = MutableStateFlow<AuthState>(AuthState.Idle)
    val loginState: StateFlow<AuthState> = _loginState.asStateFlow()

    fun login(email: String, password: String) {
        val normalizedEmail = email.trim()
        val normalizedPassword = password.trim()

        if (normalizedEmail.isBlank() || normalizedPassword.isBlank()) {
            _loginState.value = AuthState.Error("Email and password cannot be empty")
            return
        }

        _loginState.value = AuthState.Loading

        viewModelScope.launch {
            when (val result = authRepository.login(email = normalizedEmail, password = normalizedPassword)) {
                is LoginResult.Success -> {
                    _loginState.value = AuthState.Success
                }
                is LoginResult.Error -> {
                    _loginState.value = AuthState.Error(
                        result.error.toUserMessage(context, R.string.error_login_format)
                    )
                }
            }
        }
    }
}
