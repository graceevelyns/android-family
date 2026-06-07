package com.example.nimons360.data.model

data class FavoriteLocation(
    val id: Long,
    val name: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val photos: List<FavoriteLocationPhoto> = emptyList()
)

data class FavoriteLocationPhoto(
    val id: Long,
    val locationId: Long,
    val filePath: String,
    val createdAt: Long
)
