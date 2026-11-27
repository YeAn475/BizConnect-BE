package com.springboot.bizconnect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableJpaAuditing
@EnableScheduling // 근무 상태 자정 초기화 (UserStatusResetScheduler)
@SpringBootApplication
public class BizConnectApplication {

    public static void main(String[] args) {
        SpringApplication.run(BizConnectApplication.class, args);
    }

}
