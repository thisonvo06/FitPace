package com.fitness.agent.data.repository

import com.fitness.agent.data.dao.WorkoutTemplateDao
import com.fitness.agent.data.entity.TemplateFolder
import com.fitness.agent.data.entity.TemplateItem
import com.fitness.agent.data.entity.WorkoutTemplate

data class FolderWithTemplates(
    val folder: TemplateFolder,
    val templates: List<TemplateWithItems>,
)

data class TemplateWithItems(
    val template: WorkoutTemplate,
    val exerciseNames: List<String>,
)

class TemplateRepository(private val dao: WorkoutTemplateDao) {

    suspend fun folders(): List<FolderWithTemplates> {
        val templates = dao.templates().groupBy { it.folderId }
        return dao.folders().map { folder ->
            FolderWithTemplates(
                folder = folder,
                templates = (templates[folder.id] ?: emptyList()).map { template ->
                    TemplateWithItems(
                        template = template,
                        exerciseNames = dao.items(template.id).map { it.exerciseName },
                    )
                },
            )
        }
    }

    suspend fun createFolder(name: String): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1
        return dao.insertFolder(TemplateFolder(name = trimmed, createdAt = System.currentTimeMillis()))
    }

    suspend fun createTemplate(folderId: Long, name: String, exerciseNames: List<String>): Long {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return -1
        val id = dao.insertTemplate(
            WorkoutTemplate(
                folderId = folderId,
                name = trimmed,
                createdAt = System.currentTimeMillis(),
            ),
        )
        if (exerciseNames.isNotEmpty()) {
            dao.insertItems(
                exerciseNames.mapIndexed { index, exerciseName ->
                    TemplateItem(templateId = id, exerciseName = exerciseName, orderIndex = index)
                },
            )
        }
        return id
    }
}
