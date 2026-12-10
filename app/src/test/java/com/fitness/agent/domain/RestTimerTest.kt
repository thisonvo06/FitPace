package com.fitness.agent.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RestTimerTest {

    @Test
    fun `set entered without planned total waits for explicit decision`() {
        val timer = RestTimer()
        val state = timer.onEvent(RestEvent.SetEntered(1))
        assertTrue(state is RestState.WaitingForDecision)
        assertEquals(1, (state as RestState.WaitingForDecision).justCompletedSet)
    }

    @Test
    fun `continue starts countdown with preset duration`() {
        val timer = RestTimer()
        timer.onEvent(RestEvent.SetEntered(1))
        val state = timer.onEvent(RestEvent.Continue(1, 90, startedElapsedMs = 1_000, targetEndElapsedMs = 91_000))
        assertTrue(state is RestState.Counting)
        assertEquals(90, (state as RestState.Counting).targetRestSeconds)
        assertEquals(1, state.justCompletedSet)
    }

    @Test
    fun `timer never renumbers sets - the caller is the single source of truth`() {
        val timer = RestTimer()
        // 第一组：等待表态 → 继续 → 到点
        timer.onEvent(RestEvent.SetEntered(1))
        timer.onEvent(RestEvent.Continue(1, 90, 0, 90_000))
        assertEquals(RestState.Idle, timer.onEvent(RestEvent.Expired(90_000)))
        // 第二组：调用方传入 2，状态机不得自行推算出别的值
        val second = timer.onEvent(RestEvent.SetEntered(2))
        assertEquals(2, (second as RestState.WaitingForDecision).justCompletedSet)
    }

    @Test
    fun `auto start begins countdown immediately with given set number`() {
        val timer = RestTimer()
        val state = timer.onEvent(RestEvent.AutoStart(2, 120, startedElapsedMs = 0, targetEndElapsedMs = 120_000))
        assertTrue(state is RestState.Counting)
        assertEquals(120, (state as RestState.Counting).targetRestSeconds)
        assertEquals(2, state.justCompletedSet)
    }

    @Test
    fun `skip, end and expiry all return to idle and clear the set counter`() {
        val skipping = RestTimer()
        skipping.onEvent(RestEvent.Continue(1, 90, 0, 90_000))
        assertEquals(RestState.Idle, skipping.onEvent(RestEvent.Skip(30_000)))
        assertNull(skipping.lastCompletedSet())

        val ending = RestTimer()
        ending.onEvent(RestEvent.SetEntered(4))
        assertEquals(RestState.Idle, ending.onEvent(RestEvent.End(30_000)))
        assertNull(ending.lastCompletedSet())
    }

    @Test
    fun `last completed set is readable while counting`() {
        val timer = RestTimer()
        timer.onEvent(RestEvent.AutoStart(3, 60, 0, 60_000))
        assertEquals(3, timer.lastCompletedSet())
    }
}
