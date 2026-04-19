package com.guajunyanm.commutecheckin

import com.guajunyanm.commutecheckin.domain.model.CommuteState
import com.guajunyanm.commutecheckin.domain.model.CommuteStateMachine
import org.junit.Assert.assertEquals
import org.junit.Test

class CommuteStateMachineTest {
    @Test
    fun nodeProgress_movesThroughExpectedStates() {
        assertEquals(CommuteState.REMINDING, CommuteStateMachine.nextForNodeProgress(CommuteState.PENDING))
        assertEquals(CommuteState.COMMUTING, CommuteStateMachine.nextForNodeProgress(CommuteState.REMINDING))
        assertEquals(CommuteState.ARRIVING, CommuteStateMachine.nextForNodeProgress(CommuteState.COMMUTING))
        assertEquals(CommuteState.CHECKIN_READY, CommuteStateMachine.nextForNodeProgress(CommuteState.ARRIVING))
        assertEquals(CommuteState.DONE, CommuteStateMachine.nextForNodeProgress(CommuteState.CHECKIN_READY))
        assertEquals(CommuteState.DONE, CommuteStateMachine.nextForNodeProgress(CommuteState.DONE))
    }

    @Test
    fun nodeProgress_keepsExceptionUntilManualResolve() {
        assertEquals(CommuteState.EXCEPTION, CommuteStateMachine.nextForNodeProgress(CommuteState.EXCEPTION))
    }

    @Test
    fun resolveException_returnsLastNormalState() {
        assertEquals(CommuteState.COMMUTING, CommuteStateMachine.resolveException(CommuteState.COMMUTING))
        assertEquals(CommuteState.ARRIVING, CommuteStateMachine.resolveException(CommuteState.ARRIVING))
    }

    @Test(expected = IllegalArgumentException::class)
    fun resolveException_rejectsExceptionAsLastState() {
        CommuteStateMachine.resolveException(CommuteState.EXCEPTION)
    }
}
