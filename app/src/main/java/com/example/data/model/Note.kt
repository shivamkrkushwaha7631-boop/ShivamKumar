package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val content: String,
    val subject: String,
    val timestamp: Long = System.currentTimeMillis(),
    val colorHex: String = "#FF1F1F1F" // Default card color
)
