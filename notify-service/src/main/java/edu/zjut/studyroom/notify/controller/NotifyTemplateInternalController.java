package edu.zjut.studyroom.notify.controller;

import edu.zjut.studyroom.common.dto.NotifyTemplateBatchReq;
import edu.zjut.studyroom.common.dto.NotifyTemplateReq;
import edu.zjut.studyroom.common.result.Result;
import edu.zjut.studyroom.notify.service.NotifyTemplateService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 给其他服务调用的模板通知接口。
 */
@RestController
@RequestMapping("/internal/notify")
public class NotifyTemplateInternalController {

    @Autowired
    private NotifyTemplateService notifyTemplateService;

    @PostMapping("/send-template")
    public Result<Void> send(@RequestBody NotifyTemplateReq req) {
        notifyTemplateService.sendByTemplate(req);
        return Result.ok();
    }

    @PostMapping("/send-template-batch")
    public Result<Void> sendBatch(@RequestBody NotifyTemplateBatchReq req) {
        notifyTemplateService.sendByTemplateBatch(req);
        return Result.ok();
    }
}
