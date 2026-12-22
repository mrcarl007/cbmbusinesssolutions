package com.localtouch.eventdnd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlannerTest {
    private val now = 1_000_000L
    private fun event(from: Long, to: Long) = Event("e", now + from, now + to)

    @Test fun `active from the start instant until just before the end`() {
        val e = event(0, 100)
        assertEquals(e, Planner.plan(listOf(e), now).current)
        assertEquals(e, Planner.plan(listOf(e), now + 99).current)
        assertNull(Planner.plan(listOf(e), now + 100).current)
    }

    @Test fun `checks again when the next event starts`() {
        val e = event(50, 100)
        val plan = Planner.plan(listOf(e), now)
        assertNull(plan.current)
        assertEquals(now + 50, plan.nextCheck)
    }

    @Test fun `back to back events stay active at the boundary`() {
        val second = event(100, 200)
        assertEquals(second, Planner.plan(listOf(event(0, 100), second), now + 100).current)
    }

    @Test fun `overlapping events stay active until the last one ends`() {
        val long = event(-10, 300)
        assertEquals(long, Planner.plan(listOf(event(-20, 100), long), now).current)
        assertEquals(long, Planner.plan(listOf(event(-20, 100), long), now + 100).current)
    }

    @Test fun `ignores all-day, free, declined, cancelled and zero-length events`() {
        val e = event(-10, 100)
        val ignored = listOf(
            e.copy(allDay = true), e.copy(free = true), e.copy(declined = true),
            e.copy(cancelled = true), event(0, 0),
        )
        assertNull(Planner.plan(ignored, now).current)
    }

    @Test fun `never waits longer than the maximum`() {
        assertEquals(now + Planner.MAX_WAIT_MS, Planner.plan(emptyList(), now).nextCheck)
    }
}
