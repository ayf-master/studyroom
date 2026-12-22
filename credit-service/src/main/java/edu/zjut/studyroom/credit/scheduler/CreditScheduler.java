package edu.zjut.studyroom.credit.scheduler;

import edu.zjut.studyroom.credit.service.CreditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CreditScheduler {

    @Autowired
    private CreditService creditService;

    // 每5分钟扫描一次申诉超时
    @Scheduled(fixedDelay = 5 * 60 * 1000, initialDelay = 60 * 1000)
    public void appealTimeout() {
        creditService.autoApproveTimeoutAppeals();
    }

    // 每10分钟处理禁约到期
    @Scheduled(fixedDelay = 10 * 60 * 1000, initialDelay = 60 * 1000)
    public void banExpire() {
        creditService.expireBans();
    }
}