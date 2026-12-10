package com.fitness.agent.data.repository

import com.fitness.agent.data.Source
import com.fitness.agent.data.dao.ExerciseLibraryDao
import com.fitness.agent.data.dao.ExerciseLogDao
import com.fitness.agent.data.dao.WorkoutSessionDao
import com.fitness.agent.data.entity.ExerciseLibrary
import com.fitness.agent.data.entity.ExerciseLog
import com.fitness.agent.data.entity.WorkoutSession
import com.fitness.agent.domain.TrainingCalculator
import com.fitness.agent.domain.TrainingTotals

data class SessionStat(
    val exerciseName: String,
    val sets: Int,
    val totalReps: Int,
    val volume: Double,
    val estimatedKcal: Double,
)

data class SessionSummary(
    val session: WorkoutSession,
    val sets: Int,
    val exerciseCount: Int,
    val totalVolume: Double,
    val totalKcal: Double,
)

data class SessionSnapshot(
    val session: WorkoutSession,
    val logs: List<ExerciseLog>,
    val stats: Map<String, SessionStat>,
    val totals: TrainingTotals,
)

class TrainingRepository(
    private val logDao: ExerciseLogDao,
    private val libraryDao: ExerciseLibraryDao,
    private val sessionDao: WorkoutSessionDao,
) {
    suspend fun exercises(): List<ExerciseLibrary> = libraryDao.all()

    suspend fun addExercise(exercise: ExerciseLibrary): Long = libraryDao.upsert(exercise)

    /** 动作使用次数（动作库卡片右上角「N 次」与「常用动作」排序）。 */
    suspend fun exerciseUsage(): Map<String, Int> =
        logDao.usageCounts().associate { it.name to it.uses }

    suspend fun lastLog(exerciseName: String): ExerciseLog? = logDao.lastByName(exerciseName)

    suspend fun activeSession(): WorkoutSession? = sessionDao.active()

    /** 首页/FAB 入口：已有进行中会话就继续，不再新建。 */
    suspend fun ensureActiveSession(date: String): WorkoutSession {
        sessionDao.active()?.let { return it }
        return createSession(date, "自由训练", emptyList())
    }

    /**
     * 计划/模版入口：空会话直接套用计划；已有记录的会话先收尾，再开新的一场，
     * 避免同一天出现两条并行的进行中会话。
     */
    suspend fun startSession(
        date: String,
        planLabel: String,
        plannedExercises: List<String> = emptyList(),
    ): WorkoutSession {
        val active = sessionDao.active()
        if (active != null) {
            val hasLogs = logDao.bySession(active.id).isNotEmpty()
            if (!hasLogs) {
                val planned = WorkoutSession.joinPlanned(plannedExercises)
                val startedAt = System.currentTimeMillis()
                sessionDao.updatePlan(active.id, planLabel, planned, startedAt)
                return active.copy(planLabel = planLabel, plannedExercises = planned, startedAt = startedAt)
            }
            sessionDao.finish(active.id, System.currentTimeMillis())
        }
        return createSession(date, planLabel, plannedExercises)
    }

    private suspend fun createSession(
        date: String,
        planLabel: String,
        plannedExercises: List<String>,
    ): WorkoutSession {
        val session = WorkoutSession(
            date = date,
            title = "第${sessionDao.countOn(date) + 1}练",
            planLabel = planLabel,
            startedAt = System.currentTimeMillis(),
            plannedExercises = WorkoutSession.joinPlanned(plannedExercises),
        )
        val id = sessionDao.insert(session)
        return session.copy(id = id)
    }

    suspend fun finishSession(sessionId: Long, endedAt: Long = System.currentTimeMillis()) =
        sessionDao.finish(sessionId, endedAt)

    suspend fun deleteSession(sessionId: Long) = sessionDao.deleteWithSets(sessionId)

    suspend fun sessionSnapshot(sessionId: Long): SessionSnapshot? {
        val session = sessionDao.byId(sessionId) ?: return null
        val logs = logDao.bySession(sessionId)
        val library = libraryDao.all().associateBy { it.name }
        val stats = logs.groupBy { it.exerciseName }.mapValues { (name, sets) ->
            val ex = library[name]
            val volume = sets.sumOf { TrainingCalculator.setVolume(it.weightKg, it.reps) }
            SessionStat(
                exerciseName = name,
                sets = sets.size,
                totalReps = sets.sumOf { it.reps },
                volume = volume,
                estimatedKcal = TrainingCalculator.sessionKcal(
                    sets,
                    ex?.category ?: TrainingCalculator.CATEGORY_COMPOUND,
                ),
            )
        }
        val totals = TrainingTotals(
            totalVolume = stats.values.sumOf { it.volume },
            totalKcal = stats.values.sumOf { it.estimatedKcal },
        )
        return SessionSnapshot(session, logs, stats, totals)
    }

    suspend fun addSet(
        sessionId: Long,
        date: String,
        exercise: ExerciseLibrary,
        setNumber: Int,
        weightKg: Double,
        reps: Int,
        isBodyweight: Boolean,
    ): Long = logDao.insert(
        ExerciseLog(
            date = date,
            exerciseName = exercise.name,
            setNumber = setNumber,
            weightKg = weightKg,
            reps = reps,
            isBodyweight = isBodyweight,
            source = Source.MANUAL,
            sessionId = sessionId,
            createdAt = System.currentTimeMillis(),
        ),
    )

    suspend fun updateSet(log: ExerciseLog) = logDao.update(log)

    suspend fun deleteSet(id: Long) = logDao.delete(id)

    suspend fun nextSetNumber(sessionId: Long, exerciseName: String): Int =
        logDao.bySession(sessionId).count { it.exerciseName == exerciseName } + 1

    suspend fun todaySessions(date: String): List<SessionSummary> =
        sessionDao.byDate(date).map { summarize(it) }

    suspend fun recentSessions(limit: Int = 60): List<SessionSummary> =
        sessionDao.recent(limit).map { summarize(it) }

    suspend fun logsSince(fromDate: String): List<ExerciseLog> = logDao.since(fromDate)

    private suspend fun summarize(session: WorkoutSession): SessionSummary {
        val logs = logDao.bySession(session.id)
        val library = libraryDao.all().associateBy { it.name }
        val volume = logs.sumOf { TrainingCalculator.setVolume(it.weightKg, it.reps) }
        val kcal = logs.groupBy { it.exerciseName }.values.sumOf { sets ->
            TrainingCalculator.sessionKcal(
                sets,
                library[sets.first().exerciseName]?.category ?: TrainingCalculator.CATEGORY_COMPOUND,
            )
        }
        return SessionSummary(
            session = session,
            sets = logs.size,
            exerciseCount = logs.map { it.exerciseName }.distinct().size,
            totalVolume = volume,
            totalKcal = kcal,
        )
    }
}
