package com.example.nimons360.viewmodel

import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.data.model.ActiveMemberPresence
import com.example.nimons360.data.model.FavoriteLocation
import com.example.nimons360.data.repository.ICompassRepository
import com.example.nimons360.data.repository.IDeviceStatusRepository
import com.example.nimons360.data.repository.IFavoriteLocationRepository
import com.example.nimons360.data.repository.ILiveTrackingRepository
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
    val batteryLevel: Int = 0,
    val isCharging: Boolean = false,
    val internetStatus: String = "mobile",
    val batteryInfo: String = "-",
    val locationInfo: String = "-",
    val networkInfo: String = "Offline",
    val currentUserName: String = "Nimons User",
    val currentUserEmail: String = "-",
    val currentUserProfileImageUrl: String? = null,
    val currentUserProfileUpdatedAt: String? = null,
    val activeMembers: List<ActiveMemberPresence> = emptyList(),
    val favoriteLocations: List<FavoriteLocation> = emptyList()
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val locationRepository: ILocationRepository,
    private val compassRepository: ICompassRepository,
    private val deviceStatusRepository: IDeviceStatusRepository,
    private val liveTrackingRepository: ILiveTrackingRepository,
    private val profileRepository: IProfileRepository,
    private val favoriteLocationRepository: IFavoriteLocationRepository
) : ViewModel() {

    private val _mapState = MutableStateFlow(UserMapState())
    val mapState: StateFlow<UserMapState> = _mapState.asStateFlow()

    private var locationJob: Job? = null
    private var headingJob: Job? = null
    private var batteryJob: Job? = null
    private var chargingJob: Job? = null
    private var networkJob: Job? = null
    private var activeMembersJob: Job? = null
    private var profileJob: Job? = null
    private var favoriteLocationsJob: Job? = null

    private var lastLocation: Location? = null
    private var lastHeading: Float = 0f
    private var lastBatteryLevel: Int = 0
    private var lastIsCharging: Boolean = false
    private var lastInternetStatus: String = "mobile"
    private var lastBatteryInfo: String = "-"
    private var lastLocationInfo: String = "-"
    private var lastNetworkInfo: String = "Offline"
    private var lastCurrentUserName: String = "Nimons User"
    private var lastCurrentUserEmail: String = "-"
    private var lastCurrentUserProfileImageUrl: String? = null
    private var lastCurrentUserProfileUpdatedAt: String? = null
    private var lastActiveMembers: List<ActiveMemberPresence> = emptyList()
    private var lastFavoriteLocations: List<FavoriteLocation> = emptyList()

    init {
        viewModelScope.launch {
            profileRepository.profileUpdates.collect { profile ->
                if (profile != null) {
                    applyCurrentUserProfile(profile)
                    emitMapState()
                }
            }
        }

        favoriteLocationsJob = viewModelScope.launch {
            favoriteLocationRepository.observeFavoriteLocations().collect { favorites ->
                lastFavoriteLocations = favorites
                emitMapState()
            }
        }
    }

    fun refreshProfile() {
        profileJob?.cancel()
        profileJob = viewModelScope.launch {
            when (val profileResult = profileRepository.getProfile()) {
                is ProfileResult.Success -> {
                    applyCurrentUserProfile(profileResult.profile)
                    emitMapState()
                }
                is ProfileResult.Error -> Unit
            }
        }
    }

    fun startTracking() {
        if (locationJob != null ||
            headingJob != null ||
            batteryJob != null ||
            chargingJob != null ||
            networkJob != null ||
            activeMembersJob != null
        ) {
            refreshProfile()
            return
        }

        activeMembersJob = viewModelScope.launch {
            liveTrackingRepository.activeMembers.collect { members ->
                lastActiveMembers = members
                emitMapState()
            }
        }

        refreshProfile()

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
                lastBatteryLevel = batteryPercent
                lastBatteryInfo = "$batteryPercent%"
                emitMapState()
            }
        }

        chargingJob = viewModelScope.launch {
            deviceStatusRepository.getChargingStateUpdates().collect { isCharging ->
                lastIsCharging = isCharging
                emitMapState()
            }
        }

        networkJob = viewModelScope.launch {
            deviceStatusRepository.getNetworkTypeUpdates().collect { networkType ->
                lastInternetStatus = networkType.toSocketInternetStatus()
                lastNetworkInfo = networkType
                emitMapState()
            }
        }
    }

    fun stopTracking() {
        locationJob?.cancel()
        headingJob?.cancel()
        batteryJob?.cancel()
        chargingJob?.cancel()
        networkJob?.cancel()
        activeMembersJob?.cancel()
        profileJob?.cancel()

        locationJob = null
        headingJob = null
        batteryJob = null
        chargingJob = null
        networkJob = null
        activeMembersJob = null
        profileJob = null

        lastLocation = null
        lastHeading = 0f
        lastBatteryLevel = 0
        lastIsCharging = false
        lastInternetStatus = "mobile"
        lastBatteryInfo = "-"
        lastLocationInfo = "-"
        lastNetworkInfo = "Offline"
        lastCurrentUserName = "Nimons User"
        lastCurrentUserEmail = "-"
        lastCurrentUserProfileImageUrl = null
        lastCurrentUserProfileUpdatedAt = null
        lastActiveMembers = emptyList()

        emitMapState()
    }

    fun addFavoriteLocation(
        name: String,
        description: String,
        latitude: Double,
        longitude: Double,
        photoPaths: List<String>
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return
        val photoPathSnapshot = photoPaths.toList()

        viewModelScope.launch {
            favoriteLocationRepository.addFavoriteLocation(
                name = trimmedName,
                description = description.trim(),
                latitude = latitude,
                longitude = longitude,
                photoPaths = photoPathSnapshot
            )
        }
    }

    fun removeFavoriteLocation(id: Long) {
        viewModelScope.launch {
            favoriteLocationRepository.removeFavoriteLocation(id)
        }
    }

    fun updateFavoriteLocation(
        id: Long,
        name: String,
        description: String,
        latitude: Double,
        longitude: Double,
        photoPaths: List<String>
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isBlank()) return
        val photoPathSnapshot = photoPaths.toList()

        viewModelScope.launch {
            favoriteLocationRepository.updateFavoriteLocation(
                id = id,
                name = trimmedName,
                description = description.trim(),
                latitude = latitude,
                longitude = longitude,
                photoPaths = photoPathSnapshot
            )
        }
    }

    private fun emitMapState() {
        _mapState.value = UserMapState(
            location = lastLocation,
            heading = lastHeading,
            batteryLevel = lastBatteryLevel,
            isCharging = lastIsCharging,
            internetStatus = lastInternetStatus,
            batteryInfo = lastBatteryInfo,
            locationInfo = lastLocationInfo,
            networkInfo = lastNetworkInfo,
            currentUserName = lastCurrentUserName,
            currentUserEmail = lastCurrentUserEmail,
            currentUserProfileImageUrl = lastCurrentUserProfileImageUrl,
            currentUserProfileUpdatedAt = lastCurrentUserProfileUpdatedAt,
            activeMembers = lastActiveMembers,
            favoriteLocations = lastFavoriteLocations
        )
    }

    private fun applyCurrentUserProfile(profile: com.example.nimons360.data.api.dto.ProfileResponse) {
        val fullName = profile.fullName.trim()
        if (fullName.isNotEmpty()) {
            lastCurrentUserName = fullName
        }
        lastCurrentUserEmail = profile.email
        lastCurrentUserProfileImageUrl = profile.profileImageUrl
        lastCurrentUserProfileUpdatedAt = profile.updatedAt
    }


    private fun String.toSocketInternetStatus(): String {
        return if (equals("Wi-Fi", ignoreCase = true)) "wifi" else "mobile"
    }

    override fun onCleared() {
        stopTracking()
        super.onCleared()
    }
}
