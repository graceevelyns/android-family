package com.example.nimons360.data.repository

import com.example.nimons360.data.api.ApiService
import com.example.nimons360.data.api.dto.FamilyDetailResponse
import com.example.nimons360.data.model.FamilyDetail
import com.example.nimons360.data.model.FamilyDetailMember
import javax.inject.Inject

interface IFamilyDetailRepository {
    suspend fun getFamilyDetail(familyId: Int): FamilyDetailResult
}

sealed interface FamilyDetailResult {
    data class Success(val family: FamilyDetail) : FamilyDetailResult
    data class Error(val message: String) : FamilyDetailResult
}

class FamilyDetailRepository @Inject constructor(
    private val apiService: ApiService
) : IFamilyDetailRepository {

    override suspend fun getFamilyDetail(familyId: Int): FamilyDetailResult {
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
