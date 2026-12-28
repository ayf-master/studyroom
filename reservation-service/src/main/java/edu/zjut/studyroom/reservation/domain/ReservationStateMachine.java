package edu.zjut.studyroom.reservation.domain;

import edu.zjut.studyroom.common.exception.BusinessException;
import edu.zjut.studyroom.common.result.ErrorCode;

public final class ReservationStateMachine {
    private ReservationStateMachine() {
    }

    public static ReservationStatus transit(ReservationStatus current, ReservationAction action) {
        if (current == null || action == null) {
            throw stateError(current, action);
        }

        return switch (action) {
            case CHECK_IN -> require(current, ReservationStatus.PENDING_CHECKIN,
                    ReservationStatus.IN_USE, action);
            case FINISH -> require(current, ReservationStatus.IN_USE,
                    ReservationStatus.COMPLETED, action);
            case END_EARLY -> require(current, ReservationStatus.IN_USE,
                    ReservationStatus.ENDED_EARLY, action);
            case MARK_NO_SHOW -> require(current, ReservationStatus.PENDING_CHECKIN,
                    ReservationStatus.NO_SHOW, action);
            case CANCEL_STUDENT, CANCEL_STAFF -> require(current, ReservationStatus.PENDING_CHECKIN,
                    ReservationStatus.CANCELLED, action);
        };
    }

    private static ReservationStatus require(ReservationStatus current,
                                             ReservationStatus expected,
                                             ReservationStatus target,
                                             ReservationAction action) {
        if (current != expected) {
            throw stateError(current, action);
        }
        return target;
    }

    private static BusinessException stateError(ReservationStatus current, ReservationAction action) {
        return new BusinessException(
                ErrorCode.RESERVATION_STATE_ERROR.getCode(),
                "预约状态 " + current + " 不允许执行 " + action
        );
    }
}
