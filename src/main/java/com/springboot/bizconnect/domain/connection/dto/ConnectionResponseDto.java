package com.springboot.bizconnect.domain.connection.dto;

import com.springboot.bizconnect.entity.CompanyConnection;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ConnectionResponseDto {
    private Long connectionNo;
    private Long buyerCompanyNo;
    private String buyerCompanyName;
    private Long supplierCompanyNo;
    private String supplierCompanyName;
    private String requestedByName;
    // PENDING / APPROVED / REJECTED
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ConnectionResponseDto from(CompanyConnection c) {
        return ConnectionResponseDto.builder()
                .connectionNo(c.getCompanyConnectionNo())
                .buyerCompanyNo(c.getBuyerCompany().getCompanyNo())
                .buyerCompanyName(c.getBuyerCompany().getName())
                .supplierCompanyNo(c.getSupplierCompany().getCompanyNo())
                .supplierCompanyName(c.getSupplierCompany().getName())
                .requestedByName(c.getRequestedBy() != null ? c.getRequestedBy().getName() : null)
                .status(c.getStatus().name())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }
}
