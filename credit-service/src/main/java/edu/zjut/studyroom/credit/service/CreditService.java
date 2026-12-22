package edu.zjut.studyroom.credit.service;

import edu.zjut.studyroom.common.dto.*;
import edu.zjut.studyroom.credit.dto.AppealAuditReq;
import edu.zjut.studyroom.credit.dto.AppealReq;
import edu.zjut.studyroom.credit.dto.CreditAccountResp;
import edu.zjut.studyroom.credit.entity.Appeal;
import edu.zjut.studyroom.credit.entity.CreditAccount;

import java.util.List;

public interface CreditService {
    boolean checkBan(Long studentId);
    CreditAccountResp getAccount(Long studentId);
    void deduct(DeductReq req);
    void fulfill(FulfillReq req);
    void recordTeacherMiss(TeacherMissReq req);
    boolean recordTeacherCancel(TeacherCancelReq req);
    void recordTeacherFulfill(TeacherFulfillReq req);
    void createAppeal(Long studentId, AppealReq req);
    List<Appeal> listMyAppeals(Long studentId);
    void auditAppeal(Long appealId, AppealAuditReq req);
    void autoApproveTimeoutAppeals();
    void expireBans();
}