package com.example.nimons360.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteLocationDao {

    @Query("SELECT * FROM favorite_locations ORDER BY createdAt DESC")
    fun observeFavoriteLocations(): Flow<List<FavoriteLocationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteLocation(entity: FavoriteLocationEntity)

    @Query("UPDATE favorite_locations SET name = :name WHERE id = :id")
    suspend fun updateFavoriteLocationName(id: Long, name: String)

    @Query("DELETE FROM favorite_locations WHERE id = :id")
    suspend fun deleteFavoriteLocation(id: Long)
}

