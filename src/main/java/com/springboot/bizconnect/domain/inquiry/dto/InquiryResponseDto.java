package com.springboot.bizconnect.domain.inquiry.dto;

import com.springboot.bizconnect.entity.Inquiry;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class InquiryResponseDto {
    private Long inquiryNo;
    private String companyName;
    private Long userNo;
    private String author;
    private Long categoryNo;
    private String categoryName;
    private String title;
    private String content;
    // PENDING(답변 대기) / ANSWERED(답변 완료) / CLOSED(종료)
    private String status;
    private String answer;
    private String answeredBy;
    private LocalDateTime answeredAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean isMine;

    public static InquiryResponseDto of(Inquiry inquiry, Long myUserNo) {
        return InquiryResponseDto.builder()
                .inquiryNo(inquiry.getInquiryNo())
                .companyName(inquiry.getCompany() != null ? inquiry.getCompany().getName() : null)
                .userNo(inquiry.getUser().getUserNo())
                .author(inquiry.getUser().getName())
                .categoryNo(inquiry.getInquiryCategory().getInquiryCategoryNo())
                .categoryName(inquiry.getInquiryCategory().getName())
                .title(inquiry.getTitle())
                .content(inquiry.getContent())
                .status(inquiry.getStatus().name())
                .answer(inquiry.getAnswer())
                .answeredBy(inquiry.getAnsweredBy() != null ? inquiry.getAnsweredBy().getName() : null)
                .answeredAt(inquiry.getAnsweredAt())
                .createdAt(inquiry.getCreatedAt())
                .updatedAt(inquiry.getUpdatedAt())
                .isMine(inquiry.getUser().getUserNo().equals(myUserNo))
                .build();
    }
}
