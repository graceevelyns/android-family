package com.example.nimons360.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.nimons360.R
import com.example.nimons360.data.api.dto.FamilyDetailResponse
import com.example.nimons360.data.repository.CreateFamilyResult
import com.example.nimons360.data.repository.IFamiliesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface CreateFamilyUiState {
    data object Idle : CreateFamilyUiState
    data object Loading : CreateFamilyUiState
    data class Success(val family: FamilyDetailResponse) : CreateFamilyUiState
    data class Error(val message: String) : CreateFamilyUiState
}

@HiltViewModel
class CreateFamilyViewModel @Inject constructor(
    private val repository: IFamiliesRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow<CreateFamilyUiState>(CreateFamilyUiState.Idle)
    val uiState: StateFlow<CreateFamilyUiState> = _uiState.asStateFlow()

    private var selectedIconResId: Int = R.drawable.family_icon_1

    fun setIconResId(resId: Int) {
        selectedIconResId = resId
    }

    fun createFamily(name: String) {
        if (name.isBlank()) {
            _uiState.value = CreateFamilyUiState.Error("Family name cannot be empty")
            return
        }

        viewModelScope.launch {
            _uiState.value = CreateFamilyUiState.Loading

            val iconUrl = mapResIdToUrl(selectedIconResId)
            when (val result = repository.createFamily(name, iconUrl)) {
                is CreateFamilyResult.Success -> {
                    _uiState.value = CreateFamilyUiState.Success(result.family)
                }
                is CreateFamilyResult.Error -> {
                    _uiState.value = CreateFamilyUiState.Error(
                        result.error.toUserMessage(context, R.string.error_create_family_format)
                    )
                }
            }
        }
    }

    private fun mapResIdToUrl(resId: Int): String {
        val fileName = when (resId) {
            R.drawable.family_icon_1 -> "family_icon_1.png"
            R.drawable.family_icon_2 -> "family_icon_2.png"
            R.drawable.family_icon_3 -> "family_icon_3.png"
            R.drawable.family_icon_4 -> "family_icon_4.png"
            R.drawable.family_icon_5 -> "family_icon_5.png"
            R.drawable.family_icon_6 -> "family_icon_6.png"
            R.drawable.family_icon_7 -> "family_icon_7.png"
            R.drawable.family_icon_8 -> "family_icon_8.png"
            else -> "family_icon_1.png"
        }
        return "https://mad.labpro.hmif.dev/assets/$fileName"
    }
}
