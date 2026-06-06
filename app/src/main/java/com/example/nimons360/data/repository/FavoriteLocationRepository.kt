package com.example.nimons360.data.repository

import android.content.Context
import com.example.nimons360.data.local.FavoriteLocationDao
import com.example.nimons360.data.local.FavoriteLocationEntity
import com.example.nimons360.data.local.FavoriteLocationPhotoEntity
import com.example.nimons360.data.model.FavoriteLocation
import com.example.nimons360.data.model.FavoriteLocationPhoto
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface IFavoriteLocationRepository {
    fun observeFavoriteLocations(): Flow<List<FavoriteLocation>>
    suspend fun addFavoriteLocation(
        name: String,
        description: String,
        latitude: Double,
        longitude: Double,
        photoPaths: List<String>
    ): Long
    suspend fun updateFavoriteLocation(
        id: Long,
        name: String,
        description: String,
        latitude: Double,
        longitude: Double,
        photoPaths: List<String>
    )
    suspend fun removeFavoriteLocation(id: Long)
}

class FavoriteLocationRepository @Inject constructor(
    private val favoriteLocationDao: FavoriteLocationDao,
    @ApplicationContext private val context: Context
) : IFavoriteLocationRepository {

    override fun observeFavoriteLocations(): Flow<List<FavoriteLocation>> {
        return favoriteLocationDao.observeFavoriteLocations().map { entities ->
            entities.map { entity ->
                FavoriteLocation(
                    id = entity.location.id,
                    name = entity.location.name,
                    description = entity.location.description,
                    latitude = entity.location.latitude,
                    longitude = entity.location.longitude,
                    createdAt = entity.location.createdAt,
                    updatedAt = entity.location.updatedAt,
                    photos = entity.photos.map { photo ->
                        FavoriteLocationPhoto(
                            id = photo.id,
                            locationId = photo.locationId,
                            filePath = photo.filePath,
                            createdAt = photo.createdAt
                        )
                    }
                )
            }
        }
    }

    override suspend fun addFavoriteLocation(
        name: String,
        description: String,
        latitude: Double,
        longitude: Double,
        photoPaths: List<String>
    ): Long {
        val locationId = favoriteLocationDao.insertFavoriteLocation(
            FavoriteLocationEntity(
                name = name,
                description = description,
                latitude = latitude,
                longitude = longitude
            )
        )
        insertPhotoPaths(locationId, photoPaths)
        return locationId
    }

    override suspend fun removeFavoriteLocation(id: Long) {
        favoriteLocationDao.getPhotosForLocation(id).forEach { photo ->
            deleteOwnedPhotoFile(photo.filePath)
        }
        favoriteLocationDao.deleteFavoriteLocation(id)
    }

    override suspend fun updateFavoriteLocation(
        id: Long,
        name: String,
        description: String,
        latitude: Double,
        longitude: Double,
        photoPaths: List<String>
    ) {
        val previousPhotos = favoriteLocationDao.getPhotosForLocation(id)
        val nextPaths = photoPaths.toSet()

        previousPhotos
            .filter { it.filePath !in nextPaths }
            .forEach { deleteOwnedPhotoFile(it.filePath) }

        favoriteLocationDao.updateFavoriteLocation(
            id = id,
            name = name,
            description = description,
            latitude = latitude,
            longitude = longitude
        )
        favoriteLocationDao.deletePhotosForLocation(id)
        insertPhotoPaths(id, photoPaths)
    }

    private suspend fun insertPhotoPaths(locationId: Long, photoPaths: List<String>) {
        if (photoPaths.isEmpty()) return

        favoriteLocationDao.insertFavoriteLocationPhoto(
            photoPaths.distinct().map { path ->
                FavoriteLocationPhotoEntity(
                    locationId = locationId,
                    filePath = path
                )
            }
        )
    }

    private fun deleteOwnedPhotoFile(filePath: String) {
        val photoFile = File(filePath)
        val photosDir = File(context.filesDir, PHOTO_DIR_NAME).canonicalFile
        val targetFile = runCatching { photoFile.canonicalFile }.getOrNull() ?: return

        if (targetFile.path == photosDir.path || targetFile.path.startsWith(photosDir.path + File.separator)) {
            runCatching { targetFile.delete() }
        }
    }

    companion object {
        private const val PHOTO_DIR_NAME = "favorite_location_photos"
    }
}

