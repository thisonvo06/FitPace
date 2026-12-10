package com.fitness.agent.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitness.agent.AppContainer
import com.fitness.agent.FitPaceApp
import com.fitness.agent.data.entity.ExerciseLibrary
import com.fitness.agent.data.entity.FoodLibrary
import com.fitness.agent.data.entity.FoodLog
import com.fitness.agent.data.entity.NutritionGoal
import com.fitness.agent.data.repository.FolderWithTemplates
import com.fitness.agent.data.repository.IntakeTotals
import com.fitness.agent.data.repository.SessionSummary
import com.fitness.agent.ui.training.todayDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomeUiState(
    val date: String = todayDate(),
    val intake: IntakeTotals = IntakeTotals(0.0, 0.0, 0.0, 0.0),
    val goal: NutritionGoal = NutritionGoal(),
    val waterMl: Int = 0,
    val weightKg: Double? = null,
    val burnedKcal: Double = 0.0,
    val sessions: List<SessionSummary> = emptyList(),
    val foods: List<FoodLibrary> = emptyList(),
    val foodLogs: List<FoodLog> = emptyList(),
    val folders: List<FolderWithTemplates> = emptyList(),
    val exercises: List<ExerciseLibrary> = emptyList(),
    val loading: Boolean = true,
) {
    /** 正数 = 热量盈余（摄入高于运动消耗）。 */
    val netBalance: Double get() = intake.calories - burnedKcal
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val container: AppContainer = getApplication<FitPaceApp>().container

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val state = _uiState.value
            val date = todayDate()
            val intake = container.dietRepository.intakeFor(date)
            val goal = container.nutritionRepository.goal()
            val water = container.nutritionRepository.waterFor(date)
            val weight = container.nutritionRepository.latestWeight()?.weightKg
            val sessions = container.trainingRepository.todaySessions(date)
            val folders = container.templateRepository.folders()
            val foods = container.dietRepository.foods()
            val logs = container.dietRepository.logsFor(date)
            _uiState.value = state.copy(
                date = date,
                intake = intake,
                goal = goal,
                waterMl = water,
                weightKg = weight,
                burnedKcal = sessions.sumOf { it.totalKcal },
                sessions = sessions,
                folders = folders,
                foods = foods,
                foodLogs = logs,
                exercises = container.trainingRepository.exercises(),
                loading = false,
            )
        }
    }

    fun addFood(mealType: String, foodName: String, quantityText: String) {
        val quantity = quantityText.toDoubleOrNull() ?: return
        if (quantity <= 0.0) return
        viewModelScope.launch {
            container.dietRepository.addFood(todayDate(), foodName, quantity, mealType)
            refresh()
        }
    }

    fun deleteFood(logId: Long) {
        viewModelScope.launch {
            container.dietRepository.deleteLog(logId)
            refresh()
        }
    }

    fun deleteSession(sessionId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            container.trainingRepository.deleteSession(sessionId)
            refresh()
            onDeleted()
        }
    }

    fun addWater(amountMl: Int) {
        if (amountMl <= 0) return
        viewModelScope.launch {
            container.nutritionRepository.addWater(todayDate(), amountMl)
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

    fun createFolder(name: String) {
        viewModelScope.launch {
            container.templateRepository.createFolder(name)
            refresh()
        }
    }

    fun createTemplate(folderId: Long, name: String, exerciseNames: List<String>) {
        viewModelScope.launch {
            container.templateRepository.createTemplate(folderId, name, exerciseNames)
            refresh()
        }
    }
}
