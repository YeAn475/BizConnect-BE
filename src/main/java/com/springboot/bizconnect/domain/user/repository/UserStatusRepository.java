package com.springboot.bizconnect.domain.user.repository;

import com.springboot.bizconnect.entity.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserStatusRepository extends JpaRepository<UserStatus, Long> {

    // 사용자가 선택할 수 있는 상태 (퇴사 제외)
    java.util.List<UserStatus> findByUserStatusNoNotOrderByUserStatusNoAsc(Long excludedNo);
}
