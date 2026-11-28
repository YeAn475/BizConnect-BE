package com.springboot.bizconnect.domain.auth.email;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.email-verification")
public class EmailVerificationProperties {
    // false 로 두면 회원가입 시 이메일 인증을 요구하지 않음 (로컬 테스트용)
    private boolean enabled = true;
    // 보내는 사람 표시 이름
    private String senderName = "BizConnect";
    // 메일 서버(spring.mail.username)가 설정되지 않았을 때 인증코드를 서버 로그에만 남김 (개발 환경 전용)
    private boolean logCodeWhenMailUnconfigured = false;
    private long codeTtlSeconds = 300;      // 인증코드 유효 시간: 5분
    private long resendCooldownSeconds = 60; // 재요청 대기: 1분
    private int maxAttempts = 5;              // 코드 입력 최대 횟수
    private long verifiedTtlSeconds = 1800;   // 인증 완료 후 회원가입까지 허용 시간: 30분
}
