package edu.zjut.studyroom.reservation.domain;

public enum ReservationStatus {
    PENDING_CHECKIN,
    IN_USE,
    COMPLETED,
    ENDED_EARLY,
    NO_SHOW,
    CANCELLED;

    public boolean isTerminal() {
        return this == COMPLETED || this == ENDED_EARLY || this == NO_SHOW || this == CANCELLED;
    }
}
