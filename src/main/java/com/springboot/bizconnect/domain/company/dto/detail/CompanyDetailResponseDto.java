package com.springboot.bizconnect.domain.company.dto.detail;

import java.time.LocalDateTime;
import java.util.List;

/** 우리 회사 상세 — 기본 정보 + 등록된 법인 계좌·사업자등록번호 */
public record CompanyDetailResponseDto(
        Long companyNo,
        String companyName,
        String affiliationName,
        String branchName,
        String address,
        String phoneNumber,
        List<NumberItem> accounts,
        List<NumberItem> registrations
) {
    public record NumberItem(Long id, String number, LocalDateTime createdAt) {
    }
}
