package com.example.nimons360.viewmodel

import android.content.Context
import com.example.nimons360.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.data.api.dto.DiscoverFamilyResponse
import com.example.nimons360.data.api.dto.MyFamilyResponse
import com.example.nimons360.data.api.dto.ProfileResponse
import com.example.nimons360.data.repository.DiscoverFamiliesLoadResult
import com.example.nimons360.data.repository.IFamiliesRepository
import com.example.nimons360.data.repository.IProfileRepository
import com.example.nimons360.data.repository.MyFamiliesLoadResult
import com.example.nimons360.data.repository.ProfileResult
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val familiesRepository: IFamiliesRepository,
    private val profileRepository: IProfileRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _myFamiliesState = MutableStateFlow<HomeState<List<MyFamilyResponse>>>(HomeState.Loading)
    val myFamiliesState: StateFlow<HomeState<List<MyFamilyResponse>>> = _myFamiliesState.asStateFlow()

    private val _discoverFamiliesState = MutableStateFlow<HomeState<List<DiscoverFamilyResponse>>>(HomeState.Loading)
    val discoverFamiliesState: StateFlow<HomeState<List<DiscoverFamilyResponse>>> = _discoverFamiliesState.asStateFlow()

    private val _profileState = MutableStateFlow<HomeState<ProfileResponse>>(HomeState.Loading)
    val profileState: StateFlow<HomeState<ProfileResponse>> = _profileState.asStateFlow()

    init {
        observeProfileUpdates()
        refresh()
    }

    fun refresh() {
        fetchProfile()
        fetchMyFamilies()
        fetchDiscoverFamilies()
    }

    private fun fetchProfile() {
        viewModelScope.launch {
            _profileState.value = HomeState.Loading
            when (val result = profileRepository.getProfile()) {
                is ProfileResult.Success -> {
                    _profileState.value = HomeState.Success(result.profile)
                }
                is ProfileResult.Error -> {
                    _profileState.value = HomeState.Error(
                        result.error.toUserMessage(context, R.string.error_load_profile_format)
                    )
                }
            }
        }
    }

    private fun observeProfileUpdates() {
        viewModelScope.launch {
            profileRepository.profileUpdates.collect { profile ->
                if (profile != null) {
                    _profileState.value = HomeState.Success(profile)
                }
            }
        }
    }

    private fun fetchMyFamilies() {
        viewModelScope.launch {
            _myFamiliesState.value = HomeState.Loading
            when (val result = familiesRepository.getMyFamiliesFull()) {
                is MyFamiliesLoadResult.Success -> {
                    _myFamiliesState.value = HomeState.Success(result.families)
                }
                is MyFamiliesLoadResult.Error -> {
                    _myFamiliesState.value = HomeState.Error(
                        result.error.toUserMessage(context, R.string.error_load_my_families_format)
                    )
                }
            }
        }
    }

    private fun fetchDiscoverFamilies() {
        viewModelScope.launch {
            _discoverFamiliesState.value = HomeState.Loading
            when (val result = familiesRepository.getDiscoverFamilies()) {
                is DiscoverFamiliesLoadResult.Success -> {
                    _discoverFamiliesState.value = HomeState.Success(result.families)
                }
                is DiscoverFamiliesLoadResult.Error -> {
                    _discoverFamiliesState.value = HomeState.Error(
                        result.error.toUserMessage(
                            context,
                            R.string.error_load_discover_families_format
                        )
                    )
                }
            }
        }
    }
}

sealed interface HomeState<out T> {
    data object Loading : HomeState<Nothing>
    data class Success<T>(val data: T) : HomeState<T>
    data class Error(val message: String) : HomeState<Nothing>
}
