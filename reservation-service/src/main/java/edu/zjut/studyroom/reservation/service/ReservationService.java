package edu.zjut.studyroom.reservation.service;

import edu.zjut.studyroom.reservation.dto.CancelReservationReq;
import edu.zjut.studyroom.reservation.dto.CheckInReq;
import edu.zjut.studyroom.reservation.dto.CreateSeatReservationReq;
import edu.zjut.studyroom.reservation.dto.ReservationResp;

public interface ReservationService {
    ReservationResp createSeatReservation(Long userId, String role, CreateSeatReservationReq req);

    ReservationResp getReservation(Long reservationId, Long actorId, String actorRole);

    ReservationResp cancelReservation(Long reservationId,
                                      Long actorId,
                                      String actorRole,
                                      CancelReservationReq req);

    ReservationResp checkIn(Long reservationId,
                            Long studentId,
                            String role,
                            CheckInReq req);

    ReservationResp endReservation(Long reservationId,
                                   Long actorId,
                                   String actorRole,
                                   boolean early);
}
