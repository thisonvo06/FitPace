package com.fitness.agent.domain

/**
 * 组间歇倒计时状态机（PRD F1.5 / TDD 4.1）。
 * 后续组判定双通道：预设总组数推断 + 用户"继续/结束"显式表态；显式表态优先。
 * 组序号由调用方传入（落库后唯一权威），状态机不自行推算，避免两处计数不一致。
 * 纯 JVM 逻辑，时间以 elapsedRealtime 毫秒计，锁屏/后台恢复后按目标时间戳重算，不累加 tick。
 */
sealed class RestEvent {
    /** 未预设总组数时一组录入完成，进入等待表态 */
    data class SetEntered(val setNumber: Int) : RestEvent()

    /** 预设了总组数且当前组 < 总组数：录入完成直接开始计时 */
    data class AutoStart(
        val setNumber: Int,
        val targetRestSeconds: Int,
        val startedElapsedMs: Long,
        val targetEndElapsedMs: Long,
    ) : RestEvent()

    /** 等待表态期间用户点"继续" */
    data class Continue(
        val setNumber: Int,
        val targetRestSeconds: Int,
        val startedElapsedMs: Long,
        val targetEndElapsedMs: Long,
    ) : RestEvent()

    /** 用户点"结束"（或到达总组数） */
    data class End(val nowElapsedMs: Long) : RestEvent()

    /** 倒计时中用户提前跳过 */
    data class Skip(val nowElapsedMs: Long) : RestEvent()

    /** 倒计时自然到点 */
    data class Expired(val targetEndElapsedMs: Long) : RestEvent()
}

sealed class RestState {
    data object Idle : RestState()

    /** 已录入一组，等待用户"继续/结束"表态 */
    data class WaitingForDecision(val justCompletedSet: Int) : RestState()

    data class Counting(
        val justCompletedSet: Int,
        val targetRestSeconds: Int,
        val startedElapsedMs: Long,
        val targetEndElapsedMs: Long,
    ) : RestState()
}

class RestTimer(private var state: RestState = RestState.Idle) {
    fun state(): RestState = state

    /** 当前刚完成的组序号；未在计时时为 null。 */
    fun lastCompletedSet(): Int? = when (val s = state) {
        is RestState.Counting -> s.justCompletedSet
        is RestState.WaitingForDecision -> s.justCompletedSet
        RestState.Idle -> null
    }

    fun onEvent(event: RestEvent): RestState {
        state = reduce(event)
        return state
    }

    private fun reduce(event: RestEvent): RestState = when (event) {
        is RestEvent.SetEntered -> RestState.WaitingForDecision(event.setNumber)

        is RestEvent.AutoStart -> RestState.Counting(
            justCompletedSet = event.setNumber,
            targetRestSeconds = event.targetRestSeconds,
            startedElapsedMs = event.startedElapsedMs,
            targetEndElapsedMs = event.targetEndElapsedMs,
        )

        is RestEvent.Continue -> RestState.Counting(
            justCompletedSet = event.setNumber,
            targetRestSeconds = event.targetRestSeconds,
            startedElapsedMs = event.startedElapsedMs,
            targetEndElapsedMs = event.targetEndElapsedMs,
        )

        is RestEvent.End, is RestEvent.Skip, is RestEvent.Expired -> RestState.Idle
    }
}
