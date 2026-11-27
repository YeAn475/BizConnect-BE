package com.springboot.bizconnect.domain.connection.repository;

import com.springboot.bizconnect.entity.Company;
import com.springboot.bizconnect.entity.CompanyConnection;
import com.springboot.bizconnect.enums.ApprovalStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CompanyConnectionRepository extends JpaRepository<CompanyConnection, Long> {

    Optional<CompanyConnection> findByBuyerCompany_CompanyNoAndSupplierCompany_CompanyNo(Long buyerCompanyNo, Long supplierCompanyNo);

    boolean existsByBuyerCompany_CompanyNoAndSupplierCompany_CompanyNoAndStatus(
            Long buyerCompanyNo, Long supplierCompanyNo, ApprovalStatus status);

    // 공급사가 받은 요청
    List<CompanyConnection> findBySupplierCompany_CompanyNoOrderByCompanyConnectionNoDesc(Long supplierCompanyNo);

    // 구매사가 보낸 요청
    List<CompanyConnection> findByBuyerCompany_CompanyNoOrderByCompanyConnectionNoDesc(Long buyerCompanyNo);

    // 공급사 기준 거래 중인 구매사 (상품 배정 대상)
    @Query("select c.buyerCompany from CompanyConnection c where c.supplierCompany.companyNo = :supplierCompanyNo and c.status = :status order by c.buyerCompany.name")
    Page<Company> findBuyers(@Param("supplierCompanyNo") Long supplierCompanyNo, @Param("status") ApprovalStatus status, Pageable pageable);

    // 구매사 기준 거래 중인 공급사 (카탈로그)
    @Query("select c.supplierCompany from CompanyConnection c where c.buyerCompany.companyNo = :buyerCompanyNo and c.status = :status order by c.supplierCompany.name")
    Page<Company> findSuppliers(@Param("buyerCompanyNo") Long buyerCompanyNo, @Param("status") ApprovalStatus status, Pageable pageable);
}
