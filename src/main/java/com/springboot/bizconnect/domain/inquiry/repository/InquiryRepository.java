package com.springboot.bizconnect.domain.inquiry.repository;

import com.springboot.bizconnect.entity.Inquiry;
import com.springboot.bizconnect.enums.inquiryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InquiryRepository extends JpaRepository<Inquiry, Long> {

    // companyNo가 null이면 전체(운영관리자용), status가 null이면 전체 상태
    @Query("""
            select i from Inquiry i
            where (:companyNo is null or i.company.companyNo = :companyNo)
              and (:userNo is null or i.user.userNo = :userNo)
              and (:status is null or i.status = :status)
            order by i.inquiryNo desc
            """)
    Page<Inquiry> search(@Param("companyNo") Long companyNo,
                         @Param("userNo") Long userNo,
                         @Param("status") inquiryStatus status,
                         Pageable pageable);
}
