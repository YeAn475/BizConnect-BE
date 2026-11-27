package com.springboot.bizconnect.domain.connection.service;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.connection.dto.ConnectionResponseDto;

import java.util.List;

public interface ConnectionService {
    ConnectionResponseDto request(CustomUserDetails userDetails, Long supplierCompanyNo);

    List<ConnectionResponseDto> getReceived(CustomUserDetails userDetails);

    List<ConnectionResponseDto> getSent(CustomUserDetails userDetails);

    ConnectionResponseDto approve(CustomUserDetails userDetails, Long connectionNo);

    ConnectionResponseDto reject(CustomUserDetails userDetails, Long connectionNo);

    void cancel(CustomUserDetails userDetails, Long connectionNo);

    // 상품 배정 전 확인용
    void requireApproved(Long buyerCompanyNo, Long supplierCompanyNo);
}
