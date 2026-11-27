package com.springboot.bizconnect.domain.user;

import com.springboot.bizconnect.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/*
 * 근무 상태는 "오늘 지금" 상태라서 하루가 지나면 초기화한다.
 * (초기화하지 않으면 어제 설정한 "휴가"가 오늘까지 남음. 여러 날 휴가는 일정으로 등록)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserStatusResetScheduler {

    private final UserRepository userRepository;

    @Scheduled(cron = "0 0 0 * * *", zone = "Asia/Seoul")
    @Transactional
    public void resetDailyStatus() {
        int updated = userRepository.resetWorkStatus(UserStatusCodes.OFF_WORK, UserStatusCodes.RESIGNED);
        log.info("근무 상태 자정 초기화: {}명 → 퇴근", updated);
    }
}
