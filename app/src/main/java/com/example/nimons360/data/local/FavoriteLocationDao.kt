package com.example.nimons360.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteLocationDao {

    @Transaction
    @Query("SELECT * FROM favorite_locations ORDER BY favorite_locations.createdAt DESC")
    fun observeFavoriteLocations(): Flow<List<FavoriteLocationWithPhotosEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteLocation(entity: FavoriteLocationEntity): Long

    @Query(
        """
        UPDATE favorite_locations
        SET name = :name,
            description = :description,
            latitude = :latitude,
            longitude = :longitude,
            updatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateFavoriteLocation(
        id: Long,
        name: String,
        description: String,
        latitude: Double,
        longitude: Double,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM favorite_locations WHERE id = :id")
    suspend fun deleteFavoriteLocation(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteLocationPhoto(entities: List<FavoriteLocationPhotoEntity>)

    @Query("SELECT * FROM favorite_location_photos WHERE locationId = :locationId")
    suspend fun getPhotosForLocation(locationId: Long): List<FavoriteLocationPhotoEntity>

    @Query("DELETE FROM favorite_location_photos WHERE locationId = :locationId")
    suspend fun deletePhotosForLocation(locationId: Long)
}

