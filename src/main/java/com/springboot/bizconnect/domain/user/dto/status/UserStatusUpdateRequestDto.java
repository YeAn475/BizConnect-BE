package com.springboot.bizconnect.domain.user.dto.status;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class UserStatusUpdateRequestDto {
    @NotNull(message = "변경할 상태를 선택해주세요.")
    private Long userStatusNo;
}
