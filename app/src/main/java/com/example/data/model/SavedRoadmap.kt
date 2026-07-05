package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "roadmaps")
data class SavedRoadmap(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val topic: String,
    val targetClassOrExam: String,
    val roadmapJson: String, // The generated response or JSON structured roadmap
    val timestamp: Long = System.currentTimeMillis()
)
