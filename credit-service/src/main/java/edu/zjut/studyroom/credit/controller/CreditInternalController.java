package edu.zjut.studyroom.credit.controller;

import edu.zjut.studyroom.common.dto.*;
import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.credit.service.CreditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/credit")
public class CreditInternalController {

    @Autowired
    private CreditService creditService;

    @GetMapping("/ban/check")
    public Result<Boolean> checkBan(@RequestParam("studentId") Long studentId) {
        return Result.ok(creditService.checkBan(studentId));
    }

    @PostMapping("/deduct")
    public Result<Void> deduct(@RequestBody DeductReq req) {
        creditService.deduct(req);
        return Result.ok();
    }

    @PostMapping("/fulfill")
    public Result<Void> fulfill(@RequestBody FulfillReq req) {
        creditService.fulfill(req);
        return Result.ok();
    }

    @PostMapping("/teacher-miss")
    public Result<Void> recordTeacherMiss(@RequestBody TeacherMissReq req) {
        creditService.recordTeacherMiss(req);
        return Result.ok();
    }

    @PostMapping("/teacher-cancel")
    public Result<Boolean> recordTeacherCancel(@RequestBody TeacherCancelReq req) {
        return Result.ok(creditService.recordTeacherCancel(req));
    }

    @PostMapping("/teacher-fulfill")
    public Result<Void> recordTeacherFulfill(@RequestBody TeacherFulfillReq req) {
        creditService.recordTeacherFulfill(req);
        return Result.ok();
    }
}