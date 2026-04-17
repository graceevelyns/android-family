package com.example.nimons360.viewmodel

import android.content.Context
import com.example.nimons360.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.data.model.FamilyListItem
import com.example.nimons360.data.repository.FamiliesLoadResult
import com.example.nimons360.data.repository.IFamiliesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FamiliesScreenState(
    val isLoading: Boolean = true,
    val allFamilies: List<FamilyListItem> = emptyList(),
    val myFamilyIds: Set<Int> = emptySet(),
    val pinnedFamilyIds: Set<Int> = emptySet(),
    val errorMessage: String? = null
)

@HiltViewModel
class FamiliesViewModel @Inject constructor(
    private val familiesRepository: IFamiliesRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(FamiliesScreenState())
    val uiState: StateFlow<FamiliesScreenState> = _uiState.asStateFlow()

    private var hasLoadedOnce = false

    init {
        viewModelScope.launch {
            familiesRepository.observePinnedFamilyIds().collect { pinnedIds ->
                _uiState.value = _uiState.value.copy(pinnedFamilyIds = pinnedIds)
            }
        }
    }

    fun loadFamilies(forceRefresh: Boolean = false) {
        if (hasLoadedOnce && !forceRefresh) return

        _uiState.value = _uiState.value.copy(
            isLoading = true,
            errorMessage = null
        )

        viewModelScope.launch {
            val allFamiliesDeferred = async { familiesRepository.getAllFamilies() }
            val myFamiliesDeferred = async { familiesRepository.getMyFamilies() }

            val allFamiliesResult = allFamiliesDeferred.await()
            val myFamiliesResult = myFamiliesDeferred.await()

            when {
                allFamiliesResult is FamiliesLoadResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = allFamiliesResult.error.toUserMessage(
                            context,
                            R.string.error_load_families_format
                        )
                    )
                }
                myFamiliesResult is FamiliesLoadResult.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = myFamiliesResult.error.toUserMessage(
                            context,
                            R.string.error_load_my_families_format
                        )
                    )
                }
                allFamiliesResult is FamiliesLoadResult.Success && myFamiliesResult is FamiliesLoadResult.Success -> {
                    hasLoadedOnce = true
                    val mergedFamilies = mergeFamilies(
                        allFamilies = allFamiliesResult.families,
                        myFamilies = myFamiliesResult.families
                    )
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        allFamilies = mergedFamilies,
                        myFamilyIds = myFamiliesResult.families.mapTo(linkedSetOf()) { it.id },
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun togglePinned(familyId: Int) {
        val shouldPin = familyId !in _uiState.value.pinnedFamilyIds
        viewModelScope.launch {
            familiesRepository.setPinned(familyId = familyId, pinned = shouldPin)
        }
    }
}

private fun mergeFamilies(
    allFamilies: List<FamilyListItem>,
    myFamilies: List<FamilyListItem>
): List<FamilyListItem> {
    val mergedById = linkedMapOf<Int, FamilyListItem>()
    allFamilies.forEach { family ->
        mergedById[family.id] = family
    }
    myFamilies.forEach { family ->
        mergedById.putIfAbsent(family.id, family)
    }
    return mergedById.values.toList()
}
