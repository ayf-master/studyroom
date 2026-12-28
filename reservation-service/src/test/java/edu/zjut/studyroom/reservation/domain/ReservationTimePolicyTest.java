package edu.zjut.studyroom.reservation.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ReservationTimePolicyTest {
    private static final LocalDateTime START = LocalDateTime.of(2026, 12, 22, 10, 0);

    @Test
    void normalCheckInWindowIsInclusiveAtBothEnds() {
        assertThat(availabilityAt(START.minusMinutes(5)))
                .isEqualTo(ReservationTimePolicy.CheckInAvailability.NORMAL);
        assertThat(availabilityAt(START.plusMinutes(15)))
                .isEqualTo(ReservationTimePolicy.CheckInAvailability.NORMAL);
    }

    @Test
    void checkInMovesFromNotOpenToMakeupThenExpired() {
        assertThat(availabilityAt(START.minusMinutes(5).minusSeconds(1)))
                .isEqualTo(ReservationTimePolicy.CheckInAvailability.NOT_OPEN);
        assertThat(availabilityAt(START.plusMinutes(15).plusSeconds(1)))
                .isEqualTo(ReservationTimePolicy.CheckInAvailability.MAKEUP);
        assertThat(availabilityAt(START.plusMinutes(30)))
                .isEqualTo(ReservationTimePolicy.CheckInAvailability.MAKEUP);
        assertThat(availabilityAt(START.plusMinutes(30).plusSeconds(1)))
                .isEqualTo(ReservationTimePolicy.CheckInAvailability.EXPIRED);
    }

    @Test
    void cancelExactlyThirtyMinutesBeforeIsLate() {
        assertThat(ReservationTimePolicy.isLateCancel(START, START.minusMinutes(31), 30)).isFalse();
        assertThat(ReservationTimePolicy.isLateCancel(START, START.minusMinutes(30), 30)).isTrue();
        assertThat(ReservationTimePolicy.isLateCancel(START, START.minusMinutes(10), 30)).isTrue();
    }

    private ReservationTimePolicy.CheckInAvailability availabilityAt(LocalDateTime now) {
        return ReservationTimePolicy.checkInAvailability(START, now, 5, 15, 30);
    }
}
