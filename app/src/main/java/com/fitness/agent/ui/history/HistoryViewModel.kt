package com.fitness.agent.ui.history

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitness.agent.FitPaceApp
import com.fitness.agent.data.repository.SessionSummary
import com.fitness.agent.domain.TrainingCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HistoryDayGroup(
    val date: String,
    val sessions: List<SessionSummary>,
) {
    val sets: Int get() = sessions.sumOf { it.sets }
    val volume: Double get() = sessions.sumOf { it.totalVolume }
    val kcal: Double get() = sessions.sumOf { it.totalKcal }
}

/** 某一天的聚合值，供趋势图使用。 */
data class DailyTrend(
    val date: String,
    val volume: Double = 0.0,
    val kcal: Double = 0.0,
    val intake: Double = 0.0,
    val weight: Double? = null,
)

data class HistoryUiState(
    val groups: List<HistoryDayGroup> = emptyList(),
    val totalVolume: Double = 0.0,
    val totalSessions: Int = 0,
    val trend: List<DailyTrend> = emptyList(),
    val loading: Boolean = true,
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val container = getApplication<FitPaceApp>().container
    private val repository = container.trainingRepository
    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val sessions = repository.recentSessions(120)
            val trend = buildTrend()
            _uiState.value = HistoryUiState(
                groups = sessions.groupBy { it.session.date }
                    .toSortedMap(compareByDescending { it })
                    .map { (date, list) -> HistoryDayGroup(date, list.reversed()) },
                totalVolume = sessions.sumOf { it.totalVolume },
                totalSessions = sessions.size,
                trend = trend,
                loading = false,
            )
        }
    }

    /** 近 30 个自然日，按日聚合训练容量 / 消耗 / 摄入 / 体重。 */
    private suspend fun buildTrend(): List<DailyTrend> {
        val today = LocalDate.now()
        val dates = (29 downTo 0).map { today.minusDays(it.toLong()).toString() }
        val from = dates.first()
        val logs = repository.logsSince(from)
        val foods = container.dietRepository.logsSince(from)
        val weights = container.nutritionRepository.weightsSince(from)
        val category = repository.exercises().associate { it.name to it.category }

        return dates.map { date ->
            val dayLogs = logs.filter { it.date == date }
            val volume = dayLogs.sumOf { TrainingCalculator.setVolume(it.weightKg, it.reps) }
            val kcal = dayLogs.groupBy { it.exerciseName }.values.sumOf { sets ->
                TrainingCalculator.sessionKcal(
                    sets,
                    category[sets.first().exerciseName] ?: TrainingCalculator.CATEGORY_COMPOUND,
                )
            }
            val intake = foods.filter { it.date == date }.sumOf { it.calories() }
            val weight = weights.lastOrNull { it.date == date }?.weightKg
            DailyTrend(date, volume, kcal, intake, weight)
        }
    }
}
