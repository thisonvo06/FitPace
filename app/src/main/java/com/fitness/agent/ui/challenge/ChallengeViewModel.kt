package com.fitness.agent.ui.challenge

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitness.agent.FitPaceApp
import com.fitness.agent.domain.TrainingCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** 挑战目标可由用户自定义，存在本地偏好里，不污染 Room schema。 */
object ChallengeTargets {
    private const val PREF = "fitness_agent_prefs"
    private const val KEY_VOLUME = "challenge_volume_target"
    private const val KEY_SESSIONS = "challenge_session_target"

    const val DEFAULT_VOLUME = 20_000.0
    const val DEFAULT_SESSIONS = 4

    fun get(context: Context): Pair<Double, Int> {
        val prefs = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return (prefs.getFloat(KEY_VOLUME, DEFAULT_VOLUME.toFloat()).toDouble()) to
            prefs.getInt(KEY_SESSIONS, DEFAULT_SESSIONS)
    }

    fun save(context: Context, volume: Double, sessions: Int) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putFloat(KEY_VOLUME, volume.toFloat())
            .putInt(KEY_SESSIONS, sessions)
            .apply()
    }
}

data class ChallengeUiState(
    val weekStart: String = "",
    val weekVolume: Double = 0.0,
    val weekSessions: Int = 0,
    val weekKcal: Double = 0.0,
    val streakDays: Int = 0,
    val volumeTarget: Double = ChallengeTargets.DEFAULT_VOLUME,
    val sessionTarget: Int = ChallengeTargets.DEFAULT_SESSIONS,
    val loading: Boolean = true,
)

class ChallengeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = getApplication<FitPaceApp>().container.trainingRepository
    private val _uiState = MutableStateFlow(ChallengeUiState())
    val uiState: StateFlow<ChallengeUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val today = LocalDate.now()
            val weekStart = today.with(DayOfWeek.MONDAY)
            val weekLogs = repository.logsSince(weekStart.toString())
            val recent = repository.logsSince(today.minusDays(60).toString())
            val dates = recent.map { it.date }.toSet()
            val (volumeTarget, sessionTarget) = ChallengeTargets.get(getApplication())

            var streak = 0
            var cursor = today
            while (dates.contains(cursor.toString())) {
                streak++
                cursor = cursor.minusDays(1)
            }

            _uiState.value = ChallengeUiState(
                weekStart = weekStart.toString(),
                weekVolume = weekLogs.sumOf { TrainingCalculator.setVolume(it.weightKg, it.reps) },
                weekSessions = weekLogs.map { it.date }.distinct().size,
                weekKcal = weekLogs.groupBy { it.exerciseName }.values.sumOf { sets ->
                    TrainingCalculator.sessionKcal(sets, TrainingCalculator.CATEGORY_COMPOUND)
                },
                streakDays = streak,
                volumeTarget = volumeTarget,
                sessionTarget = sessionTarget,
                loading = false,
            )
        }
    }

    fun saveTargets(volumeText: String, sessionsText: String): Boolean {
        val volume = volumeText.toDoubleOrNull()?.takeIf { it > 0 } ?: return false
        val sessions = sessionsText.toIntOrNull()?.takeIf { it > 0 } ?: return false
        ChallengeTargets.save(getApplication(), volume, sessions)
        refresh()
        return true
    }
}
