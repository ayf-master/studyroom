package edu.zjut.studyroom.credit.controller;

import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.credit.dto.CreditAccountResp;
import edu.zjut.studyroom.credit.service.CreditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/credit")
public class CreditController {

    @Autowired
    private CreditService creditService;

    @GetMapping("/account/{studentId}")
    public Result<CreditAccountResp> account(@PathVariable Long studentId) {
        return Result.ok(creditService.getAccount(studentId));
    }
}