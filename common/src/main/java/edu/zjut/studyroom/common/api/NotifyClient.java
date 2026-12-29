package edu.zjut.studyroom.common.api;

import edu.zjut.studyroom.common.dto.NotifyReq;
import edu.zjut.studyroom.common.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notify-service", contextId = "notifySend", path = "/internal/notify")
public interface NotifyClient {
    @PostMapping("/send")
    Result<Void> send(@RequestBody NotifyReq req);
}