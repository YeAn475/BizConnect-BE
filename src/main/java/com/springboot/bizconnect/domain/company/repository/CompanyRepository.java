package com.springboot.bizconnect.domain.company.repository;

import com.springboot.bizconnect.entity.Company;
import com.springboot.bizconnect.entity.Unit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    Optional<Company> findByName(String name);

    // 회사 찾기 목록: 삭제된 회사 제외, 이름순
    Page<Company> findByIsDeletedFalseOrderByNameAsc(Pageable pageable);
}
