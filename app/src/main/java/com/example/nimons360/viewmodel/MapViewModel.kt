package com.example.nimons360.viewmodel

import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.data.repository.ICompassRepository
import com.example.nimons360.data.repository.ILocationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserMapState(
    val location: Location? = null,
    val heading: Float = 0f
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val locationRepository: ILocationRepository,
    private val compassRepository: ICompassRepository
) : ViewModel() {

    private val _mapState = MutableStateFlow(UserMapState())
    val mapState: StateFlow<UserMapState> = _mapState.asStateFlow()

    private var locationJob: Job? = null
    private var headingJob: Job? = null

    private var lastLocation: Location? = null
    private var lastHeading: Float = 0f

    fun startTracking() {
        if (locationJob != null || headingJob != null) return

        locationJob = viewModelScope.launch {
            locationRepository.getLocationUpdates().collect { location ->
                lastLocation = location
                _mapState.value = UserMapState(lastLocation, lastHeading)
            }
        }

        headingJob = viewModelScope.launch {
            compassRepository.getHeadingUpdates().collect { heading ->
                lastHeading = heading
                _mapState.value = UserMapState(lastLocation, lastHeading)
            }
        }
    }

    fun stopTracking() {
        locationJob?.cancel()
        headingJob?.cancel()
        locationJob = null
        headingJob = null

        lastLocation = null
        lastHeading = 0f
        _mapState.value = UserMapState()
    }

    override fun onCleared() {
        stopTracking()
        super.onCleared()
    }
}