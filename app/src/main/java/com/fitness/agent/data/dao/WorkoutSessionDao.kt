package com.fitness.agent.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.fitness.agent.data.entity.WorkoutSession

@Dao
abstract class WorkoutSessionDao {
    @Insert
    abstract suspend fun insert(session: WorkoutSession): Long

    @Query("SELECT * FROM workout_session WHERE endedAt IS NULL ORDER BY startedAt DESC LIMIT 1")
    abstract suspend fun active(): WorkoutSession?

    @Query("SELECT * FROM workout_session WHERE id = :id")
    abstract suspend fun byId(id: Long): WorkoutSession?

    @Query("SELECT * FROM workout_session WHERE date = :date ORDER BY startedAt ASC")
    abstract suspend fun byDate(date: String): List<WorkoutSession>

    @Query("SELECT COUNT(*) FROM workout_session WHERE date = :date")
    abstract suspend fun countOn(date: String): Int

    @Query("UPDATE workout_session SET endedAt = :endedAt WHERE id = :id")
    abstract suspend fun finish(id: Long, endedAt: Long)

    @Query(
        "UPDATE workout_session SET planLabel = :planLabel, plannedExercises = :planned, " +
            "startedAt = :startedAt WHERE id = :id",
    )
    abstract suspend fun updatePlan(id: Long, planLabel: String, planned: String, startedAt: Long)

    @Query("SELECT * FROM workout_session WHERE endedAt IS NOT NULL ORDER BY startedAt DESC LIMIT :limit")
    abstract suspend fun recent(limit: Int): List<WorkoutSession>

    @Query("DELETE FROM exercise_log WHERE sessionId = :sessionId")
    protected abstract suspend fun deleteSetsOf(sessionId: Long)

    @Query("DELETE FROM workout_session WHERE id = :sessionId")
    protected abstract suspend fun deleteById(sessionId: Long)

    /** 删除会话时连带删除其所有组记录，避免历史统计出现无主数据。 */
    @Transaction
    open suspend fun deleteWithSets(sessionId: Long) {
        deleteSetsOf(sessionId)
        deleteById(sessionId)
    }
}
