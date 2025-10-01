package com.example.exercise.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutDao {
    @Insert
    suspend fun insert(workout: Workout): Long

    @Query("SELECT * FROM workouts ORDER BY startTimeMs DESC")
    fun observeAll(): Flow<List<Workout>>

    @Query("DELETE FROM workouts")
    suspend fun clear()
}

@Dao
interface WorkoutPointDao {
    @Insert
    suspend fun insertAll(points: List<WorkoutPoint>)

    @Query("SELECT * FROM workout_points WHERE workoutId = :workoutId ORDER BY timestampMs ASC")
    fun observeForWorkout(workoutId: Long): Flow<List<WorkoutPoint>>
}

