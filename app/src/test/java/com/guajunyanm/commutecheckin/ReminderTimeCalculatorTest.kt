package com.guajunyanm.commutecheckin

import com.guajunyanm.commutecheckin.domain.model.ReminderTimeCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderTimeCalculatorTest {
    @Test
    fun triggerAtMillis_returnsExpectedTimestamp() {
        val now = 1_710_000_000_000L
        val triggerAt = ReminderTimeCalculator.triggerAtMillis(now, 25)
        assertEquals(now + 25 * 60_000L, triggerAt)
    }

    @Test(expected = IllegalArgumentException::class)
    fun triggerAtMillis_rejectsNonPositiveOffset() {
        ReminderTimeCalculator.triggerAtMillis(1_710_000_000_000L, 0)
    }
}
