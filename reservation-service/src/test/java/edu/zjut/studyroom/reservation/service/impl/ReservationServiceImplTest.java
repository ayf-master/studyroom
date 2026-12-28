package edu.zjut.studyroom.reservation.service.impl;

import edu.zjut.studyroom.common.api.CreditClient;
import edu.zjut.studyroom.common.exception.BusinessException;
import edu.zjut.studyroom.common.result.ErrorCode;
import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.reservation.config.ReservationProperties;
import edu.zjut.studyroom.reservation.domain.OccupancyRules;
import edu.zjut.studyroom.reservation.dto.CancelReservationReq;
import edu.zjut.studyroom.reservation.dto.CheckInReq;
import edu.zjut.studyroom.reservation.dto.CreateSeatReservationReq;
import edu.zjut.studyroom.reservation.dto.ReservationResp;
import edu.zjut.studyroom.reservation.entity.Classroom;
import edu.zjut.studyroom.reservation.entity.ClassroomSlotOccupancy;
import edu.zjut.studyroom.reservation.entity.Reservation;
import edu.zjut.studyroom.reservation.entity.Seat;
import edu.zjut.studyroom.reservation.mapper.ClassroomMapper;
import edu.zjut.studyroom.reservation.mapper.ClassroomSlotOccupancyMapper;
import edu.zjut.studyroom.reservation.mapper.ReservationMapper;
import edu.zjut.studyroom.reservation.mapper.SeatMapper;
import edu.zjut.studyroom.reservation.mapper.SeatSlotOccupancyMapper;
import edu.zjut.studyroom.reservation.mapper.StudentSlotOccupancyMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceImplTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final LocalDate DATE = LocalDate.of(2026, 12, 22);

    @Mock private ReservationMapper reservationMapper;
    @Mock private ClassroomMapper classroomMapper;
    @Mock private SeatMapper seatMapper;
    @Mock private ClassroomSlotOccupancyMapper classroomSlotMapper;
    @Mock private SeatSlotOccupancyMapper seatSlotMapper;
    @Mock private StudentSlotOccupancyMapper studentSlotMapper;
    @Mock private CreditClient creditClient;

    private ReservationProperties properties;
    private ReservationServiceImpl service;

    @BeforeEach
    void setUp() {
        properties = new ReservationProperties();
        service = serviceAt("2026-12-22T09:00:00");
    }

    @Test
    void createSeatReservationAllocatesEverySlotAndReturnsPending() {
        Classroom classroom = classroom(10L, 50);
        Seat seat = seat(100L, 10L);
        when(classroomMapper.selectById(10L)).thenReturn(classroom);
        when(seatMapper.selectById(100L)).thenReturn(seat);
        when(creditClient.checkBan(1L)).thenReturn(Result.ok(false));
        when(reservationMapper.insert(any(Reservation.class))).thenAnswer(invocation -> {
            Reservation reservation = invocation.getArgument(0);
            reservation.setId(99L);
            return 1;
        });
        when(studentSlotMapper.insert(eq(1L), eq(DATE), any(LocalTime.class), eq(99L))).thenReturn(1);
        when(seatSlotMapper.insert(eq(100L), eq(DATE), any(LocalTime.class), eq(99L))).thenReturn(1);
        stubOpenClassroomSlots(50);

        CreateSeatReservationReq req = createSeatReq("10:00", "11:00");
        ReservationResp resp = service.createSeatReservation(1L, "STUDENT", req);

        assertThat(resp.getId()).isEqualTo(99L);
        assertThat(resp.getStatus()).isEqualTo("PENDING_CHECKIN");
        assertThat(resp.getSeatId()).isEqualTo(100L);
        verify(studentSlotMapper, times(2)).insert(eq(1L), eq(DATE), any(LocalTime.class), eq(99L));
        verify(seatSlotMapper, times(2)).insert(eq(100L), eq(DATE), any(LocalTime.class), eq(99L));
        verify(classroomSlotMapper, times(2))
                .updateAllocation(anyLong(), eq(OccupancyRules.SEAT), eq(1));
    }

    @Test
    void createSeatReservationRejectsRoomAlreadyUsedExclusively() {
        when(classroomMapper.selectById(10L)).thenReturn(classroom(10L, 50));
        when(seatMapper.selectById(100L)).thenReturn(seat(100L, 10L));
        when(creditClient.checkBan(1L)).thenReturn(Result.ok(false));
        when(reservationMapper.insert(any(Reservation.class))).thenAnswer(invocation -> {
            ((Reservation) invocation.getArgument(0)).setId(99L);
            return 1;
        });
        when(studentSlotMapper.insert(eq(1L), eq(DATE), any(LocalTime.class), eq(99L))).thenReturn(1);
        when(seatSlotMapper.insert(eq(100L), eq(DATE), any(LocalTime.class), eq(99L))).thenReturn(1);
        when(classroomSlotMapper.insertOpenSlotIfAbsent(10L, DATE, LocalTime.of(10, 0), LocalTime.of(10, 30), 50))
                .thenReturn(0);
        ClassroomSlotOccupancy occupied = occupancy(1L, 10L, LocalTime.of(10, 0), OccupancyRules.ACTIVITY, 0, 50);
        when(classroomSlotMapper.lockSlot(10L, DATE, LocalTime.of(10, 0))).thenReturn(occupied);

        assertThatThrownBy(() -> service.createSeatReservation(1L, "STUDENT", createSeatReq("10:00", "11:00")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.CONFLICT.getCode());
        verify(classroomSlotMapper, never()).updateAllocation(anyLong(), anyString(), anyInt());
    }

    @Test
    void createSeatReservationRejectsBannedStudentBeforeWritingReservation() {
        when(classroomMapper.selectById(10L)).thenReturn(classroom(10L, 50));
        when(seatMapper.selectById(100L)).thenReturn(seat(100L, 10L));
        when(creditClient.checkBan(1L)).thenReturn(Result.ok(true));

        assertThatThrownBy(() -> service.createSeatReservation(1L, "STUDENT", createSeatReq("10:00", "11:00")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.CREDIT_BANNED.getCode());
        verify(reservationMapper, never()).insert(any(Reservation.class));
    }

    @Test
    void duplicateSeatSlotFailsWithConflict() {
        when(classroomMapper.selectById(10L)).thenReturn(classroom(10L, 50));
        when(seatMapper.selectById(100L)).thenReturn(seat(100L, 10L));
        when(creditClient.checkBan(1L)).thenReturn(Result.ok(false));
        when(reservationMapper.insert(any(Reservation.class))).thenAnswer(invocation -> {
            ((Reservation) invocation.getArgument(0)).setId(99L);
            return 1;
        });
        when(studentSlotMapper.insert(eq(1L), eq(DATE), any(LocalTime.class), eq(99L))).thenReturn(1);
        when(seatSlotMapper.insert(eq(100L), eq(DATE), any(LocalTime.class), eq(99L)))
                .thenThrow(new DuplicateKeyException("duplicate seat slot"));

        assertThatThrownBy(() -> service.createSeatReservation(1L, "STUDENT", createSeatReq("10:00", "11:00")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.CONFLICT.getCode());
    }

    @Test
    void checkInWithinWindowAndRadiusMovesReservationToInUse() {
        service = serviceAt("2026-12-22T10:02:00");
        Reservation reservation = seatReservation(99L, 1L, "PENDING_CHECKIN");
        when(reservationMapper.selectByIdForUpdate(99L)).thenReturn(reservation);
        when(classroomMapper.selectById(10L)).thenReturn(classroom(10L, 50));

        CheckInReq req = checkInReq(30.2300000, 120.1400000, 20.0);
        ReservationResp resp = service.checkIn(99L, 1L, "STUDENT", req);

        assertThat(resp.getStatus()).isEqualTo("IN_USE");
        assertThat(resp.getCheckInAt()).isEqualTo(LocalDateTime.of(2026, 12, 22, 10, 2));
        verify(reservationMapper).updateById(reservation);
    }

    @Test
    void checkInRejectsLowAccuracy() {
        service = serviceAt("2026-12-22T10:02:00");
        when(reservationMapper.selectByIdForUpdate(99L))
                .thenReturn(seatReservation(99L, 1L, "PENDING_CHECKIN"));
        when(classroomMapper.selectById(10L)).thenReturn(classroom(10L, 50));

        assertThatThrownBy(() -> service.checkIn(
                99L, 1L, "STUDENT", checkInReq(30.2300000, 120.1400000, 120.0)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.LOCATION_INVALID.getCode());
        verify(reservationMapper, never()).updateById(any(Reservation.class));
    }

    @Test
    void lateCancelMarksThreePointsAndReleasesSeatAndStudentSlots() {
        service = serviceAt("2026-12-22T09:45:00");
        Reservation reservation = seatReservation(99L, 1L, "PENDING_CHECKIN");
        when(reservationMapper.selectByIdForUpdate(99L)).thenReturn(reservation);
        stubOccupiedClassroomSlotsForRelease(1);

        ReservationResp resp = service.cancelReservation(99L, 1L, "STUDENT", new CancelReservationReq());

        assertThat(resp.getStatus()).isEqualTo("CANCELLED");
        assertThat(resp.getCancelPenaltyPoints()).isEqualTo(3);
        verify(classroomSlotMapper, times(2))
                .updateAllocation(anyLong(), eq(OccupancyRules.OPEN), eq(0));
        verify(studentSlotMapper).deleteByReservationId(99L);
        verify(seatSlotMapper).deleteByReservationId(99L);
    }

    @Test
    void cancelMoreThanThirtyMinutesBeforeHasNoPenalty() {
        Reservation reservation = seatReservation(99L, 1L, "PENDING_CHECKIN");
        when(reservationMapper.selectByIdForUpdate(99L)).thenReturn(reservation);
        stubOccupiedClassroomSlotsForRelease(1);

        ReservationResp resp = service.cancelReservation(99L, 1L, "STUDENT", new CancelReservationReq());

        assertThat(resp.getStatus()).isEqualTo("CANCELLED");
        assertThat(resp.getCancelPenaltyPoints()).isZero();
    }

    @Test
    void cancelAfterStartIsRejected() {
        service = serviceAt("2026-12-22T10:00:00");
        when(reservationMapper.selectByIdForUpdate(99L))
                .thenReturn(seatReservation(99L, 1L, "PENDING_CHECKIN"));

        assertThatThrownBy(() -> service.cancelReservation(
                99L, 1L, "STUDENT", new CancelReservationReq()))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getCode())
                .isEqualTo(ErrorCode.RESERVATION_STATE_ERROR.getCode());
        verify(classroomSlotMapper, never()).lockSlot(anyLong(), any(), any());
    }

    @Test
    void earlyEndReleasesResourcesAndUsesEndedEarlyStatus() {
        service = serviceAt("2026-12-22T10:30:00");
        when(reservationMapper.selectByIdForUpdate(99L))
                .thenReturn(seatReservation(99L, 1L, "IN_USE"));
        stubOccupiedClassroomSlotsForRelease(1);

        ReservationResp resp = service.endReservation(99L, 1L, "STUDENT", true);

        assertThat(resp.getStatus()).isEqualTo("ENDED_EARLY");
        verify(studentSlotMapper).deleteByReservationId(99L);
        verify(seatSlotMapper).deleteByReservationId(99L);
    }

    private ReservationServiceImpl serviceAt(String localDateTime) {
        ZoneId zone = ZONE;
        Instant instant = LocalDateTime.parse(localDateTime).atZone(zone).toInstant();
        Clock clock = Clock.fixed(instant, zone);
        return new ReservationServiceImpl(
                reservationMapper,
                classroomMapper,
                seatMapper,
                classroomSlotMapper,
                seatSlotMapper,
                studentSlotMapper,
                creditClient,
                properties,
                clock
        );
    }

    private void stubOpenClassroomSlots(int capacity) {
        AtomicLong id = new AtomicLong(1);
        when(classroomSlotMapper.insertOpenSlotIfAbsent(
                eq(10L), eq(DATE), any(LocalTime.class), any(LocalTime.class), eq(capacity)))
                .thenReturn(0);
        when(classroomSlotMapper.lockSlot(eq(10L), eq(DATE), any(LocalTime.class)))
                .thenAnswer(invocation -> {
                    LocalTime start = invocation.getArgument(2);
                    return occupancy(
                            id.getAndIncrement(),
                            10L,
                            start,
                            OccupancyRules.OPEN,
                            0,
                            capacity
                    );
                });
        when(classroomSlotMapper.updateAllocation(anyLong(), anyString(), anyInt())).thenReturn(1);
    }

    private void stubOccupiedClassroomSlotsForRelease(int bookedCount) {
        AtomicLong id = new AtomicLong(1);
        when(classroomSlotMapper.lockSlot(eq(10L), eq(DATE), any(LocalTime.class)))
                .thenAnswer(invocation -> {
                    LocalTime start = invocation.getArgument(2);
                    return occupancy(
                            id.getAndIncrement(),
                            10L,
                            start,
                            OccupancyRules.SEAT,
                            bookedCount,
                            50
                    );
                });
        when(classroomSlotMapper.updateAllocation(anyLong(), anyString(), anyInt())).thenReturn(1);
    }

    private Classroom classroom(Long id, int capacity) {
        Classroom classroom = new Classroom();
        classroom.setId(id);
        classroom.setName("A101");
        classroom.setCapacity(capacity);
        classroom.setLatitude(30.2300000);
        classroom.setLongitude(120.1400000);
        classroom.setRadiusMeters(120);
        classroom.setStatus(1);
        return classroom;
    }

    private Seat seat(Long id, Long classroomId) {
        Seat seat = new Seat();
        seat.setId(id);
        seat.setClassroomId(classroomId);
        seat.setSeatNo("A-01");
        seat.setStatus(1);
        return seat;
    }

    private Reservation seatReservation(Long id, Long userId, String status) {
        Reservation reservation = new Reservation();
        reservation.setId(id);
        reservation.setType("SEAT");
        reservation.setUserId(userId);
        reservation.setClassroomId(10L);
        reservation.setSeatId(100L);
        reservation.setReservationDate(DATE);
        reservation.setStartTime(LocalTime.of(10, 0));
        reservation.setEndTime(LocalTime.of(11, 0));
        reservation.setStatus(status);
        return reservation;
    }

    private ClassroomSlotOccupancy occupancy(Long id,
                                              Long classroomId,
                                              LocalTime start,
                                              String mode,
                                              int bookedCount,
                                              int capacity) {
        ClassroomSlotOccupancy slot = new ClassroomSlotOccupancy();
        slot.setId(id);
        slot.setClassroomId(classroomId);
        slot.setSlotDate(DATE);
        slot.setSlotStart(start);
        slot.setSlotEnd(start.plusMinutes(30));
        slot.setMode(mode);
        slot.setBookedCount(bookedCount);
        slot.setCapacity(capacity);
        return slot;
    }

    private CreateSeatReservationReq createSeatReq(String start, String end) {
        CreateSeatReservationReq req = new CreateSeatReservationReq();
        req.setClassroomId(10L);
        req.setSeatId(100L);
        req.setDate(DATE);
        req.setStartTime(LocalTime.parse(start));
        req.setEndTime(LocalTime.parse(end));
        return req;
    }

    private CheckInReq checkInReq(double lat, double lng, double accuracy) {
        CheckInReq req = new CheckInReq();
        req.setLatitude(lat);
        req.setLongitude(lng);
        req.setAccuracy(accuracy);
        return req;
    }
}
