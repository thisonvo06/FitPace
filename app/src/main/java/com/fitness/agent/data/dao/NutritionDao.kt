package com.fitness.agent.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fitness.agent.data.entity.NutritionGoal
import com.fitness.agent.data.entity.WaterLog
import com.fitness.agent.data.entity.WeightLog

@Dao
interface NutritionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: NutritionGoal)

    @Query("SELECT * FROM nutrition_goal WHERE id = 1")
    suspend fun goal(): NutritionGoal?

    @Insert
    suspend fun addWater(log: WaterLog)

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM water_log WHERE date = :date")
    suspend fun waterFor(date: String): Int

    @Insert
    suspend fun addWeight(log: WeightLog)

    @Query("SELECT * FROM weight_log ORDER BY loggedAt DESC LIMIT 1")
    suspend fun latestWeight(): WeightLog?

    @Query("SELECT * FROM weight_log WHERE date = :date ORDER BY loggedAt DESC LIMIT 1")
    suspend fun weightFor(date: String): WeightLog?

    @Query("SELECT * FROM weight_log WHERE date >= :fromDate ORDER BY date ASC, loggedAt ASC")
    suspend fun weightsSince(fromDate: String): List<WeightLog>

    @Query("SELECT * FROM water_log WHERE date >= :fromDate ORDER BY date ASC, loggedAt ASC")
    suspend fun watersSince(fromDate: String): List<WaterLog>
}
