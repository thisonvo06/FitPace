package com.fitness.agent.domain

/**
 * 当前生效的消耗系数。进程启动默认为编译期常量；
 * RemoteConfig 拉取或恢复缓存成功后覆盖这里。
 *
 * 计算链路仍走 TrainingCalculator 的纯函数，调用点无需改动；
 * 远程只改参数，不改算法。
 */
object ActiveCoefficients {
    @Volatile
    var compound: Double = TrainingCalculator.DEFAULT_COMPOUND_COEFFICIENT
        private set

    @Volatile
    var isolation: Double = TrainingCalculator.DEFAULT_ISOLATION_COEFFICIENT
        private set

    @Volatile
    var setBaseline: Double = TrainingCalculator.DEFAULT_SET_BASELINE_KCAL
        private set

    fun update(compound: Double, isolation: Double, setBaseline: Double) {
        if (compound <= 0.0 || isolation <= 0.0 || setBaseline < 0.0) return
        this.compound = compound
        this.isolation = isolation
        this.setBaseline = setBaseline
    }

    /** 仅供测试复位到内置值。 */
    fun reset() {
        compound = TrainingCalculator.DEFAULT_COMPOUND_COEFFICIENT
        isolation = TrainingCalculator.DEFAULT_ISOLATION_COEFFICIENT
        setBaseline = TrainingCalculator.DEFAULT_SET_BASELINE_KCAL
    }
}
