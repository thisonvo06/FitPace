package com.fitness.agent.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitness.agent.FitPaceApp
import com.fitness.agent.data.BackupManager
import com.fitness.agent.data.ExerciseGuideCatalog
import com.fitness.agent.data.entity.NutritionGoal
import com.fitness.agent.ui.training.todayDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BackupKind(val label: String) {
    DATABASE("完整数据库备份"),
    TRAINING("训练记录 CSV"),
    DIET("饮食记录 CSV"),
    WELLNESS("体重饮水 CSV"),
}

data class ProfileUiState(
    val goal: NutritionGoal = NutritionGoal(),
    val weightKg: Double? = null,
    val exerciseCount: Int = 0,
    val foodCount: Int = 0,
    val guideCount: Int = ExerciseGuideCatalog.totalCount,
    val loading: Boolean = true,
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val container = getApplication<FitPaceApp>().container
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = ProfileUiState(
                goal = container.nutritionRepository.goal(),
                weightKg = container.nutritionRepository.latestWeight()?.weightKg,
                exerciseCount = container.trainingRepository.exercises().size,
                foodCount = container.dietRepository.foods().size,
                guideCount = ExerciseGuideCatalog.totalCount,
                loading = false,
            )
        }
    }

    fun saveGoals(
        calorieText: String,
        proteinText: String,
        carbText: String,
        fatText: String,
        waterText: String,
    ) {
        viewModelScope.launch {
            container.nutritionRepository.saveGoal(
                NutritionGoal(
                    calorieTarget = calorieText.toDoubleOrNull()?.takeIf { it > 0 },
                    proteinTargetG = proteinText.toDoubleOrNull()?.takeIf { it > 0 },
                    carbTargetG = carbText.toDoubleOrNull()?.takeIf { it > 0 },
                    fatTargetG = fatText.toDoubleOrNull()?.takeIf { it > 0 },
                    waterTargetMl = waterText.toIntOrNull()?.takeIf { it > 0 },
                ),
            )
            refresh()
        }
    }

    fun logWeight(text: String) {
        val weight = text.toDoubleOrNull() ?: return
        if (weight <= 0.0) return
        viewModelScope.launch {
            container.nutritionRepository.logWeight(todayDate(), weight)
            refresh()
        }
    }

    /** 结果回调运行在主线程，返回给用户看的文件名或错误说明。 */
    fun export(kind: BackupKind, onResult: (String, Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching {
                val app = getApplication<FitPaceApp>()
                when (kind) {
                    BackupKind.DATABASE -> BackupManager.exportDatabase(app, container.database)
                    BackupKind.TRAINING -> BackupManager.exportTrainingCsv(app, container.database)
                    BackupKind.DIET -> BackupManager.exportDietCsv(app, container.database)
                    BackupKind.WELLNESS -> BackupManager.exportWellnessCsv(app, container.database)
                }
            }
            withContext(Dispatchers.Main) {
                val name = result.getOrNull()
                onResult(name ?: "导出失败：${result.exceptionOrNull()?.message ?: "未知错误"}", name != null)
            }
        }
    }
}
