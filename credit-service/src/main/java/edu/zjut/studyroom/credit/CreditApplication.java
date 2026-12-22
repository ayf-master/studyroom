package edu.zjut.studyroom.credit;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "edu.zjut.studyroom")
@MapperScan("edu.zjut.studyroom.credit.mapper")
@EnableFeignClients(basePackages = "edu.zjut.studyroom.common.api")
@EnableScheduling
public class CreditApplication {
    public static void main(String[] args) {
        SpringApplication.run(CreditApplication.class, args);
    }
}