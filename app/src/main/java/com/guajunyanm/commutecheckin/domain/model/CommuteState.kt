package com.guajunyanm.commutecheckin.domain.model

enum class CommuteState {
    PENDING,
    REMINDING,
    COMMUTING,
    ARRIVING,
    CHECKIN_READY,
    DONE,
    EXCEPTION,
}
