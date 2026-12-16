package com.springboot.bizconnect.domain.product.repository;

import com.springboot.bizconnect.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // 우리 회사 상품 중 삭제되지 않은 것 (최신순)
    org.springframework.data.domain.Page<Product> findByCompany_CompanyNoAndIsDeletedFalseOrderByProductNoDesc(
            Long companyNo, org.springframework.data.domain.Pageable pageable);

    java.util.Optional<Product> findByProductNoAndIsDeletedFalse(Long productNo);
}
