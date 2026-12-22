package edu.zjut.studyroom.common.api;

import edu.zjut.studyroom.common.dto.*;
import edu.zjut.studyroom.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "credit-service", path = "/internal/credit")
public interface CreditClient {

    @GetMapping("/ban/check")
    Result<Boolean> checkBan(@RequestParam("studentId") Long studentId);

    @PostMapping("/deduct")
    Result<Void> deduct(@RequestBody DeductReq req);

    @PostMapping("/fulfill")
    Result<Void> fulfill(@RequestBody FulfillReq req);

    @PostMapping("/teacher-miss")
    Result<Void> recordTeacherMiss(@RequestBody TeacherMissReq req);

    @PostMapping("/teacher-cancel")
    Result<Boolean> recordTeacherCancel(@RequestBody TeacherCancelReq req);

    @PostMapping("/teacher-fulfill")
    Result<Void> recordTeacherFulfill(@RequestBody TeacherFulfillReq req);
}