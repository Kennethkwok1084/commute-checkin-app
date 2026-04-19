package com.guajunyanm.commutecheckin.domain.model

object CommuteStateMachine {
    fun nextForNodeProgress(current: CommuteState): CommuteState {
        return when (current) {
            CommuteState.PENDING -> CommuteState.REMINDING
            CommuteState.REMINDING -> CommuteState.COMMUTING
            CommuteState.COMMUTING -> CommuteState.ARRIVING
            CommuteState.ARRIVING -> CommuteState.CHECKIN_READY
            CommuteState.CHECKIN_READY -> CommuteState.DONE
            CommuteState.DONE -> CommuteState.DONE
            CommuteState.EXCEPTION -> CommuteState.EXCEPTION
        }
    }

    fun resolveException(lastNormalState: CommuteState): CommuteState {
        require(lastNormalState != CommuteState.EXCEPTION) {
            "lastNormalState must not be EXCEPTION"
        }
        return lastNormalState
    }
}
