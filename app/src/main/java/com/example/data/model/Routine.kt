package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routines")
data class Routine(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconEmoji: String,
    val category: String, // "MORNING", "AFTERNOON", "EVENING"
    val scheduledTime: String, // e.g., "08:00 AM"
    val isEnabled: Boolean = true,
    val orderIndex: Int = 0
)
