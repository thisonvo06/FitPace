package com.fitness.agent.data.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitness.agent.data.MeasureType

@Entity(
    tableName = "food_library",
    indices = [Index(value = ["name"], unique = true)],
)
data class FoodLibrary(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** weight 时为每 100g 营养值；count 时为每 1 个 [unitName] 的营养值。 */
    val caloriesPerBasis: Double,
    val proteinPerBasis: Double,
    val carbsPerBasis: Double,
    val fatPerBasis: Double,
    val source: String,
    val measureType: String = MeasureType.WEIGHT,
    /** 仅 count 基准使用，如“个”“瓶”“袋”。 */
    val unitName: String = "",
)
