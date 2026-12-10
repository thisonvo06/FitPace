package com.fitness.agent.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.fitness.agent.data.entity.FoodLibrary

@Dao
interface FoodLibraryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(food: FoodLibrary): Long

    @Query("SELECT * FROM food_library ORDER BY id ASC")
    suspend fun all(): List<FoodLibrary>

    @Query("SELECT * FROM food_library WHERE name = :name LIMIT 1")
    suspend fun byName(name: String): FoodLibrary?
}
