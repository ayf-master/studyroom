package edu.zjut.studyroom.notify.controller;

import edu.zjut.studyroom.common.dto.NotifyReq;
import edu.zjut.studyroom.common.result.Result;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/notify")
public class NotifyInternalController {

    @PostMapping("/send")
    public Result<Void> send(@RequestBody NotifyReq req) {
        return Result.ok();
    }
}