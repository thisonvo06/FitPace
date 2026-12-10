package com.fitness.agent.ui.training

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitness.agent.AppContainer
import com.fitness.agent.FitPaceApp
import com.fitness.agent.data.entity.ExerciseLibrary
import com.fitness.agent.data.entity.ExerciseLog
import com.fitness.agent.data.entity.WorkoutSession
import com.fitness.agent.data.repository.SessionStat
import com.fitness.agent.domain.RestEvent
import com.fitness.agent.domain.RestState
import com.fitness.agent.domain.RestTimer
import com.fitness.agent.notify.RestAlarmScheduler
import com.fitness.agent.notify.RestNotifier
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

const val DEFAULT_REST_SECONDS = 90

fun todayDate(): String = LocalDate.now().toString()

data class TrainingUiState(
    val session: WorkoutSession? = null,
    val exercises: List<ExerciseLibrary> = emptyList(),
    val selectedExercise: ExerciseLibrary? = null,
    val plannedTotalSets: Int? = null,
    val isBodyweight: Boolean = false,
    val logs: List<ExerciseLog> = emptyList(),
    val stats: Map<String, SessionStat> = emptyMap(),
    val totalVolume: Double = 0.0,
    val totalKcal: Double = 0.0,
    val restState: RestState = RestState.Idle,
    val restRemainingSec: Int = 0,
    /** 系统未授予精确闹钟权限时为 false，提醒可能延后数分钟 */
    val exactAlarmsAllowed: Boolean = true,
    val elapsedSec: Long = 0,
    val loading: Boolean = true,
)

/** 训练会话（进行中）：录入组、实时容量/消耗、组间歇倒计时。 */
class TrainingViewModel(application: Application) : AndroidViewModel(application) {

    private val container: AppContainer =
        getApplication<FitPaceApp>().container
    private val repository = container.trainingRepository
    private val alarmScheduler = RestAlarmScheduler(application)

    private val _uiState = MutableStateFlow(TrainingUiState())
    val uiState: StateFlow<TrainingUiState> = _uiState.asStateFlow()

    private val restTimer = RestTimer()
    private var restTickerJob: Job? = null
    private var elapsedJob: Job? = null

    init {
        RestNotifier.ensureChannel(application)
        _uiState.value = _uiState.value.copy(exactAlarmsAllowed = alarmScheduler.canScheduleExact())
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val exercises = repository.exercises()
            val session = repository.activeSession()
            val selected = _uiState.value.selectedExercise
                ?.let { old -> exercises.find { it.name == old.name } }
            _uiState.value = _uiState.value.copy(
                exercises = exercises,
                session = session,
                selectedExercise = selected,
                loading = false,
            )
            if (session != null) {
                reloadSnapshot(session)
                startElapsedTicker()
            }
        }
    }

    private fun reloadSnapshot(session: WorkoutSession) {
        viewModelScope.launch {
            val snapshot = repository.sessionSnapshot(session.id) ?: return@launch
            val current = _uiState.value
            val selected = current.selectedExercise
                ?: exercisesByName(snapshot.logs.lastOrNull()?.exerciseName)
                ?: exercisesByName(snapshot.session.plannedList().firstOrNull())
                ?: current.exercises.firstOrNull()
            _uiState.value = current.copy(
                session = snapshot.session,
                selectedExercise = selected,
                logs = snapshot.logs,
                stats = snapshot.stats,
                totalVolume = snapshot.totals.totalVolume,
                totalKcal = snapshot.totals.totalKcal,
            )
        }
    }

    private fun exercisesByName(name: String?): ExerciseLibrary? =
        name?.let { n -> _uiState.value.exercises.find { it.name == n } }

    /** 供首页/FAB 调用：没有进行中的会话时新建一条「自由训练」。 */
    fun ensureSession(onReady: (() -> Unit)? = null) {
        viewModelScope.launch {
            val session = _uiState.value.session ?: repository.ensureActiveSession(todayDate())
            _uiState.value = _uiState.value.copy(session = session)
            reloadSnapshot(session)
            startElapsedTicker()
            onReady?.invoke()
        }
    }

    fun startFromPlan(name: String, plannedExercises: List<String>) {
        viewModelScope.launch {
            val session = repository.startSession(
                date = todayDate(),
                planLabel = "官方计划",
                plannedExercises = plannedExercises,
            )
            _uiState.value = _uiState.value.copy(
                session = session,
                selectedExercise = exercisesByName(plannedExercises.firstOrNull())
                    ?: _uiState.value.exercises.firstOrNull(),
            )
            reloadSnapshot(session)
            startElapsedTicker()
        }
    }

    fun startFromTemplate(name: String, plannedExercises: List<String>) {
        viewModelScope.launch {
            val session = repository.startSession(
                date = todayDate(),
                planLabel = "个人模版",
                plannedExercises = plannedExercises,
            )
            _uiState.value = _uiState.value.copy(
                session = session,
                selectedExercise = exercisesByName(plannedExercises.firstOrNull())
                    ?: _uiState.value.exercises.firstOrNull(),
            )
            reloadSnapshot(session)
            startElapsedTicker()
        }
    }

    fun selectExercise(name: String) {
        _uiState.value = _uiState.value.copy(
            selectedExercise = _uiState.value.exercises.find { it.name == name },
        )
    }

    fun setPlannedTotalSets(count: Int?) {
        _uiState.value = _uiState.value.copy(plannedTotalSets = count)
    }

    fun setBodyweight(isBodyweight: Boolean) {
        _uiState.value = _uiState.value.copy(isBodyweight = isBodyweight)
    }

    fun addSet(weightText: String, repsText: String): Boolean {
        val state = _uiState.value
        val session = state.session ?: return false
        val exercise = state.selectedExercise ?: return false
        val reps = repsText.toIntOrNull() ?: return false
        if (reps <= 0) return false
        val weight = when {
            weightText.isBlank() && state.isBodyweight -> exercise.defaultBodyweightKg
            else -> weightText.toDoubleOrNull() ?: return false
        }
        viewModelScope.launch {
            // 组序号以落库状态为准，避免连续快速录入时读到过期内存快照
            val setNumber = repository.nextSetNumber(session.id, exercise.name)
            repository.addSet(
                sessionId = session.id,
                date = session.date,
                exercise = exercise,
                setNumber = setNumber,
                weightKg = weight,
                reps = reps,
                isBodyweight = state.isBodyweight,
            )
            reloadSnapshot(_uiState.value.session ?: session)
            // 双通道判定（PRD F1.5）：未预设总组数时进入等待表态；
            // 预设时按 当前组 < 总组数 自动开始倒计时，到达总组数则直接收尾。
            val total = _uiState.value.plannedTotalSets
            if (total == null) {
                restTimer.onEvent(RestEvent.SetEntered(setNumber))
            } else if (setNumber < total) {
                restTimer.onEvent(startEvent(exercise, setNumber))
            } else {
                restTimer.onEvent(RestEvent.End(SystemClock.elapsedRealtime()))
            }
            updateRestState()
            if (restTimer.state() is RestState.Counting) {
                armAlarm()
                startRestTicker()
            }
        }
        return true
    }

    /** 本场动作窗口内删除单组后，立即重算快照，保持实时统计一致。 */
    fun deleteSet(logId: Long) {
        viewModelScope.launch {
            repository.deleteSet(logId)
            _uiState.value.session?.let { reloadSnapshot(it) }
        }
    }

    fun onContinue() {
        val exercise = _uiState.value.selectedExercise ?: return
        val completed = restTimer.lastCompletedSet() ?: return
        restTimer.onEvent(startEvent(exercise, completed, asContinue = true))
        updateRestState()
        armAlarm()
        startRestTicker()
    }

    fun onEnd() {
        restTimer.onEvent(RestEvent.End(SystemClock.elapsedRealtime()))
        restTickerJob?.cancel()
        alarmScheduler.cancel()
        updateRestState()
    }

    fun onSkip() {
        restTimer.onEvent(RestEvent.Skip(SystemClock.elapsedRealtime()))
        restTickerJob?.cancel()
        alarmScheduler.cancel()
        updateRestState()
    }

    fun finishSession(onDone: () -> Unit = {}) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            repository.finishSession(session.id)
            restTickerJob?.cancel()
            elapsedJob?.cancel()
            alarmScheduler.cancel()
            restTimer.onEvent(RestEvent.End(SystemClock.elapsedRealtime()))
            _uiState.value = TrainingUiState(exercises = _uiState.value.exercises, loading = false)
            onDone()
        }
    }

    /** 到点提醒交给系统闹钟，协程只刷 UI；两者共用同一通知 id，重复投递也只会覆盖。 */
    private fun armAlarm() {
        val state = restTimer.state() as? RestState.Counting ?: return
        alarmScheduler.schedule(
            remainingMs = state.targetEndElapsedMs - SystemClock.elapsedRealtime(),
            nextSetNumber = state.justCompletedSet + 1,
        )
    }

    private fun startEvent(
        exercise: ExerciseLibrary,
        setNumber: Int,
        asContinue: Boolean = false,
    ): RestEvent {
        val seconds = exercise.targetRestSeconds ?: DEFAULT_REST_SECONDS
        val now = SystemClock.elapsedRealtime()
        val target = now + seconds * 1000L
        return if (asContinue) {
            RestEvent.Continue(setNumber, seconds, now, target)
        } else {
            RestEvent.AutoStart(setNumber, seconds, now, target)
        }
    }

    private fun startRestTicker() {
        restTickerJob?.cancel()
        restTickerJob = viewModelScope.launch {
            while (true) {
                val state = restTimer.state()
                if (state !is RestState.Counting) {
                    _uiState.value = _uiState.value.copy(restRemainingSec = 0)
                    break
                }
                // 按目标时间戳重算剩余，后台/锁屏恢复后不漂移（TDD 4.1）
                val remainingMs = state.targetEndElapsedMs - SystemClock.elapsedRealtime()
                if (remainingMs <= 0L) {
                    restTimer.onEvent(RestEvent.Expired(state.targetEndElapsedMs))
                    updateRestState()
                    break
                }
                _uiState.value = _uiState.value.copy(restRemainingSec = ((remainingMs + 999) / 1000).toInt())
                delay(200)
            }
        }
    }

    private fun startElapsedTicker() {
        if (elapsedJob?.isActive == true) return
        elapsedJob = viewModelScope.launch {
            while (true) {
                val session = _uiState.value.session
                if (session == null || session.endedAt != null) {
                    _uiState.value = _uiState.value.copy(elapsedSec = 0)
                    break
                }
                _uiState.value = _uiState.value.copy(elapsedSec = session.durationSec())
                delay(1000)
            }
        }
    }

    private fun updateRestState() {
        _uiState.value = _uiState.value.copy(restState = restTimer.state())
    }
}
