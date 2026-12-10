package com.fitness.agent.data.repository

import com.fitness.agent.data.dao.NutritionDao
import com.fitness.agent.data.entity.NutritionGoal
import com.fitness.agent.data.entity.WaterLog
import com.fitness.agent.data.entity.WeightLog

class NutritionRepository(private val dao: NutritionDao) {

    suspend fun goal(): NutritionGoal = dao.goal() ?: NutritionGoal()

    suspend fun saveGoal(goal: NutritionGoal) = dao.upsertGoal(goal.copy(id = 1))

    suspend fun addWater(date: String, amountMl: Int) {
        if (amountMl <= 0) return
        dao.addWater(WaterLog(date = date, amountMl = amountMl, loggedAt = System.currentTimeMillis()))
    }

    suspend fun waterFor(date: String): Int = dao.waterFor(date)

    suspend fun logWeight(date: String, weightKg: Double) {
        if (weightKg <= 0.0) return
        dao.addWeight(WeightLog(date = date, weightKg = weightKg, loggedAt = System.currentTimeMillis()))
    }

    suspend fun latestWeight(): WeightLog? = dao.latestWeight()

    suspend fun weightFor(date: String): WeightLog? = dao.weightFor(date)

    suspend fun weightsSince(fromDate: String): List<WeightLog> = dao.weightsSince(fromDate)

    suspend fun watersSince(fromDate: String): List<WaterLog> = dao.watersSince(fromDate)
}
