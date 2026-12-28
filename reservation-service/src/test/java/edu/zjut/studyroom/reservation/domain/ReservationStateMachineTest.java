package edu.zjut.studyroom.reservation.domain;

import edu.zjut.studyroom.common.exception.BusinessException;
import edu.zjut.studyroom.common.result.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReservationStateMachineTest {

    @Test
    void pendingCanCheckIn() {
        ReservationStatus next = ReservationStateMachine.transit(
                ReservationStatus.PENDING_CHECKIN,
                ReservationAction.CHECK_IN
        );
        assertThat(next).isEqualTo(ReservationStatus.IN_USE);
    }

    @Test
    void inUseCanFinishOrEndEarly() {
        assertThat(ReservationStateMachine.transit(ReservationStatus.IN_USE, ReservationAction.FINISH))
                .isEqualTo(ReservationStatus.COMPLETED);
        assertThat(ReservationStateMachine.transit(ReservationStatus.IN_USE, ReservationAction.END_EARLY))
                .isEqualTo(ReservationStatus.ENDED_EARLY);
    }

    @Test
    void pendingCannotJumpDirectlyToCompleted() {
        assertThatThrownBy(() -> ReservationStateMachine.transit(
                ReservationStatus.PENDING_CHECKIN,
                ReservationAction.FINISH
        ))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.RESERVATION_STATE_ERROR.getCode());
    }

    @Test
    void terminalStatusRejectsEveryAction() {
        assertThatThrownBy(() -> ReservationStateMachine.transit(
                ReservationStatus.CANCELLED,
                ReservationAction.CHECK_IN
        )).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> ReservationStateMachine.transit(
                ReservationStatus.COMPLETED,
                ReservationAction.END_EARLY
        )).isInstanceOf(BusinessException.class);
    }
}
