package com.example.nimons360.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PinnedFamilyDao {

    @Query("SELECT familyId FROM pinned_families")
    fun observePinnedFamilyIds(): Flow<List<Int>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun pinFamily(entity: PinnedFamilyEntity)

    @Query("DELETE FROM pinned_families WHERE familyId = :familyId")
    suspend fun unpinFamily(familyId: Int)
}
