package com.springboot.bizconnect.domain.company.dto.join;

import com.springboot.bizconnect.entity.CompanyJoinRequest;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CompanyJoinRequestResponseDto {
    private Long requestNo;
    private Long userNo;
    private String userName;
    private String userEmail;
    private Long companyNo;
    private String companyName;
    // PENDING / APPROVED / REJECTED
    private String status;
    private LocalDateTime createdAt;

    public static CompanyJoinRequestResponseDto from(CompanyJoinRequest request) {
        return CompanyJoinRequestResponseDto.builder()
                .requestNo(request.getCompanyJoinRequestNo())
                .userNo(request.getUser().getUserNo())
                .userName(request.getUser().getName())
                .userEmail(request.getUser().getEmail())
                .companyNo(request.getCompany().getCompanyNo())
                .companyName(request.getCompany().getName())
                .status(request.getStatus().name())
                .createdAt(request.getCreatedAt())
                .build();
    }
}
