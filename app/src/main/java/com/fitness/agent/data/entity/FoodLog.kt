package com.fitness.agent.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.fitness.agent.data.MeasureType

@Entity(
    tableName = "food_log",
    indices = [Index("date")],
)
data class FoodLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** yyyy-MM-dd */
    val date: String,
    val foodName: String,
    /** weight 时为克数；count 时为个数。 */
    val quantity: Double,
    /** 记录时的营养快照：weight 为每 100g，count 为每 1 个 [unitName]。 */
    val caloriesPerBasis: Double,
    val proteinPerBasis: Double,
    val carbsPerBasis: Double,
    val fatPerBasis: Double,
    val source: String,
    val measureType: String = MeasureType.WEIGHT,
    val unitName: String = "",
    /** breakfast / lunch / dinner / snack；v2 及更早数据为空串 */
    @ColumnInfo(defaultValue = "''") val mealType: String = "",
    @ColumnInfo(defaultValue = "0") val loggedAt: Long = 0L,
) {
    fun calories(): Double = basisFactor() * caloriesPerBasis
    fun protein(): Double = basisFactor() * proteinPerBasis
    fun carbs(): Double = basisFactor() * carbsPerBasis
    fun fat(): Double = basisFactor() * fatPerBasis

    private fun basisFactor(): Double =
        if (measureType == MeasureType.COUNT) quantity else quantity / 100.0
}
