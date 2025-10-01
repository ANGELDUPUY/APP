package com.example.exercise.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_points")
data class WorkoutPoint(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val workoutId: Long,
    val timestampMs: Long,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double?,
    val accuracy: Float?,
)

