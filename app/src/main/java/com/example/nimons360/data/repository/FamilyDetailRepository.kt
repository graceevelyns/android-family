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
    data class Error(val error: AppError) : FamilyDetailResult
}

sealed interface FamilyActionResult {
    data object Success : FamilyActionResult
    data class Error(val error: AppError) : FamilyActionResult
}

class FamilyDetailRepository @Inject constructor(
    private val apiService: ApiService,
    private val deviceStatusRepository: IDeviceStatusRepository
) : IFamilyDetailRepository {

    override suspend fun getFamilyDetail(familyId: Int): FamilyDetailResult {
        if (!deviceStatusRepository.isOnline()) {
            return FamilyDetailResult.Error(AppError.Offline)
        }

        return try {
            val response = apiService.getFamilyDetail(familyId)
            if (response.isSuccessful) {
                val detail = response.body()?.data
                if (detail != null) {
                    FamilyDetailResult.Success(detail.toModel())
                } else {
                    FamilyDetailResult.Error(AppError.EmptyResponse)
                }
            } else {
                FamilyDetailResult.Error(response.toHttpError())
            }
        } catch (e: Exception) {
            FamilyDetailResult.Error(AppError.Unknown(e.localizedMessage))
        }
    }

    override suspend fun joinFamily(familyId: Int, familyCode: String): FamilyActionResult {
        if (!deviceStatusRepository.isOnline()) {
            return FamilyActionResult.Error(AppError.Offline)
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
                FamilyActionResult.Error(response.toHttpError())
            }
        } catch (e: Exception) {
            FamilyActionResult.Error(AppError.Unknown(e.localizedMessage))
        }
    }

    override suspend fun leaveFamily(familyId: Int): FamilyActionResult {
        if (!deviceStatusRepository.isOnline()) {
            return FamilyActionResult.Error(AppError.Offline)
        }

        return try {
            val response = apiService.leaveFamily(
                LeaveFamilyRequest(familyId = familyId)
            )
            if (response.isSuccessful && response.body()?.data?.left == true) {
                FamilyActionResult.Success
            } else {
                FamilyActionResult.Error(response.toHttpError())
            }
        } catch (e: Exception) {
            FamilyActionResult.Error(AppError.Unknown(e.localizedMessage))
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
                email = member.email,
                profileImageUrl = member.profileImageUrl
            )
        }
    )
}
