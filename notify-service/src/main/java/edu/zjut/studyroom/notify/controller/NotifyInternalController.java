package edu.zjut.studyroom.notify.controller;

import edu.zjut.studyroom.common.dto.NotifyReq;
import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.notify.service.NotifyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/notify")
public class NotifyInternalController {

    @Autowired
    private NotifyService notifyService;

    @PostMapping("/send")
    public Result<Void> send(@RequestBody NotifyReq req) {
        notifyService.send(req);
        return Result.ok();
    }
}