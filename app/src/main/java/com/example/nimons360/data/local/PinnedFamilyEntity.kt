package com.example.nimons360.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pinned_families")
data class PinnedFamilyEntity(
    @PrimaryKey val familyId: Int,
    val pinnedAt: Long = System.currentTimeMillis()
)
