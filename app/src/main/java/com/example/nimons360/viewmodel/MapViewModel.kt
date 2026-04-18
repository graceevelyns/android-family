package com.example.nimons360.viewmodel

import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.data.api.dto.ProfileResponse
import com.example.nimons360.data.repository.ICompassRepository
import com.example.nimons360.data.repository.IDeviceStatusRepository
import com.example.nimons360.data.repository.ILocationRepository
import com.example.nimons360.data.repository.IProfileRepository
import com.example.nimons360.data.repository.ProfileResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

data class UserMapState(
    val location: Location? = null,
    val heading: Float = 0f,
    val batteryInfo: String = "-",
    val locationInfo: String = "-",
    val networkInfo: String = "Offline",
    val profile: ProfileResponse? = null
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val locationRepository: ILocationRepository,
    private val compassRepository: ICompassRepository,
    private val deviceStatusRepository: IDeviceStatusRepository,
    private val profileRepository: IProfileRepository
) : ViewModel() {

    private val _mapState = MutableStateFlow(UserMapState())
    val mapState: StateFlow<UserMapState> = _mapState.asStateFlow()

    private var locationJob: Job? = null
    private var headingJob: Job? = null
    private var batteryJob: Job? = null
    private var networkJob: Job? = null

    private var lastLocation: Location? = null
    private var lastHeading: Float = 0f
    private var lastBatteryInfo: String = "-"
    private var lastLocationInfo: String = "-"
    private var lastNetworkInfo: String = "Offline"
    private var currentProfile: ProfileResponse? = null

    fun startTracking() {
        fetchProfile()

        if (locationJob != null || headingJob != null || batteryJob != null || networkJob != null) {
            return
        }

        locationJob = viewModelScope.launch {
            locationRepository.getLocationUpdates().collect { location ->
                lastLocation = location
                lastLocationInfo = String.format(
                    Locale.US,
                    "%.5f, %.5f",
                    location.latitude,
                    location.longitude
                )
                emitMapState()
            }
        }

        headingJob = viewModelScope.launch {
            compassRepository.getHeadingUpdates().collect { heading ->
                lastHeading = heading
                emitMapState()
            }
        }

        batteryJob = viewModelScope.launch {
            deviceStatusRepository.getBatteryLevelUpdates().collect { batteryPercent ->
                lastBatteryInfo = "$batteryPercent%"
                emitMapState()
            }
        }

        networkJob = viewModelScope.launch {
            deviceStatusRepository.getNetworkTypeUpdates().collect { networkType ->
                lastNetworkInfo = networkType
                emitMapState()
            }
        }
    }

    private fun fetchProfile() {
        viewModelScope.launch {
            when (val result = profileRepository.getProfile()) {
                is ProfileResult.Success -> {
                    currentProfile = result.profile
                    emitMapState()
                }
                else -> {}
            }
        }
    }

    fun stopTracking() {
        locationJob?.cancel()
        headingJob?.cancel()
        batteryJob?.cancel()
        networkJob?.cancel()

        locationJob = null
        headingJob = null
        batteryJob = null
        networkJob = null

        lastLocation = null
        lastHeading = 0f
        lastBatteryInfo = "-"
        lastLocationInfo = "-"
        lastNetworkInfo = "Offline"

        emitMapState()
    }

    private fun emitMapState() {
        _mapState.value = UserMapState(
            location = lastLocation,
            heading = lastHeading,
            batteryInfo = lastBatteryInfo,
            locationInfo = lastLocationInfo,
            networkInfo = lastNetworkInfo,
            profile = currentProfile
        )
    }

    override fun onCleared() {
        stopTracking()
        super.onCleared()
    }
}