package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.Target
import kotlinx.coroutines.flow.Flow

@Dao
interface TargetDao {
    @Query("SELECT * FROM targets ORDER BY timestamp DESC")
    fun getAllTargets(): Flow<List<Target>>

    @Query("SELECT * FROM targets WHERE timeline = :timeline ORDER BY timestamp DESC")
    fun getTargetsByTimeline(timeline: String): Flow<List<Target>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTarget(target: Target)

    @Update
    suspend fun updateTarget(target: Target)

    @Query("DELETE FROM targets WHERE id = :id")
    suspend fun deleteTargetById(id: Int)
}
