package edu.zjut.studyroom.common.api;

import edu.zjut.studyroom.common.dto.NotifyTemplateBatchReq;
import edu.zjut.studyroom.common.dto.NotifyTemplateReq;
import edu.zjut.studyroom.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

/**
 * 调用 notify-service 的模板通知接口。
 */
@FeignClient(name = "notify-service", contextId = "notifyTemplate", path = "/internal/notify")
public interface NotifyTemplateClient {
    @PostMapping("/send-template")
    Result<Void> sendTemplate(@RequestBody NotifyTemplateReq req);

    @PostMapping("/send-template-batch")
    Result<Void> sendTemplateBatch(@RequestBody NotifyTemplateBatchReq req);
}
