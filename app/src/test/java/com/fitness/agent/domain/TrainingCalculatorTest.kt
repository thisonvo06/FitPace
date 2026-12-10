package com.fitness.agent.domain

import com.fitness.agent.data.entity.ExerciseLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrainingCalculatorTest {

    private fun log(weight: Double, reps: Int) = ExerciseLog(
        date = "2026-10-25",
        exerciseName = "深蹲",
        setNumber = 1,
        weightKg = weight,
        reps = reps,
        isBodyweight = false,
        source = "manual",
    )

    @Test
    fun `set volume is weight times reps`() {
        assertEquals(2500.0, TrainingCalculator.setVolume(100.0, 25), 1e-9)
    }

    @Test
    fun `session volume sums all sets`() {
        val logs = listOf(log(100.0, 10), log(80.0, 12))
        assertEquals(1960.0, TrainingCalculator.exerciseVolume(logs), 1e-9)
    }

    @Test
    fun `compound coefficient is higher than isolation`() {
        val logs = listOf(log(100.0, 10))
        val compound = TrainingCalculator.sessionKcal(logs, TrainingCalculator.CATEGORY_COMPOUND)
        val isolation = TrainingCalculator.sessionKcal(logs, TrainingCalculator.CATEGORY_ISOLATION)
        val baseline = TrainingCalculator.DEFAULT_SET_BASELINE_KCAL
        assertEquals(
            1000.0 * TrainingCalculator.DEFAULT_COMPOUND_COEFFICIENT + baseline,
            compound,
            1e-9,
        )
        assertEquals(
            1000.0 * TrainingCalculator.DEFAULT_ISOLATION_COEFFICIENT + baseline,
            isolation,
            1e-9,
        )
        assertTrue(compound > isolation)
    }

    @Test
    fun `long rest applies downward adjustment to work term only`() {
        val logs = listOf(log(100.0, 10))
        val base = TrainingCalculator.sessionKcal(logs, TrainingCalculator.CATEGORY_COMPOUND, avgRestSec = 60)
        val adjusted = TrainingCalculator.sessionKcal(logs, TrainingCalculator.CATEGORY_COMPOUND, avgRestSec = 120)
        val baseline = TrainingCalculator.DEFAULT_SET_BASELINE_KCAL
        assertEquals(
            (base - baseline) * TrainingCalculator.REST_ADJUST_FACTOR + baseline,
            adjusted,
            1e-9,
        )
    }

    @Test
    fun `set baseline counts completed sets at equal volume`() {
        // 同容量 640 kg·次：1 组 80×8 vs 2 组 40×8，做功项相同，只差一组基线。
        val one = listOf(log(80.0, 8))
        val two = listOf(log(40.0, 8), log(40.0, 8))
        assertEquals(TrainingCalculator.exerciseVolume(one), TrainingCalculator.exerciseVolume(two), 1e-9)
        assertEquals(
            TrainingCalculator.sessionKcal(one, TrainingCalculator.CATEGORY_COMPOUND) +
                TrainingCalculator.DEFAULT_SET_BASELINE_KCAL,
            TrainingCalculator.sessionKcal(two, TrainingCalculator.CATEGORY_COMPOUND),
            1e-9,
        )
    }

    /** 回归：v1 系数把 3200 kg 容量算成 1.4 kcal，量级错误，必须保持在生理合理区间。 */
    @Test
    fun `real bench session lands in physiological range`() {
        val logs = List(5) { log(80.0, 8) }
        val kcal = TrainingCalculator.sessionKcal(logs, TrainingCalculator.CATEGORY_COMPOUND)
        assertEquals(3200.0, TrainingCalculator.exerciseVolume(logs), 1e-9)
        assertTrue("3200 kg / 5 组应落在 30–120 kcal，实际 $kcal", kcal in 30.0..120.0)
        assertTrue("不应再出现 v1 的 1.4 kcal 量级", kcal > 20.0)
    }

    @Test
    fun `empty session burns nothing`() {
        assertEquals(0.0, TrainingCalculator.sessionKcal(emptyList(), TrainingCalculator.CATEGORY_COMPOUND), 1e-9)
    }
}
