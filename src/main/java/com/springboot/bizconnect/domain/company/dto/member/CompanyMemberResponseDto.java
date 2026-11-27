package com.springboot.bizconnect.domain.company.dto.member;

import com.springboot.bizconnect.entity.User;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CompanyMemberResponseDto {
    private Long userNo;
    private String name;
    private String email;
    private String positionName;
    private Long roleNo;
    private String roleName;
    private String userStatus;
    private String imageUrl;

    public static CompanyMemberResponseDto from(User user) {
        return CompanyMemberResponseDto.builder()
                .userNo(user.getUserNo())
                .name(user.getName())
                .email(user.getEmail())
                .positionName(user.getPosition() != null ? user.getPosition().getName() : null)
                .roleNo(user.getRole().getRoleNo())
                .roleName(user.getRole().getName())
                .userStatus(user.getUserStatus() != null ? user.getUserStatus().getName() : null)
                .imageUrl(user.getImageUrl())
                .build();
    }
}
