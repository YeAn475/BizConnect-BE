package com.springboot.bizconnect.domain.inquiry.repository;

import com.springboot.bizconnect.entity.inquiry_category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InquiryCategoryRepository extends JpaRepository<inquiry_category, Long> {
}
