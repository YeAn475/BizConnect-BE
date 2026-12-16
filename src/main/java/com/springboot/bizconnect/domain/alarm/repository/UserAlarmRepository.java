package com.springboot.bizconnect.domain.alarm.repository;

import com.springboot.bizconnect.entity.UserAlarm;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserAlarmRepository extends JpaRepository<UserAlarm, UserAlarm.userAlarmNo> {
    // 최신 알람이 먼저 오도록 정렬 (정렬이 없으면 PK 순 = 오래된 순이라 새 알람이 첫 페이지에 안 보였음)
    Page<UserAlarm> findByUser_UserNoAndIsDeletedFalseOrderByAlarm_AlarmNoDesc(Long userNo, Pageable pageable);

    long countByUser_UserNoAndIsDeletedFalseAndIsReadFalse(Long userNo);
    Optional<UserAlarm> findByUser_UserNoAndAlarm_AlarmNo(Long userNo, Long alarmNo);
}
