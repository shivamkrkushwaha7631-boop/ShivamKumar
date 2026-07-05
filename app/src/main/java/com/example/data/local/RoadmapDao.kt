package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.SavedRoadmap
import kotlinx.coroutines.flow.Flow

@Dao
interface RoadmapDao {
    @Query("SELECT * FROM roadmaps ORDER BY timestamp DESC")
    fun getAllRoadmaps(): Flow<List<SavedRoadmap>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoadmap(roadmap: SavedRoadmap)

    @Query("DELETE FROM roadmaps WHERE id = :id")
    suspend fun deleteRoadmapById(id: Int)
}
