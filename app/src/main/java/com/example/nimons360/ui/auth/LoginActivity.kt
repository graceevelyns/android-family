package com.example.nimons360.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import com.example.nimons360.MainActivity
import com.example.nimons360.R
import com.example.nimons360.data.api.ApiService
import com.example.nimons360.data.repository.IDeviceStatusRepository
import com.example.nimons360.data.auth.SessionManager
import com.example.nimons360.data.storage.DataStoreManager
import com.example.nimons360.ui.components.NoInternetDialogFragment
import com.example.nimons360.viewmodel.AuthState
import com.example.nimons360.viewmodel.AuthViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import androidx.lifecycle.repeatOnLifecycle
import javax.inject.Inject

@AndroidEntryPoint
class LoginActivity: AppCompatActivity() {
    private val viewModel: AuthViewModel by viewModels()

    @Inject
    lateinit var apiService: ApiService

    @Inject
    lateinit var dataStoreManager: DataStoreManager

    @Inject
    lateinit var sessionManager: SessionManager

    @Inject
    lateinit var deviceStatusRepository: IDeviceStatusRepository

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button
    private lateinit var progressBar: ProgressBar

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(R.style.Theme_Nimons360)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // Allow next session-expired event after user reaches login screen.
        sessionManager.resetSessionExpiredFlag()

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)
        progressBar = findViewById(R.id.progressBar)

        btnLogin.setOnClickListener {
            onClickLogin()
        }

        observeNetworkStatus()
        checkExistingSession()

        observeLoginState()
    }

    private fun checkExistingSession() {
        lifecycleScope.launch {
            // If a token already exists, verify it with /api/me before skipping login.
            val token = dataStoreManager.getToken().firstOrNull()
            if (!token.isNullOrBlank()) {
                if (!deviceStatusRepository.isOnline()) {
                    progressBar.visibility = View.GONE
                    btnLogin.isEnabled = true
                    return@launch
                }

                progressBar.visibility = View.VISIBLE
                btnLogin.isEnabled = false

                try {
                    val profileResponse = apiService.getProfile()
                    when {
                        profileResponse.isSuccessful -> navigateToMain()
                        profileResponse.code() == 409 -> {
                            dataStoreManager.clearToken()
                            progressBar.visibility = View.GONE
                            btnLogin.isEnabled = true
                        }
                        else -> {
                            progressBar.visibility = View.GONE
                            btnLogin.isEnabled = true
                        }
                    }
                } catch (e: Exception) {
                    progressBar.visibility = View.GONE
                    btnLogin.isEnabled = true
                }
            }
        }
    }

    private fun observeNetworkStatus() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                deviceStatusRepository.observeIsOnline().collect { isOnline ->
                    if (isOnline) {
                        NoInternetDialogFragment.dismiss(supportFragmentManager)
                    } else {
                        NoInternetDialogFragment.show(supportFragmentManager)
                    }
                }
            }
        }
    }

    private fun observeLoginState() {
        lifecycleScope.launch {
            viewModel.loginState.collect { state ->
                when (state) {
                    is AuthState.Idle -> {
                        progressBar.visibility = View.GONE
                        btnLogin.isEnabled = true
                    }
                    is AuthState.Loading -> {
                        progressBar.visibility = View.VISIBLE
                        btnLogin.isEnabled = false
                    }
                    is AuthState.Success -> {
                        progressBar.visibility = View.GONE
                        Toast.makeText(this@LoginActivity, "Login successful!", Toast.LENGTH_SHORT)
                            .show()
                        sessionManager.resetSessionExpiredFlag()
                        navigateToMain()
                    }
                    is AuthState.Error -> {
                        progressBar.visibility = View.GONE
                        btnLogin.isEnabled = true
                        Toast.makeText(this@LoginActivity, state.message, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun navigateToMain() {
        val intent = Intent(this@LoginActivity, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun onClickLogin() {
        val email = etEmail.text.toString()
        val password = etPassword.text.toString()
        viewModel.login(email, password)
    }
}
