package edu.zjut.studyroom.reservation.domain;

import java.time.LocalDateTime;

public final class ReservationTimePolicy {
    private ReservationTimePolicy() {
    }

    public enum CheckInAvailability {
        NORMAL,
        MAKEUP,
        NOT_OPEN,
        EXPIRED
    }
    public static CheckInAvailability checkInAvailability(LocalDateTime startAt,
                                                           LocalDateTime now,
                                                           int beforeMinutes,
                                                           int afterMinutes,
                                                           int makeupAfterMinutes) {
        LocalDateTime opensAt = startAt.minusMinutes(beforeMinutes);
        LocalDateTime normalDeadline = startAt.plusMinutes(afterMinutes);
        LocalDateTime makeupDeadline = startAt.plusMinutes(makeupAfterMinutes);

        if (now.isBefore(opensAt)) {
            return CheckInAvailability.NOT_OPEN;
        }
        if (!now.isAfter(normalDeadline)) {
            return CheckInAvailability.NORMAL;
        }
        if (!now.isAfter(makeupDeadline)) {
            return CheckInAvailability.MAKEUP;
        }
        return CheckInAvailability.EXPIRED;
    }

    public static boolean isLateCancel(LocalDateTime startAt,
                                       LocalDateTime now,
                                       int freeCancelBeforeMinutes) {
        return !now.isBefore(startAt.minusMinutes(freeCancelBeforeMinutes));
    }
}
