package edu.zjut.studyroom.reservation.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OccupancyRulesTest {

    @Test
    void seatReservationsShareAClassroomUpToCapacity() {
        assertThat(OccupancyRules.canReserveSeat(OccupancyRules.OPEN, 0, 2)).isTrue();
        assertThat(OccupancyRules.canReserveSeat(OccupancyRules.SEAT, 1, 2)).isTrue();
        assertThat(OccupancyRules.canReserveSeat(OccupancyRules.SEAT, 2, 2)).isFalse();
    }

    @Test
    void exclusiveReservationBlocksSeatsAndOtherExclusiveUse() {
        assertThat(OccupancyRules.canReserveSeat(OccupancyRules.QA, 0, 50)).isFalse();
        assertThat(OccupancyRules.canReserveSeat(OccupancyRules.ACTIVITY, 0, 50)).isFalse();
        assertThat(OccupancyRules.canReserveWholeRoom(OccupancyRules.SEAT)).isFalse();
        assertThat(OccupancyRules.canReserveWholeRoom(OccupancyRules.OPEN)).isTrue();
    }
}
