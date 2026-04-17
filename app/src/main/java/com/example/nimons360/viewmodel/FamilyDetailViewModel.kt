package com.example.nimons360.viewmodel

import android.content.Context
import com.example.nimons360.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.data.repository.FamilyActionResult
import com.example.nimons360.data.repository.FamilyDetailResult
import com.example.nimons360.data.repository.IFamilyDetailRepository
import com.example.nimons360.ui.families.FamilyDetailUiModel
import com.example.nimons360.ui.families.toUiModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FamilyDetailScreenState(
    val isLoading: Boolean = true,
    val isActionLoading: Boolean = false,
    val family: FamilyDetailUiModel? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class FamilyDetailViewModel @Inject constructor(
    private val repository: IFamilyDetailRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(FamilyDetailScreenState())
    val uiState: StateFlow<FamilyDetailScreenState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var loadedFamilyId: Int? = null

    fun loadFamilyDetail(familyId: Int, forceRefresh: Boolean = false) {
        if (!forceRefresh && loadedFamilyId == familyId && (_uiState.value.family != null || _uiState.value.isLoading)) {
            return
        }

        loadedFamilyId = familyId
        _uiState.value = _uiState.value.copy(
            isLoading = true,
            errorMessage = null
        )

        viewModelScope.launch {
            when (val result = repository.getFamilyDetail(familyId)) {
                is FamilyDetailResult.Success -> {
                    _uiState.value = FamilyDetailScreenState(
                        isLoading = false,
                        isActionLoading = false,
                        family = result.family.toUiModel()
                    )
                }
                is FamilyDetailResult.Error -> {
                    _uiState.value = FamilyDetailScreenState(
                        isLoading = false,
                        isActionLoading = false,
                        errorMessage = result.error.toUserMessage(
                            context,
                            R.string.error_load_family_detail_format
                        )
                    )
                }
            }
        }
    }

    fun joinFamily(familyCode: String) {
        val familyId = loadedFamilyId ?: return
        if (familyCode.isBlank() || _uiState.value.isActionLoading) return

        _uiState.value = _uiState.value.copy(isActionLoading = true)

        viewModelScope.launch {
            when (val result = repository.joinFamily(familyId = familyId, familyCode = familyCode)) {
                is FamilyActionResult.Success -> {
                    loadFamilyDetail(familyId = familyId, forceRefresh = true)
                }
                is FamilyActionResult.Error -> {
                    _uiState.value = _uiState.value.copy(isActionLoading = false)
                    _messages.emit(
                        result.error.toUserMessage(context, R.string.error_join_family_format)
                    )
                }
            }
        }
    }

    fun leaveFamily() {
        val familyId = loadedFamilyId ?: return
        if (_uiState.value.isActionLoading) return

        _uiState.value = _uiState.value.copy(isActionLoading = true)

        viewModelScope.launch {
            when (val result = repository.leaveFamily(familyId = familyId)) {
                is FamilyActionResult.Success -> {
                    loadFamilyDetail(familyId = familyId, forceRefresh = true)
                }
                is FamilyActionResult.Error -> {
                    _uiState.value = _uiState.value.copy(isActionLoading = false)
                    _messages.emit(
                        result.error.toUserMessage(context, R.string.error_leave_family_format)
                    )
                }
            }
        }
    }
}
