package com.springboot.bizconnect.domain.inquiry.repository;

import com.springboot.bizconnect.entity.Inquiry;
import com.springboot.bizconnect.entity.InquiryAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InquiryAttachmentRepository extends JpaRepository<InquiryAttachment, Long> {
    void deleteByInquiry(Inquiry inquiry);
}
