package edu.zjut.studyroom.reservation.service.impl;

import edu.zjut.studyroom.common.api.CreditClient;
import edu.zjut.studyroom.common.exception.BusinessException;
import edu.zjut.studyroom.common.result.ErrorCode;
import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.reservation.config.ReservationProperties;
import edu.zjut.studyroom.reservation.domain.GeoUtils;
import edu.zjut.studyroom.reservation.domain.OccupancyRules;
import edu.zjut.studyroom.reservation.domain.ReservationAction;
import edu.zjut.studyroom.reservation.domain.ReservationStateMachine;
import edu.zjut.studyroom.reservation.domain.ReservationStatus;
import edu.zjut.studyroom.reservation.domain.ReservationTimePolicy;
import edu.zjut.studyroom.reservation.domain.ReservationType;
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
import edu.zjut.studyroom.reservation.service.ReservationService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
public class ReservationServiceImpl implements ReservationService {
    private static final String ROLE_STUDENT = "STUDENT";
    private static final String ROLE_ADMIN = "ADMIN";

    private final ReservationMapper reservationMapper;
    private final ClassroomMapper classroomMapper;
    private final SeatMapper seatMapper;
    private final ClassroomSlotOccupancyMapper classroomSlotMapper;
    private final SeatSlotOccupancyMapper seatSlotMapper;
    private final StudentSlotOccupancyMapper studentSlotMapper;
    private final CreditClient creditClient;
    private final ReservationProperties properties;
    private final Clock clock;

    public ReservationServiceImpl(ReservationMapper reservationMapper,
                                  ClassroomMapper classroomMapper,
                                  SeatMapper seatMapper,
                                  ClassroomSlotOccupancyMapper classroomSlotMapper,
                                  SeatSlotOccupancyMapper seatSlotMapper,
                                  StudentSlotOccupancyMapper studentSlotMapper,
                                  CreditClient creditClient,
                                  ReservationProperties properties,
                                  Clock clock) {
        this.reservationMapper = reservationMapper;
        this.classroomMapper = classroomMapper;
        this.seatMapper = seatMapper;
        this.classroomSlotMapper = classroomSlotMapper;
        this.seatSlotMapper = seatSlotMapper;
        this.studentSlotMapper = studentSlotMapper;
        this.creditClient = creditClient;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public ReservationResp createSeatReservation(Long userId,
                                                 String role,
                                                 CreateSeatReservationReq req) {
        requireRole(role, ROLE_STUDENT, "只有学生可以预约自习座位");
        LocalDateTime now = now();
        List<Slot> slots = validateAndSplitSlots(req.getDate(), req.getStartTime(), req.getEndTime(), now);

        Classroom classroom = requireActiveClassroom(req.getClassroomId());
        Seat seat = requireActiveSeat(req.getSeatId(), classroom.getId());
        assertNotBanned(userId);

        Reservation reservation = new Reservation();
        reservation.setType(ReservationType.SEAT.name());
        reservation.setUserId(userId);
        reservation.setClassroomId(classroom.getId());
        reservation.setSeatId(seat.getId());
        reservation.setReservationDate(req.getDate());
        reservation.setStartTime(req.getStartTime());
        reservation.setEndTime(req.getEndTime());
        reservation.setStatus(ReservationStatus.PENDING_CHECKIN.name());
        reservation.setCancelPenaltyPoints(0);
        reservation.setCreatedAt(now);
        reservation.setUpdatedAt(now);
        reservationMapper.insert(reservation);
        if (reservation.getId() == null) {
            throw new BusinessException(ErrorCode.INTERNAL.getCode(), "预约主键生成失败");
        }

        allocateStudentSlots(userId, reservation.getId(), slots);
        allocateSeatSlots(seat.getId(), reservation.getId(), slots);
        allocateClassroomSeats(classroom, slots);
        return ReservationResp.from(reservation);
    }

    @Override
    public ReservationResp getReservation(Long reservationId, Long actorId, String actorRole) {
        Reservation reservation = requireReservation(reservationId);
        requireOwnerOrAdmin(reservation, actorId, actorRole);
        return ReservationResp.from(reservation);
    }

    @Override
    @Transactional
    public ReservationResp cancelReservation(Long reservationId,
                                             Long actorId,
                                             String actorRole,
                                             CancelReservationReq req) {
        Reservation reservation = lockReservation(reservationId);
        boolean staffCancel = isAdmin(actorRole);
        if (!staffCancel) {
            requireOwner(reservation, actorId);
        }

        LocalDateTime now = now();
        LocalDateTime startAt = LocalDateTime.of(reservation.getReservationDate(), reservation.getStartTime());
        if (!now.isBefore(startAt)) {
            throw new BusinessException(ErrorCode.RESERVATION_STATE_ERROR.getCode(), "预约开始后不能取消");
        }

        ReservationAction action = staffCancel
                ? ReservationAction.CANCEL_STAFF
                : ReservationAction.CANCEL_STUDENT;
        ReservationStatus current = ReservationStatus.valueOf(reservation.getStatus());
        reservation.setStatus(ReservationStateMachine.transit(current, action).name());

        int penalty = 0;
        if (!staffCancel && ReservationTimePolicy.isLateCancel(
                startAt, now, properties.getFreeCancelBeforeMinutes())) {
            penalty = properties.getLateCancelPenalty();
        }
        reservation.setCancelAt(now);
        reservation.setCancelReason(req == null ? null : req.getReason());
        reservation.setCancelPenaltyPoints(penalty);
        reservation.setUpdatedAt(now);

        releaseResources(reservation);
        reservationMapper.updateById(reservation);
        return ReservationResp.from(reservation);
    }

    @Override
    @Transactional
    public ReservationResp checkIn(Long reservationId,
                                   Long studentId,
                                   String role,
                                   CheckInReq req) {
        requireRole(role, ROLE_STUDENT, "只有学生可以完成座位签到");
        Reservation reservation = lockReservation(reservationId);
        requireOwner(reservation, studentId);
        if (!ReservationType.SEAT.name().equals(reservation.getType())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "该接口只处理自习座位签到");
        }

        LocalDateTime now = now();
        LocalDateTime startAt = LocalDateTime.of(reservation.getReservationDate(), reservation.getStartTime());
        ReservationTimePolicy.CheckInAvailability availability = ReservationTimePolicy.checkInAvailability(
                startAt,
                now,
                properties.getCheckInBeforeMinutes(),
                properties.getCheckInAfterMinutes(),
                properties.getMakeupAfterMinutes()
        );
        if (availability == ReservationTimePolicy.CheckInAvailability.NOT_OPEN) {
            throw new BusinessException(ErrorCode.RESERVATION_STATE_ERROR.getCode(), "签到窗口尚未开始");
        }
        if (availability == ReservationTimePolicy.CheckInAvailability.MAKEUP) {
            throw new BusinessException(ErrorCode.RESERVATION_STATE_ERROR.getCode(), "已进入补签窗口，需管理员或教师确认");
        }
        if (availability == ReservationTimePolicy.CheckInAvailability.EXPIRED) {
            throw new BusinessException(ErrorCode.RESERVATION_STATE_ERROR.getCode(), "签到窗口已结束");
        }

        Classroom classroom = requireActiveClassroom(reservation.getClassroomId());
        validateLocation(classroom, req);

        ReservationStatus current = ReservationStatus.valueOf(reservation.getStatus());
        reservation.setStatus(ReservationStateMachine.transit(current, ReservationAction.CHECK_IN).name());
        reservation.setCheckInAt(now);
        reservation.setCheckInLat(req.getLatitude());
        reservation.setCheckInLng(req.getLongitude());
        reservation.setCheckInAccuracy(req.getAccuracy());
        reservation.setUpdatedAt(now);
        reservationMapper.updateById(reservation);
        return ReservationResp.from(reservation);
    }

    @Override
    @Transactional
    public ReservationResp endReservation(Long reservationId,
                                          Long actorId,
                                          String actorRole,
                                          boolean early) {
        Reservation reservation = lockReservation(reservationId);
        requireOwnerOrAdmin(reservation, actorId, actorRole);
        ReservationStatus current = ReservationStatus.valueOf(reservation.getStatus());
        LocalDateTime now = now();
        LocalDateTime endAt = LocalDateTime.of(reservation.getReservationDate(), reservation.getEndTime());

        ReservationAction action;
        if (!now.isBefore(endAt)) {
            action = ReservationAction.FINISH;
        } else if (early) {
            action = ReservationAction.END_EARLY;
        } else {
            throw new BusinessException(ErrorCode.RESERVATION_STATE_ERROR.getCode(), "尚未到预约结束时间");
        }

        reservation.setStatus(ReservationStateMachine.transit(current, action).name());
        reservation.setUpdatedAt(now);
        releaseResources(reservation);
        reservationMapper.updateById(reservation);
        return ReservationResp.from(reservation);
    }

    private List<Slot> validateAndSplitSlots(LocalDate date,
                                             LocalTime startTime,
                                             LocalTime endTime,
                                             LocalDateTime now) {
        if (date == null || startTime == null || endTime == null) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "日期和起止时间不能为空");
        }
        if (!startTime.isBefore(endTime)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "结束时间必须晚于开始时间");
        }
        if (!isAligned(startTime) || !isAligned(endTime)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(),
                    "时间必须按 " + properties.getSlotMinutes() + " 分钟对齐，且秒数必须为 0");
        }
        LocalDateTime startAt = LocalDateTime.of(date, startTime);
        if (!startAt.isAfter(now)) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "预约开始时间必须晚于当前时间");
        }

        List<Slot> slots = new ArrayList<>();
        LocalTime cursor = startTime;
        while (cursor.isBefore(endTime)) {
            LocalTime next = cursor.plusMinutes(properties.getSlotMinutes());
            if (next.isAfter(endTime) && !next.equals(endTime)) {
                throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "预约时长必须覆盖完整的时段");
            }
            slots.add(new Slot(date, cursor, next));
            cursor = next;
        }
        return slots;
    }

    private boolean isAligned(LocalTime time) {
        return time.getSecond() == 0
                && time.getNano() == 0
                && time.getMinute() % properties.getSlotMinutes() == 0;
    }

    private Classroom requireActiveClassroom(Long classroomId) {
        Classroom classroom = classroomMapper.selectById(classroomId);
        if (classroom == null || classroom.getStatus() == null || classroom.getStatus() != 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "教室不存在或已停用");
        }
        if (classroom.getCapacity() == null || classroom.getCapacity() <= 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "教室容量配置无效");
        }
        return classroom;
    }

    private Seat requireActiveSeat(Long seatId, Long classroomId) {
        Seat seat = seatMapper.selectById(seatId);
        if (seat == null || seat.getStatus() == null || seat.getStatus() != 1) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "座位不存在或已停用");
        }
        if (!classroomId.equals(seat.getClassroomId())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "座位不属于所选教室");
        }
        return seat;
    }

    private void assertNotBanned(Long userId) {
        Result<Boolean> result = creditClient.checkBan(userId);
        if (result == null || result.getCode() != 0) {
            throw new BusinessException(ErrorCode.INTERNAL.getCode(), "禁约校验失败，请稍后重试");
        }
        if (Boolean.TRUE.equals(result.getData())) {
            throw new BusinessException(ErrorCode.CREDIT_BANNED);
        }
    }

    private void allocateStudentSlots(Long userId, Long reservationId, List<Slot> slots) {
        for (Slot slot : slots) {
            try {
                studentSlotMapper.insert(userId, slot.date(), slot.start(), reservationId);
            } catch (DuplicateKeyException e) {
                throw new BusinessException(ErrorCode.CONFLICT.getCode(), "同一时段已有待签到或使用中的预约");
            }
        }
    }

    private void allocateSeatSlots(Long seatId, Long reservationId, List<Slot> slots) {
        for (Slot slot : slots) {
            try {
                seatSlotMapper.insert(seatId, slot.date(), slot.start(), reservationId);
            } catch (DuplicateKeyException e) {
                throw new BusinessException(ErrorCode.CONFLICT.getCode(), "该座位在所选时段已被预约");
            }
        }
    }

    private void allocateClassroomSeats(Classroom classroom, List<Slot> slots) {
        for (Slot slot : slots) {
            classroomSlotMapper.insertOpenSlotIfAbsent(
                    classroom.getId(),
                    slot.date(),
                    slot.start(),
                    slot.end(),
                    classroom.getCapacity()
            );
            ClassroomSlotOccupancy locked = classroomSlotMapper.lockSlot(
                    classroom.getId(), slot.date(), slot.start());
            if (locked == null) {
                throw new BusinessException(ErrorCode.INTERNAL.getCode(), "教室时段占用记录初始化失败");
            }
            int booked = locked.getBookedCount() == null ? 0 : locked.getBookedCount();
            if (!OccupancyRules.canReserveSeat(locked.getMode(), booked, classroom.getCapacity())) {
                throw new BusinessException(ErrorCode.CONFLICT.getCode(), "所选时段教室被整间占用或座位已满");
            }
            classroomSlotMapper.updateAllocation(
                    locked.getId(),
                    OccupancyRules.SEAT,
                    booked + 1
            );
        }
    }

    private void releaseResources(Reservation reservation) {
        List<Slot> slots = splitExistingSlots(
                reservation.getReservationDate(),
                reservation.getStartTime(),
                reservation.getEndTime());
        for (Slot slot : slots) {
            ClassroomSlotOccupancy locked = classroomSlotMapper.lockSlot(
                    reservation.getClassroomId(), slot.date(), slot.start());
            if (locked == null) {
                continue;
            }

            int nextCount = 0;
            String nextMode = OccupancyRules.OPEN;
            if (ReservationType.SEAT.name().equals(reservation.getType())) {
                int current = locked.getBookedCount() == null ? 0 : locked.getBookedCount();
                nextCount = Math.max(0, current - 1);
                if (nextCount > 0) {
                    nextMode = OccupancyRules.SEAT;
                }
            }
            classroomSlotMapper.updateAllocation(locked.getId(), nextMode, nextCount);
        }
        studentSlotMapper.deleteByReservationId(reservation.getId());
        seatSlotMapper.deleteByReservationId(reservation.getId());
    }

    private List<Slot> splitExistingSlots(LocalDate date, LocalTime startTime, LocalTime endTime) {
        List<Slot> slots = new ArrayList<>();
        LocalTime cursor = startTime;
        while (cursor.isBefore(endTime)) {
            LocalTime next = cursor.plusMinutes(properties.getSlotMinutes());
            slots.add(new Slot(date, cursor, next));
            cursor = next;
        }
        return slots;
    }

    private void validateLocation(Classroom classroom, CheckInReq req) {
        if (!GeoUtils.isAccuracyAcceptable(req.getAccuracy(), properties.getMaxLocationAccuracyMeters())) {
            throw new BusinessException(ErrorCode.LOCATION_INVALID.getCode(),
                    "定位精度不足，accuracy 不能超过 " + properties.getMaxLocationAccuracyMeters() + " 米");
        }
        if (classroom.getLatitude() == null || classroom.getLongitude() == null) {
            throw new BusinessException(ErrorCode.LOCATION_INVALID.getCode(), "教室尚未维护定位坐标");
        }

        double distance = GeoUtils.haversineMeters(
                classroom.getLatitude(),
                classroom.getLongitude(),
                req.getLatitude(),
                req.getLongitude()
        );
        int radius = classroom.getRadiusMeters() == null ? 120 : classroom.getRadiusMeters();
        if (distance > radius) {
            throw new BusinessException(ErrorCode.LOCATION_INVALID.getCode(),
                    "当前位置距离教室 " + Math.round(distance) + " 米，超出签到半径 " + radius + " 米");
        }
    }

    private Reservation requireReservation(Long reservationId) {
        Reservation reservation = reservationMapper.selectById(reservationId);
        if (reservation == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "预约不存在");
        }
        return reservation;
    }

    private Reservation lockReservation(Long reservationId) {
        Reservation reservation = reservationMapper.selectByIdForUpdate(reservationId);
        if (reservation == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "预约不存在");
        }
        return reservation;
    }

    private void requireOwner(Reservation reservation, Long actorId) {
        if (actorId == null || !actorId.equals(reservation.getUserId())) {
            throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), "不能操作他人的预约");
        }
    }

    private void requireOwnerOrAdmin(Reservation reservation, Long actorId, String actorRole) {
        if (isAdmin(actorRole)) {
            return;
        }
        requireOwner(reservation, actorId);
    }

    private boolean isAdmin(String role) {
        return role != null && ROLE_ADMIN.equalsIgnoreCase(role);
    }

    private void requireRole(String actualRole, String expectedRole, String message) {
        if (actualRole == null || !expectedRole.equalsIgnoreCase(actualRole)) {
            throw new BusinessException(ErrorCode.FORBIDDEN.getCode(), message);
        }
    }

    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.SECONDS);
    }

    private record Slot(LocalDate date, LocalTime start, LocalTime end) {
    }
}
