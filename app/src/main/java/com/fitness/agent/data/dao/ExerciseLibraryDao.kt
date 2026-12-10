package com.fitness.agent.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fitness.agent.data.entity.ExerciseLibrary

@Dao
interface ExerciseLibraryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(exercise: ExerciseLibrary): Long

    @Query("SELECT * FROM exercise_library ORDER BY id ASC")
    suspend fun all(): List<ExerciseLibrary>

    @Query("SELECT * FROM exercise_library WHERE name = :name LIMIT 1")
    suspend fun byName(name: String): ExerciseLibrary?
}
