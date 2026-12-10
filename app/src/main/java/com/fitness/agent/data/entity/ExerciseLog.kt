package com.fitness.agent.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exercise_log",
    indices = [Index("date"), Index("sessionId")],
)
data class ExerciseLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** yyyy-MM-dd */
    val date: String,
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val isBodyweight: Boolean,
    val source: String,
    /** 归属的训练会话；v2 及更早数据为 null */
    val sessionId: Long? = null,
    @ColumnInfo(defaultValue = "0") val createdAt: Long = 0L,
)
