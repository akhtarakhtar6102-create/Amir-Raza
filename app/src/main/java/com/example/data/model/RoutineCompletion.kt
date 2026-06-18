package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routine_completions")
data class RoutineCompletion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val dateString: String // "yyyy-MM-dd"
)
