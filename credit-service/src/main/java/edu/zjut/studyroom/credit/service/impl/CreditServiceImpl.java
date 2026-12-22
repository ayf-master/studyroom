package edu.zjut.studyroom.credit.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import edu.zjut.studyroom.common.api.NotifyClient;
import edu.zjut.studyroom.common.dto.*;
import edu.zjut.studyroom.common.exception.BusinessException;
import edu.zjut.studyroom.common.result.ErrorCode;
import edu.zjut.studyroom.credit.config.CreditProperties;
import edu.zjut.studyroom.credit.dto.AppealAuditReq;
import edu.zjut.studyroom.credit.dto.AppealReq;
import edu.zjut.studyroom.credit.dto.CreditAccountResp;
import edu.zjut.studyroom.credit.entity.*;
import edu.zjut.studyroom.credit.enums.AppealStatus;
import edu.zjut.studyroom.credit.enums.TeacherFulfillmentType;
import edu.zjut.studyroom.credit.enums.ViolationType;
import edu.zjut.studyroom.credit.mapper.*;
import edu.zjut.studyroom.credit.service.CreditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class CreditServiceImpl implements CreditService {

    @Autowired private CreditAccountMapper accountMapper;
    @Autowired private ViolationRecordMapper violationMapper;
    @Autowired private AppealMapper appealMapper;
    @Autowired private TeacherFulfillmentMapper teacherFulfillmentMapper;
    @Autowired private TeacherStatMapper teacherStatMapper;
    @Autowired private CreditProperties props;
    @Autowired private NotifyClient notifyClient;

    private CreditAccount getOrCreateAccount(Long studentId) {
        CreditAccount account = accountMapper.selectById(studentId);
        if (account == null) {
            account = new CreditAccount();
            account.setStudentId(studentId);
            account.setScore(props.getInitialScore());
            account.setConsecutiveFulfillment(0);
            accountMapper.insert(account);
        }
        return account;
    }

    private void lazyExpireBan(CreditAccount account) {
        if (account.getBanUntil() != null && !LocalDateTime.now().isBefore(account.getBanUntil())) {
            account.setScore(Math.max(account.getScore(), props.getRestoreScoreOnBanExpire()));
            account.setBanUntil(null);
            accountMapper.updateById(account);
        }
    }

    @Override
    public boolean checkBan(Long studentId) {
        CreditAccount account = getOrCreateAccount(studentId);
        lazyExpireBan(account);
        return account.getBanUntil() != null && LocalDateTime.now().isBefore(account.getBanUntil());
    }

    @Override
    public CreditAccountResp getAccount(Long studentId) {
        CreditAccount account = getOrCreateAccount(studentId);
        lazyExpireBan(account);
        CreditAccountResp resp = new CreditAccountResp();
        resp.setStudentId(account.getStudentId());
        resp.setScore(account.getScore());
        resp.setBanned(account.getBanUntil() != null && LocalDateTime.now().isBefore(account.getBanUntil()));
        resp.setBanUntil(account.getBanUntil());
        resp.setConsecutiveFulfillment(account.getConsecutiveFulfillment());
        return resp;
    }

    @Override
    @Transactional
    public void deduct(DeductReq req) {
        CreditAccount account = getOrCreateAccount(req.getStudentId());
        lazyExpireBan(account);

        int points = req.getPoints();
        String reason = req.getReason();
        String type = ViolationType.NO_SHOW.name();

        if (req.getReason() != null) {
            String r = req.getReason();
            if (r.contains("卡点取消") || r.contains("LATE_CANCEL")) {
                points = props.getLateCancelDeduct();
                type = ViolationType.LATE_CANCEL.name();
            } else if (r.contains("定位作弊") || r.contains("LOCATION_CHEAT")) {
                points = props.getNoShowDeduct() + props.getLocationCheatExtra();
                type = ViolationType.LOCATION_CHEAT.name();
            } else if (r.contains("爽约") || r.contains("NO_SHOW")) {
                points = props.getNoShowDeduct();
                type = ViolationType.NO_SHOW.name();
            }
        }
        if (points <= 0) {
            points = props.getNoShowDeduct();
        }

        int newScore = Math.max(0, account.getScore() - points);
        account.setScore(newScore);
        account.setConsecutiveFulfillment(0);

        boolean newlyBanned = false;
        if (newScore < props.getBanThreshold()
                && (account.getBanUntil() == null || !LocalDateTime.now().isBefore(account.getBanUntil()))) {
            account.setBanUntil(LocalDateTime.now().plusDays(props.getBanDays()));
            newlyBanned = true;
        }
        accountMapper.updateById(account);

        ViolationRecord record = new ViolationRecord();
        record.setStudentId(req.getStudentId());
        record.setReservationId(req.getReservationId());
        record.setType(type);
        record.setPoints(points);
        record.setReason(reason);
        violationMapper.insert(record);

        if (newlyBanned) {
            sendNotify(req.getStudentId(), "禁约通知", "HIGH",
                    "你的信誉分已低于60分，已被禁止预约7天，到期恢复至60分。");
        } else {
            sendNotify(req.getStudentId(), "违约判定", "NORMAL",
                    "你有一条违约记录：" + reason + "，扣 " + points + " 分，当前 " + newScore + " 分。");
        }
    }

    @Override
    public void fulfill(FulfillReq req) {
        CreditAccount account = getOrCreateAccount(req.getStudentId());
        lazyExpireBan(account);

        if (account.getBanUntil() != null && LocalDateTime.now().isBefore(account.getBanUntil())) {
            return; // 禁约期内不恢复
        }
        if (account.getScore() >= 100) {
            account.setConsecutiveFulfillment(0);
            accountMapper.updateById(account);
            return;
        }
        int next = account.getConsecutiveFulfillment() == null ? 0 : account.getConsecutiveFulfillment() + 1;
        if (next >= props.getConsecutiveFulfillNeed()) {
            account.setScore(Math.min(100, account.getScore() + props.getConsecutiveFulfillAdd()));
            account.setConsecutiveFulfillment(0);
        } else {
            account.setConsecutiveFulfillment(next);
        }
        accountMapper.updateById(account);
    }

    @Override
    public void recordTeacherMiss(TeacherMissReq req) {
        TeacherFulfillment record = new TeacherFulfillment();
        record.setTeacherId(req.getTeacherId());
        record.setReservationId(req.getReservationId());
        record.setType(TeacherFulfillmentType.MISS.name());
        record.setReason(req.getReason());
        teacherFulfillmentMapper.insert(record);

        TeacherStat stat = getOrCreateTeacherStat(req.getTeacherId());
        stat.setConsecutiveMissCount(stat.getConsecutiveMissCount() + 1);
        stat.setTotalMissCount(stat.getTotalMissCount() + 1);
        if (stat.getConsecutiveMissCount() >= props.getTeacherConsecutiveMissAudit()) {
            stat.setNeedAudit(1);
            sendNotify(req.getTeacherId(), "教师履约审核提醒", "HIGH",
                    "连续未履约达到" + stat.getConsecutiveMissCount() + "次，已触发管理员审核。");
        }
        teacherStatMapper.updateById(stat);
    }

    @Override
    public boolean recordTeacherCancel(TeacherCancelReq req) {
        String month = YearMonth.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));
        TeacherStat stat = getOrCreateTeacherStat(req.getTeacherId());

        if (!month.equals(stat.getCurrentCancelMonth())) {
            stat.setCurrentCancelMonth(month);
            stat.setMonthCancelCount(0);
        }

        if (stat.getMonthCancelCount() >= props.getTeacherCancelMonthLimit()
                && !Boolean.TRUE.equals(req.getAdminApproved())) {
            return false; // 需要管理员审批
        }

        stat.setMonthCancelCount(stat.getMonthCancelCount() + 1);
        teacherStatMapper.updateById(stat);

        TeacherFulfillment record = new TeacherFulfillment();
        record.setTeacherId(req.getTeacherId());
        record.setReservationId(req.getReservationId());
        record.setType(TeacherFulfillmentType.CANCEL.name());
        record.setReason(req.getReason());
        teacherFulfillmentMapper.insert(record);
        return true;
    }

    @Override
    public void recordTeacherFulfill(TeacherFulfillReq req) {
        TeacherStat stat = getOrCreateTeacherStat(req.getTeacherId());
        stat.setConsecutiveMissCount(0);
        stat.setNeedAudit(0);
        teacherStatMapper.updateById(stat);

        TeacherFulfillment record = new TeacherFulfillment();
        record.setTeacherId(req.getTeacherId());
        record.setReservationId(req.getReservationId());
        record.setType(TeacherFulfillmentType.FULFILL.name());
        record.setReason("正常履约");
        teacherFulfillmentMapper.insert(record);
    }

    @Override
    public void createAppeal(Long studentId, AppealReq req) {
        ViolationRecord violation = violationMapper.selectById(req.getViolationId());
        if (violation == null || !violation.getStudentId().equals(studentId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "违约记录不存在");
        }
        if (violation.getCreatedAt().plusHours(props.getAppealHours()).isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "已超过24小时申诉时限");
        }
        Long monthCount = appealMapper.selectCount(new LambdaQueryWrapper<Appeal>()
                .eq(Appeal::getStudentId, studentId)
                .ge(Appeal::getCreatedAt, LocalDate.now().withDayOfMonth(1).atStartOfDay()));
        if (monthCount >= props.getAppealMonthLimit()) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "本月申诉次数已达上限");
        }
        Long pending = appealMapper.selectCount(new LambdaQueryWrapper<Appeal>()
                .eq(Appeal::getViolationId, req.getViolationId())
                .eq(Appeal::getStatus, AppealStatus.PENDING.name()));
        if (pending > 0) {
            throw new BusinessException(ErrorCode.CONFLICT.getCode(), "该违约记录已有待审核申诉");
        }

        Appeal appeal = new Appeal();
        appeal.setViolationId(req.getViolationId());
        appeal.setStudentId(studentId);
        appeal.setReservationId(violation.getReservationId());
        appeal.setReason(req.getReason());
        appeal.setStatus(AppealStatus.PENDING.name());
        appealMapper.insert(appeal);
    }

    @Override
    public List<Appeal> listMyAppeals(Long studentId) {
        return appealMapper.selectList(new LambdaQueryWrapper<Appeal>()
                .eq(Appeal::getStudentId, studentId)
                .orderByDesc(Appeal::getCreatedAt));
    }

    @Override
    @Transactional
    public void auditAppeal(Long appealId, AppealAuditReq req) {
        Appeal appeal = appealMapper.selectById(appealId);
        if (appeal == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND.getCode(), "申诉不存在");
        }
        if (!AppealStatus.PENDING.name().equals(appeal.getStatus())) {
            throw new BusinessException(ErrorCode.PARAM_ERROR.getCode(), "申诉已处理");
        }

        if (Boolean.TRUE.equals(req.getApproved())) {
            doApproveAppeal(appeal, AppealStatus.APPROVED.name(), req.getComment(), req.getAuditorId());
        } else {
            appeal.setStatus(AppealStatus.REJECTED.name());
            appeal.setAuditComment(req.getComment());
            appeal.setAuditorId(req.getAuditorId());
            appeal.setAuditedAt(LocalDateTime.now());
            appealMapper.updateById(appeal);
            sendNotify(appeal.getStudentId(), "申诉结果通知", "NORMAL", "你的申诉被驳回：" + req.getComment());
        }
    }

    private void doApproveAppeal(Appeal appeal, String status, String comment, Long auditorId) {
        ViolationRecord violation = violationMapper.selectById(appeal.getViolationId());
        if (violation != null) {
            CreditAccount account = getOrCreateAccount(appeal.getStudentId());
            account.setScore(Math.min(100, account.getScore() + violation.getPoints()));
            if (account.getBanUntil() != null && account.getScore() >= props.getBanThreshold()) {
                account.setBanUntil(null);
            }
            accountMapper.updateById(account);
        }
        appeal.setStatus(status);
        appeal.setAuditComment(comment);
        appeal.setAuditorId(auditorId);
        appeal.setAuditedAt(LocalDateTime.now());
        appealMapper.updateById(appeal);
        sendNotify(appeal.getStudentId(), "申诉结果通知", "NORMAL", "你的申诉已通过，扣分已撤销。");
    }

    @Override
    public void autoApproveTimeoutAppeals() {
        LocalDateTime deadline = LocalDateTime.now().minusHours(props.getAppealAuditHours());
        List<Appeal> list = appealMapper.selectList(new LambdaQueryWrapper<Appeal>()
                .eq(Appeal::getStatus, AppealStatus.PENDING.name())
                .le(Appeal::getCreatedAt, deadline));
        for (Appeal appeal : list) {
            doApproveAppeal(appeal, AppealStatus.AUTO_APPROVED.name(), "超时自动通过", null);
        }
    }

    @Override
    public void expireBans() {
        List<CreditAccount> list = accountMapper.selectList(new LambdaQueryWrapper<CreditAccount>()
                .isNotNull(CreditAccount::getBanUntil)
                .le(CreditAccount::getBanUntil, LocalDateTime.now()));
        for (CreditAccount account : list) {
            account.setScore(Math.max(account.getScore(), props.getRestoreScoreOnBanExpire()));
            account.setBanUntil(null);
            accountMapper.updateById(account);
        }
    }

    private TeacherStat getOrCreateTeacherStat(Long teacherId) {
        TeacherStat stat = teacherStatMapper.selectById(teacherId);
        if (stat == null) {
            stat = new TeacherStat();
            stat.setTeacherId(teacherId);
            stat.setMonthCancelCount(0);
            stat.setConsecutiveMissCount(0);
            stat.setTotalMissCount(0);
            stat.setNeedAudit(0);
            teacherStatMapper.insert(stat);
        }
        return stat;
    }

    private void sendNotify(Long userId, String title, String priority, String content) {
        try {
            NotifyReq notifyReq = new NotifyReq();
            notifyReq.setUserId(userId);
            notifyReq.setType(title);
            notifyReq.setTitle(title);
            notifyReq.setContent(content);
            notifyReq.setPriority(priority);
            notifyClient.send(notifyReq);
        } catch (Exception e) {
            // 通知失败不影响主流程
            e.printStackTrace();
        }
    }
}