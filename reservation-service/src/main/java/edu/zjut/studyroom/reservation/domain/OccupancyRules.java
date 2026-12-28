package edu.zjut.studyroom.reservation.domain;

public final class OccupancyRules {
    public static final String OPEN = "OPEN";
    public static final String SEAT = "SEAT";
    public static final String QA = "QA";
    public static final String ACTIVITY = "ACTIVITY";

    private OccupancyRules() {
    }

    public static boolean canReserveSeat(String mode, int bookedCount, int capacity) {
        if (capacity <= 0 || bookedCount < 0 || bookedCount >= capacity) {
            return false;
        }
        return mode == null || OPEN.equals(mode) || SEAT.equals(mode);
    }

    public static boolean canReserveWholeRoom(String mode) {
        return mode == null || OPEN.equals(mode);
    }
}
