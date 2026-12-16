package com.springboot.bizconnect.domain.user.dto.status;

import com.springboot.bizconnect.entity.UserStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserStatusDto {
    private Long userStatusNo;
    private String name;

    public static UserStatusDto from(UserStatus status) {
        return UserStatusDto.builder()
                .userStatusNo(status.getUserStatusNo())
                .name(status.getName())
                .build();
    }
}
