package com.springboot.bizconnect.domain.company.repository;

import com.springboot.bizconnect.entity.CompanyJoinRequest;
import com.springboot.bizconnect.enums.ApprovalStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompanyJoinRequestRepository extends JpaRepository<CompanyJoinRequest, Long> {

    boolean existsByUser_UserNoAndCompany_CompanyNoAndStatus(Long userNo, Long companyNo, ApprovalStatus status);

    List<CompanyJoinRequest> findByCompany_CompanyNoAndStatusOrderByCompanyJoinRequestNoDesc(Long companyNo, ApprovalStatus status);

    List<CompanyJoinRequest> findByUser_UserNoOrderByCompanyJoinRequestNoDesc(Long userNo);

    List<CompanyJoinRequest> findByUser_UserNoAndStatus(Long userNo, ApprovalStatus status);
}
