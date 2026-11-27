package com.springboot.bizconnect.domain.user.dto.profile;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Builder
@Getter
@AllArgsConstructor
public class UserProfileResponseDto {
    private Long userNo;
    private String name;
    // 권한 판단용 (1: 일반, 2: 회사관리자, 3: 운영관리자, 4: 개발관리자)
    private Long roleNo;
    private String roleName;
    private Long companyNo;
    private String companyName;
    private String positionName;
    private Long userStatusNo;
    private String userStatus;
    private String email;
    private String phoneNumber;
    private String address;
    private String imageUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean isOpened;
}
