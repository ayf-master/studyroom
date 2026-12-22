package edu.zjut.studyroom.reservation.controller;

import edu.zjut.studyroom.common.result.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/reservation")
public class HealthController {
    @GetMapping("/health")
    public Result<String> health() {
        return Result.ok("reservation-service");
    }
}