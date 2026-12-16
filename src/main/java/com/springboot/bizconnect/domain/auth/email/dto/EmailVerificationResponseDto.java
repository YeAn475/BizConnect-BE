package com.springboot.bizconnect.domain.auth.email.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class EmailVerificationResponseDto {
    private String message;
    // 인증코드 유효 시간(초). 인증 완료 응답에서는 회원가입을 마쳐야 하는 남은 시간
    private long expiresInSeconds;
    // 다시 요청할 수 있을 때까지 기다려야 하는 시간(초)
    private long resendAfterSeconds;
}
