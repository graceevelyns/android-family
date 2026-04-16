package com.example.nimons360.data.repository

import com.example.nimons360.data.api.ApiService
import com.example.nimons360.data.api.dto.FamilySummaryResponse
import com.example.nimons360.data.api.dto.MyFamilyResponse
import com.example.nimons360.data.local.PinnedFamilyDao
import com.example.nimons360.data.local.PinnedFamilyEntity
import com.example.nimons360.data.model.FamilyListItem
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface IFamiliesRepository {
    suspend fun getAllFamilies(): FamiliesLoadResult
    suspend fun getMyFamilies(): FamiliesLoadResult
    fun observePinnedFamilyIds(): Flow<Set<Int>>
    suspend fun setPinned(familyId: Int, pinned: Boolean)
}

sealed interface FamiliesLoadResult {
    data class Success(val families: List<FamilyListItem>) : FamiliesLoadResult
    data class Error(val message: String) : FamiliesLoadResult
}

class FamiliesRepository @Inject constructor(
    private val apiService: ApiService,
    private val pinnedFamilyDao: PinnedFamilyDao
) : IFamiliesRepository {

    override suspend fun getAllFamilies(): FamiliesLoadResult {
        return try {
            val response = apiService.getAllFamilies()
            if (response.isSuccessful) {
                val families = response.body()?.data?.map { it.toModel() }
                if (families != null) {
                    FamiliesLoadResult.Success(families)
                } else {
                    FamiliesLoadResult.Error("Failed to load families: Empty response body")
                }
            } else {
                FamiliesLoadResult.Error(response.toReadableMessage("Failed to load families"))
            }
        } catch (e: Exception) {
            FamiliesLoadResult.Error("Failed to load families: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    override suspend fun getMyFamilies(): FamiliesLoadResult {
        return try {
            val response = apiService.getMyFamilies()
            if (response.isSuccessful) {
                val families = response.body()?.data?.map { it.toModel() }
                if (families != null) {
                    FamiliesLoadResult.Success(families)
                } else {
                    FamiliesLoadResult.Error("Failed to load my families: Empty response body")
                }
            } else {
                FamiliesLoadResult.Error(response.toReadableMessage("Failed to load my families"))
            }
        } catch (e: Exception) {
            FamiliesLoadResult.Error("Failed to load my families: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    override fun observePinnedFamilyIds(): Flow<Set<Int>> {
        return pinnedFamilyDao.observePinnedFamilyIds().map { it.toSet() }
    }

    override suspend fun setPinned(familyId: Int, pinned: Boolean) {
        if (pinned) {
            pinnedFamilyDao.pinFamily(PinnedFamilyEntity(familyId = familyId))
        } else {
            pinnedFamilyDao.unpinFamily(familyId = familyId)
        }
    }
}

private fun FamilySummaryResponse.toModel(): FamilyListItem {
    return FamilyListItem(
        id = id,
        name = name,
        iconUrl = iconUrl
    )
}

private fun MyFamilyResponse.toModel(): FamilyListItem {
    return FamilyListItem(
        id = id,
        name = name,
        iconUrl = iconUrl
    )
}

private fun retrofit2.Response<*>.toReadableMessage(prefix: String): String {
    val suffix = message().takeIf { it.isNotBlank() } ?: "HTTP ${code()}"
    return "$prefix: $suffix"
}
