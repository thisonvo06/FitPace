package com.fitness.agent.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "workout_session",
    indices = [Index("date")],
)
data class WorkoutSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** yyyy-MM-dd */
    val date: String,
    /** 当日第 N 练，如「第1练」 */
    val title: String,
    /** 来源标签：自由训练 / 官方计划 / 个人模版 */
    val planLabel: String,
    val startedAt: Long,
    /** null 表示仍在进行中 */
    val endedAt: Long? = null,
    /** 模版预设动作名，以「|」分隔 */
    val plannedExercises: String = "",
) {
    fun plannedList(): List<String> = plannedExercises.split('|').filter { it.isNotBlank() }

    fun durationSec(nowMs: Long = System.currentTimeMillis()): Long =
        ((endedAt ?: nowMs) - startedAt).coerceAtLeast(0L) / 1000

    companion object {
        fun joinPlanned(names: List<String>): String = names.joinToString("|")
    }
}
