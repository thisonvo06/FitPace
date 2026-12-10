package com.fitness.agent.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.fitness.agent.data.entity.FoodLog

@Dao
interface FoodLogDao {
    @Insert
    suspend fun insert(log: FoodLog): Long

    @Query("DELETE FROM food_log WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM food_log WHERE date = :date ORDER BY id ASC")
    suspend fun byDate(date: String): List<FoodLog>

    @Query("SELECT * FROM food_log WHERE date >= :fromDate ORDER BY date ASC, id ASC")
    suspend fun since(fromDate: String): List<FoodLog>
}
