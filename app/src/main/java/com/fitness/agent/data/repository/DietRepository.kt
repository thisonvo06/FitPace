package com.fitness.agent.data.repository

import com.fitness.agent.data.Source
import com.fitness.agent.data.dao.FoodLibraryDao
import com.fitness.agent.data.dao.FoodLogDao
import com.fitness.agent.data.entity.FoodLibrary
import com.fitness.agent.data.entity.FoodLog

data class IntakeTotals(
    val calories: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
)

class DietRepository(
    private val logDao: FoodLogDao,
    private val libraryDao: FoodLibraryDao,
) {
    suspend fun foods(): List<FoodLibrary> = libraryDao.all()

    suspend fun upsertFood(food: FoodLibrary) = libraryDao.upsert(food)

    /** quantity 的单位由食物的计量基准决定：重量为克，个数为个。 */
    suspend fun addFood(
        date: String,
        foodName: String,
        quantity: Double,
        mealType: String,
    ) {
        val food = libraryDao.byName(foodName) ?: return
        logDao.insert(
            FoodLog(
                date = date,
                foodName = food.name,
                quantity = quantity,
                caloriesPerBasis = food.caloriesPerBasis,
                proteinPerBasis = food.proteinPerBasis,
                carbsPerBasis = food.carbsPerBasis,
                fatPerBasis = food.fatPerBasis,
                source = food.source.ifEmpty { Source.PRESET },
                measureType = food.measureType,
                unitName = food.unitName,
                mealType = mealType,
                loggedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteLog(id: Long) = logDao.delete(id)

    suspend fun intakeFor(date: String): IntakeTotals {
        val logs = logDao.byDate(date)
        return IntakeTotals(
            calories = logs.sumOf { it.calories() },
            protein = logs.sumOf { it.protein() },
            carbs = logs.sumOf { it.carbs() },
            fat = logs.sumOf { it.fat() },
        )
    }

    suspend fun logsFor(date: String): List<FoodLog> = logDao.byDate(date)

    suspend fun logsSince(fromDate: String): List<FoodLog> = logDao.since(fromDate)
}
