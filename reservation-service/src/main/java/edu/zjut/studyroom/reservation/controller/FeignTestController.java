package edu.zjut.studyroom.reservation.controller;

import edu.zjut.studyroom.common.api.CreditClient;
import edu.zjut.studyroom.common.result.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reservation")
public class FeignTestController {

    @Autowired
    private CreditClient creditClient;

    @GetMapping("/test-feign")
    public Result<Boolean> testFeign() {
        return creditClient.checkBan(1L);
    }
}