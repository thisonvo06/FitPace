package com.fitness.agent.domain

import com.fitness.agent.data.entity.ExerciseLog

data class TrainingTotals(
    val totalVolume: Double,
    val totalKcal: Double,
)

/**
 * 训练容量与消耗估算引擎（纯函数、本地计算）。
 *
 * 系数版本 v2：修正 v1 的量级错误（v1 用 0.00045 kcal/(kg·次)，
 * 3200 kg 容量只算出 1.4 kcal，与饮食 kcal 做净平衡时指标失效）。
 *
 * v2 推导（唯一数据源：scripts/catalog_data.py）：
 *  - 1 kg·次 外部机械功 ≈ 9.8 N × 0.45 m = 4.41 J = 0.001054 kcal；
 *  - 人体肌肉净效率按 22% 计 → 0.00479 kcal/(kg·次) 代谢能（仅向心阶段）；
 *  - 计入离心控制、稳定肌群、协同肌与躯干维持，放大约 1.9 倍 → 复合 0.009；
 *  - 孤立动作位移短、参与肌群少 → 0.006；
 *  - 每组另加 5 kcal 基线，覆盖 TV 无法表达的时间成本（组间休息、上下器械、
 *    心率维持、动作准备），对应 PRD 允许的恢复/EPOC 附加项的保守近似。
 *
 * 自检：卧推 80kg×8×5 组 = 3200 kg·次 → 28.8 + 25 ≈ 54 kcal；
 *       典型 16 组 / 8000 kg·次 → 72 + 80 ≈ 152 kcal。
 * 定位：可解释的保守下限，用于自身前后一致对比，不是运动处方或医学数据。
 * 不含基础代谢，首页「净平衡」仅扣运动消耗。
 */
object TrainingCalculator {
    const val COEFFICIENT_VERSION = "v2"

    const val CATEGORY_COMPOUND = "compound"
    const val CATEGORY_ISOLATION = "isolation"

    const val DEFAULT_COMPOUND_COEFFICIENT = 0.009
    const val DEFAULT_ISOLATION_COEFFICIENT = 0.006

    /** 每组的固定代谢基线（kcal/组）。 */
    const val DEFAULT_SET_BASELINE_KCAL = 5.0

    /** 组间休息修正：平均休息 >= 90s 视为充分恢复，做功项下调 5%（基线不受影响）。 */
    const val REST_ADJUST_ABOVE_SEC = 90
    const val REST_ADJUST_FACTOR = 0.95

    /** 自重动作未提供体重时的默认负荷（kg）。 */
    const val FALLBACK_BODYWEIGHT_KG = 60.0

    fun setVolume(weightKg: Double, reps: Int): Double = weightKg * reps

    fun exerciseVolume(logs: List<ExerciseLog>): Double =
        logs.sumOf { setVolume(it.weightKg, it.reps) }

    fun sessionKcal(
        logs: List<ExerciseLog>,
        category: String,
        avgRestSec: Int? = null,
        compoundCoefficient: Double = ActiveCoefficients.compound,
        isolationCoefficient: Double = ActiveCoefficients.isolation,
        setBaselineKcal: Double = ActiveCoefficients.setBaseline,
    ): Double {
        if (logs.isEmpty()) return 0.0
        val volume = exerciseVolume(logs)
        val coefficient =
            if (category == CATEGORY_ISOLATION) isolationCoefficient else compoundCoefficient
        val work = volume * coefficient *
            (if (avgRestSec != null && avgRestSec >= REST_ADJUST_ABOVE_SEC) REST_ADJUST_FACTOR else 1.0)
        return work + logs.size * setBaselineKcal
    }
}
