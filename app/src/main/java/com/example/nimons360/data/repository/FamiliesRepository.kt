package com.example.nimons360.data.repository

import com.example.nimons360.data.api.ApiService
import com.example.nimons360.data.api.dto.CreateFamilyRequest
import com.example.nimons360.data.api.dto.DiscoverFamilyResponse
import com.example.nimons360.data.api.dto.FamilyDetailResponse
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
    suspend fun getDiscoverFamilies(): DiscoverFamiliesLoadResult
    fun observePinnedFamilyIds(): Flow<Set<Int>>
    suspend fun setPinned(familyId: Int, pinned: Boolean)
    suspend fun getMyFamiliesFull(): MyFamiliesLoadResult
    suspend fun createFamily(name: String, iconUrl: String): CreateFamilyResult
}

sealed interface FamiliesLoadResult {
    data class Success(val families: List<FamilyListItem>) : FamiliesLoadResult
    data class Error(val message: String) : FamiliesLoadResult
}

sealed interface DiscoverFamiliesLoadResult {
    data class Success(val families: List<DiscoverFamilyResponse>) : DiscoverFamiliesLoadResult
    data class Error(val message: String) : DiscoverFamiliesLoadResult
}

sealed interface MyFamiliesLoadResult {
    data class Success(val families: List<MyFamilyResponse>) : MyFamiliesLoadResult
    data class Error(val message: String) : MyFamiliesLoadResult
}

sealed interface CreateFamilyResult {
    data class Success(val family: FamilyDetailResponse) : CreateFamilyResult
    data class Error(val message: String) : CreateFamilyResult
}

class FamiliesRepository @Inject constructor(
    private val apiService: ApiService,
    private val pinnedFamilyDao: PinnedFamilyDao,
    private val deviceStatusRepository: IDeviceStatusRepository
) : IFamiliesRepository {

    override suspend fun getAllFamilies(): FamiliesLoadResult {
        if (!deviceStatusRepository.isOnline()) {
            return FamiliesLoadResult.Error(NO_INTERNET_MESSAGE)
        }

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
        if (!deviceStatusRepository.isOnline()) {
            return FamiliesLoadResult.Error(NO_INTERNET_MESSAGE)
        }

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

    override suspend fun getMyFamiliesFull(): MyFamiliesLoadResult {
        if (!deviceStatusRepository.isOnline()) {
            return MyFamiliesLoadResult.Error(NO_INTERNET_MESSAGE)
        }

        return try {
            val response = apiService.getMyFamilies()
            if (response.isSuccessful) {
                val families = response.body()?.data
                if (families != null) {
                    MyFamiliesLoadResult.Success(families)
                } else {
                    MyFamiliesLoadResult.Error("Failed to load my families: Empty response body")
                }
            } else {
                MyFamiliesLoadResult.Error(response.toReadableMessage("Failed to load my families"))
            }
        } catch (e: Exception) {
            MyFamiliesLoadResult.Error("Failed to load my families: ${e.localizedMessage ?: "Unknown error"}")
        }
    }

    override suspend fun getDiscoverFamilies(): DiscoverFamiliesLoadResult {
        if (!deviceStatusRepository.isOnline()) {
            return DiscoverFamiliesLoadResult.Error(NO_INTERNET_MESSAGE)
        }

        return try {
            val response = apiService.getDiscoverFamilies()
            if (response.isSuccessful) {
                val families = response.body()?.data
                if (families != null) {
                    DiscoverFamiliesLoadResult.Success(families)
                } else {
                    DiscoverFamiliesLoadResult.Error("Failed to load discover families: Empty response body")
                }
            } else {
                DiscoverFamiliesLoadResult.Error(response.toReadableMessage("Failed to load discover families"))
            }
        } catch (e: Exception) {
            DiscoverFamiliesLoadResult.Error("Failed to load discover families: ${e.localizedMessage ?: "Unknown error"}")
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

    override suspend fun createFamily(name: String, iconUrl: String): CreateFamilyResult {
        if (!deviceStatusRepository.isOnline()) {
            return CreateFamilyResult.Error(NO_INTERNET_MESSAGE)
        }

        return try {
            val request = CreateFamilyRequest(name = name, iconUrl = iconUrl)
            val response = apiService.createFamily(request)
            if (response.isSuccessful) {
                val data = response.body()?.data
                if (data != null) {
                    CreateFamilyResult.Success(data)
                } else {
                    CreateFamilyResult.Error("Failed to create family: Empty response body")
                }
            } else {
                CreateFamilyResult.Error(response.toReadableMessage("Failed to create family"))
            }
        } catch (e: Exception) {
            CreateFamilyResult.Error("Failed to create family: ${e.localizedMessage ?: "Unknown error"}")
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
