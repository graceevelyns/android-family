package com.example.nimons360.data.repository

import com.example.nimons360.data.local.FavoriteLocationDao
import com.example.nimons360.data.local.FavoriteLocationEntity
import com.example.nimons360.data.model.FavoriteLocation
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface IFavoriteLocationRepository {
    fun observeFavoriteLocations(): Flow<List<FavoriteLocation>>
    suspend fun addFavoriteLocation(name: String, latitude: Double, longitude: Double)
    suspend fun updateFavoriteLocationName(id: Long, name: String)
    suspend fun removeFavoriteLocation(id: Long)
}

class FavoriteLocationRepository @Inject constructor(
    private val favoriteLocationDao: FavoriteLocationDao
) : IFavoriteLocationRepository {

    override fun observeFavoriteLocations(): Flow<List<FavoriteLocation>> {
        return favoriteLocationDao.observeFavoriteLocations().map { entities ->
            entities.map { entity ->
                FavoriteLocation(
                    id = entity.id,
                    name = entity.name,
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    createdAt = entity.createdAt
                )
            }
        }
    }

    override suspend fun addFavoriteLocation(name: String, latitude: Double, longitude: Double) {
        favoriteLocationDao.insertFavoriteLocation(
            FavoriteLocationEntity(
                name = name,
                latitude = latitude,
                longitude = longitude
            )
        )
    }

    override suspend fun removeFavoriteLocation(id: Long) {
        favoriteLocationDao.deleteFavoriteLocation(id)
    }

    override suspend fun updateFavoriteLocationName(id: Long, name: String) {
        favoriteLocationDao.updateFavoriteLocationName(id = id, name = name)
    }
}

