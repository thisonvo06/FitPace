package com.fitness.agent.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.fitness.agent.data.entity.ExerciseLog

data class ExerciseUsage(val name: String, val uses: Int)

@Dao
interface ExerciseLogDao {
    @Insert
    suspend fun insert(log: ExerciseLog): Long

    @Update
    suspend fun update(log: ExerciseLog)

    @Query("DELETE FROM exercise_log WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM exercise_log WHERE date = :date ORDER BY id ASC")
    suspend fun byDate(date: String): List<ExerciseLog>

    @Query("SELECT * FROM exercise_log WHERE sessionId = :sessionId ORDER BY id ASC")
    suspend fun bySession(sessionId: Long): List<ExerciseLog>

    @Query("SELECT * FROM exercise_log WHERE exerciseName = :name ORDER BY id DESC LIMIT 1")
    suspend fun lastByName(name: String): ExerciseLog?

    @Query("SELECT * FROM exercise_log WHERE date >= :fromDate ORDER BY date ASC, id ASC")
    suspend fun since(fromDate: String): List<ExerciseLog>

    @Query("SELECT exerciseName AS name, COUNT(*) AS uses FROM exercise_log GROUP BY exerciseName")
    suspend fun usageCounts(): List<ExerciseUsage>
}
