package com.springboot.bizconnect.domain.notice.repository;

import com.springboot.bizconnect.entity.Notice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface NoticeRepository extends JpaRepository<Notice, Long> {

    Page<Notice> findByIsDeletedFalseOrderByNoticeNoDesc(Pageable pageable);

    Optional<Notice> findByNoticeNoAndIsDeletedFalse(Long noticeNo);

    // 조회수만 올리고 updated_at은 유지 (DB의 ON UPDATE current_timestamp 때문에 명시적으로 자기 값으로 설정)
    @Modifying(clearAutomatically = true)
    @Query("update Notice n set n.viewCount = n.viewCount + 1, n.updatedAt = n.updatedAt where n.noticeNo = :noticeNo")
    int increaseViewCount(@Param("noticeNo") Long noticeNo);
}
