package com.fitness.agent.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.fitness.agent.data.entity.TemplateFolder
import com.fitness.agent.data.entity.TemplateItem
import com.fitness.agent.data.entity.WorkoutTemplate

@Dao
interface WorkoutTemplateDao {
    @Insert
    suspend fun insertFolder(folder: TemplateFolder): Long

    @Query("SELECT * FROM template_folder ORDER BY createdAt ASC")
    suspend fun folders(): List<TemplateFolder>

    @Insert
    suspend fun insertTemplate(template: WorkoutTemplate): Long

    @Query("SELECT * FROM workout_template ORDER BY createdAt ASC")
    suspend fun templates(): List<WorkoutTemplate>

    @Insert
    suspend fun insertItems(items: List<TemplateItem>)

    @Query("SELECT * FROM template_item WHERE templateId = :templateId ORDER BY orderIndex ASC")
    suspend fun items(templateId: Long): List<TemplateItem>

    @Query("SELECT COUNT(*) FROM template_item WHERE templateId = :templateId")
    suspend fun itemCount(templateId: Long): Int
}
