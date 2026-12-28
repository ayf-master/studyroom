package edu.zjut.studyroom.reservation.controller;

import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.reservation.dto.CancelReservationReq;
import edu.zjut.studyroom.reservation.dto.CheckInReq;
import edu.zjut.studyroom.reservation.dto.CreateSeatReservationReq;
import edu.zjut.studyroom.reservation.dto.ReservationResp;
import edu.zjut.studyroom.reservation.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reservation")
public class ReservationController {
    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping("/seat")
    public Result<ReservationResp> createSeatReservation(
            @RequestHeader("X-User-Id") Long userId,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody CreateSeatReservationReq req) {
        return Result.ok(reservationService.createSeatReservation(userId, role, req));
    }

    @GetMapping("/{id}")
    public Result<ReservationResp> getReservation(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Id") Long actorId,
            @RequestHeader("X-User-Role") String actorRole) {
        return Result.ok(reservationService.getReservation(id, actorId, actorRole));
    }

    @PostMapping("/{id}/cancel")
    public Result<ReservationResp> cancelReservation(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Id") Long actorId,
            @RequestHeader("X-User-Role") String actorRole,
            @RequestBody(required = false) CancelReservationReq req) {
        return Result.ok(reservationService.cancelReservation(id, actorId, actorRole, req));
    }

    @PostMapping("/{id}/check-in")
    public Result<ReservationResp> checkIn(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Id") Long studentId,
            @RequestHeader("X-User-Role") String role,
            @Valid @RequestBody CheckInReq req) {
        return Result.ok(reservationService.checkIn(id, studentId, role, req));
    }

    @PostMapping("/{id}/end")
    public Result<ReservationResp> endReservation(
            @PathVariable("id") Long id,
            @RequestHeader("X-User-Id") Long actorId,
            @RequestHeader("X-User-Role") String actorRole,
            @RequestParam(name = "early", defaultValue = "false") boolean early) {
        return Result.ok(reservationService.endReservation(id, actorId, actorRole, early));
    }
}
