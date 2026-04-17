package com.example.nimons360.data.repository

import com.example.nimons360.data.api.ApiService
import com.example.nimons360.data.api.dto.FamilyDetailResponse
import com.example.nimons360.data.api.dto.JoinFamilyRequest
import com.example.nimons360.data.api.dto.LeaveFamilyRequest
import com.example.nimons360.data.model.FamilyDetail
import com.example.nimons360.data.model.FamilyDetailMember
import javax.inject.Inject

interface IFamilyDetailRepository {
    suspend fun getFamilyDetail(familyId: Int): FamilyDetailResult
    suspend fun joinFamily(familyId: Int, familyCode: String): FamilyActionResult
    suspend fun leaveFamily(familyId: Int): FamilyActionResult
}

sealed interface FamilyDetailResult {
    data class Success(val family: FamilyDetail) : FamilyDetailResult
    data class Error(val message: String) : FamilyDetailResult
}

sealed interface FamilyActionResult {
    data object Success : FamilyActionResult
    data class Error(val message: String) : FamilyActionResult
}

class FamilyDetailRepository @Inject constructor(
    private val apiService: ApiService,
    private val deviceStatusRepository: IDeviceStatusRepository
) : IFamilyDetailRepository {

    override suspend fun getFamilyDetail(familyId: Int): FamilyDetailResult {
        if (!deviceStatusRepository.isOnline()) {
            return FamilyDetailResult.Error(NO_INTERNET_MESSAGE)
        }

        return try {
            val response = apiService.getFamilyDetail(familyId)
            if (response.isSuccessful) {
                val detail = response.body()?.data
                if (detail != null) {
                    FamilyDetailResult.Success(detail.toModel())
                } else {
                    FamilyDetailResult.Error("Failed to load family detail: Empty response body")
                }
            } else {
                val message = response.message().takeIf { it.isNotBlank() } ?: "HTTP ${response.code()}"
                FamilyDetailResult.Error("Failed to load family detail: $message")
            }
        } catch (e: Exception) {
            FamilyDetailResult.Error("Failed to load family detail: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    override suspend fun joinFamily(familyId: Int, familyCode: String): FamilyActionResult {
        if (!deviceStatusRepository.isOnline()) {
            return FamilyActionResult.Error(NO_INTERNET_MESSAGE)
        }

        return try {
            val response = apiService.joinFamily(
                JoinFamilyRequest(
                    familyId = familyId,
                    familyCode = familyCode
                )
            )
            if (response.isSuccessful && response.body()?.data?.joined == true) {
                FamilyActionResult.Success
            } else {
                val message = response.message().takeIf { it.isNotBlank() } ?: "HTTP ${response.code()}"
                FamilyActionResult.Error("Failed to join family: $message")
            }
        } catch (e: Exception) {
            FamilyActionResult.Error("Failed to join family: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    override suspend fun leaveFamily(familyId: Int): FamilyActionResult {
        if (!deviceStatusRepository.isOnline()) {
            return FamilyActionResult.Error(NO_INTERNET_MESSAGE)
        }

        return try {
            val response = apiService.leaveFamily(
                LeaveFamilyRequest(familyId = familyId)
            )
            if (response.isSuccessful && response.body()?.data?.left == true) {
                FamilyActionResult.Success
            } else {
                val message = response.message().takeIf { it.isNotBlank() } ?: "HTTP ${response.code()}"
                FamilyActionResult.Error("Failed to leave family: $message")
            }
        } catch (e: Exception) {
            FamilyActionResult.Error("Failed to leave family: ${e.localizedMessage ?: "Unknown error"}")
        }
    }
}

private fun FamilyDetailResponse.toModel(): FamilyDetail {
    return FamilyDetail(
        id = id,
        name = name,
        iconUrl = iconUrl,
        isMember = isMember,
        familyCode = familyCode,
        createdAt = createdAt,
        updatedAt = updatedAt,
        members = members.map { member ->
            FamilyDetailMember(
                fullName = member.fullName,
                email = member.email
            )
        }
    )
}
