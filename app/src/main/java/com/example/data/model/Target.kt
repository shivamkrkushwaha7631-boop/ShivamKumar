package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "targets")
data class Target(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val timeline: String, // "Daily", "Weekly", "Monthly"
    val category: String, // "Physics", "Chemistry", "Math", "General", etc.
    val priority: String, // "High", "Medium", "Low"
    val isCompleted: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
