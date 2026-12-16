package com.springboot.bizconnect.domain.schedule.repository;

import com.springboot.bizconnect.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    // 기간과 겹치는 일정 (월 경계에 걸친 일정도 포함): started < to AND ended > from
    @Query("""
            select s from Schedule s
            join fetch s.user
            where s.company.companyNo = :companyNo
              and s.isDeleted = false
              and s.startedAt < :to
              and s.endedAt > :from
              and (:userNo is null or s.user.userNo = :userNo)
            order by s.startedAt asc, s.scheduleNo asc
            """)
    List<Schedule> findInRange(@Param("companyNo") Long companyNo,
                               @Param("from") LocalDateTime from,
                               @Param("to") LocalDateTime to,
                               @Param("userNo") Long userNo);

    Optional<Schedule> findByScheduleNoAndIsDeletedFalse(Long scheduleNo);
}
