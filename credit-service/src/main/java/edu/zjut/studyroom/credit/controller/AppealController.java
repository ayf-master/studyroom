package edu.zjut.studyroom.credit.controller;

import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.credit.dto.AppealAuditReq;
import edu.zjut.studyroom.credit.dto.AppealReq;
import edu.zjut.studyroom.credit.entity.Appeal;
import edu.zjut.studyroom.credit.service.CreditService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/credit/appeal")
public class AppealController {

    @Autowired
    private CreditService creditService;

    @PostMapping
    public Result<Void> create(@RequestHeader("X-User-Id") Long studentId,
                               @Valid @RequestBody AppealReq req) {
        creditService.createAppeal(studentId, req);
        return Result.ok();
    }

    @GetMapping("/my")
    public Result<List<Appeal>> my(@RequestHeader("X-User-Id") Long studentId) {
        return Result.ok(creditService.listMyAppeals(studentId));
    }

    @PostMapping("/{id}/audit")
    public Result<Void> audit(@PathVariable Long id,
                              @Valid @RequestBody AppealAuditReq req) {
        creditService.auditAppeal(id, req);
        return Result.ok();
    }
}