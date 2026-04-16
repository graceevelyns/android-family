package com.example.nimons360.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.data.repository.FamilyDetailResult
import com.example.nimons360.data.repository.IFamilyDetailRepository
import com.example.nimons360.ui.families.FamilyDetailUiModel
import com.example.nimons360.ui.families.toUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FamilyDetailScreenState(
    val isLoading: Boolean = true,
    val family: FamilyDetailUiModel? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class FamilyDetailViewModel @Inject constructor(
    private val repository: IFamilyDetailRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FamilyDetailScreenState())
    val uiState: StateFlow<FamilyDetailScreenState> = _uiState.asStateFlow()

    private var loadedFamilyId: Int? = null

    fun loadFamilyDetail(familyId: Int, forceRefresh: Boolean = false) {
        if (!forceRefresh && loadedFamilyId == familyId && (_uiState.value.family != null || _uiState.value.isLoading)) {
            return
        }

        loadedFamilyId = familyId
        _uiState.value = FamilyDetailScreenState(isLoading = true)

        viewModelScope.launch {
            when (val result = repository.getFamilyDetail(familyId)) {
                is FamilyDetailResult.Success -> {
                    _uiState.value = FamilyDetailScreenState(
                        isLoading = false,
                        family = result.family.toUiModel()
                    )
                }
                is FamilyDetailResult.Error -> {
                    _uiState.value = FamilyDetailScreenState(
                        isLoading = false,
                        errorMessage = result.message
                    )
                }
            }
        }
    }
}
