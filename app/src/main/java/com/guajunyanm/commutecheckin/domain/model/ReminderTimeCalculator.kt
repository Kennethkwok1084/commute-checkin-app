package com.guajunyanm.commutecheckin.domain.model

object ReminderTimeCalculator {
    fun triggerAtMillis(nowMillis: Long, offsetMinutes: Int): Long {
        require(offsetMinutes > 0) { "offsetMinutes must be greater than 0" }
        return nowMillis + offsetMinutes * 60_000L
    }
}
