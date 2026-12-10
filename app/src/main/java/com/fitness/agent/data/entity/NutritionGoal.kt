package com.fitness.agent.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** 单行配置表（id 固定为 1）；目标为 null 时界面展示「--」。 */
@Entity(tableName = "nutrition_goal")
data class NutritionGoal(
    @PrimaryKey val id: Int = 1,
    val calorieTarget: Double? = null,
    val proteinTargetG: Double? = null,
    val carbTargetG: Double? = null,
    val fatTargetG: Double? = null,
    val waterTargetMl: Int? = null,
)

@Entity(
    tableName = "water_log",
    indices = [Index("date")],
)
data class WaterLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** yyyy-MM-dd */
    val date: String,
    val amountMl: Int,
    val loggedAt: Long,
)

@Entity(
    tableName = "weight_log",
    indices = [Index("date")],
)
data class WeightLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** yyyy-MM-dd */
    val date: String,
    val weightKg: Double,
    val loggedAt: Long,
)
