package com.example.nimons360.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "favorite_locations")
data class FavoriteLocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "favorite_location_photos",
    foreignKeys = [
        ForeignKey(
            entity = FavoriteLocationEntity::class,
            parentColumns = ["id"],
            childColumns = ["locationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["locationId"])]
)
data class FavoriteLocationPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val locationId: Long,
    val filePath: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class FavoriteLocationWithPhotosEntity(
    @Embedded val location: FavoriteLocationEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "locationId"
    )
    val photos: List<FavoriteLocationPhotoEntity>
)
