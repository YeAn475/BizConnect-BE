package com.springboot.bizconnect.domain.auth.jwt;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "jwt") // application-dev.properties에서 jwt.으로 시작하는 설정값을 자동으로 매핑해줌
public class JwtProperties {
    private String secret; // jwt.secret
    // 설정값이 없는 프로파일에서도 동작하도록 기본값 지정 (설정 파일 값이 있으면 그 값이 우선)
    private Long accessTokenExpiration = 60 * 60 * 1000L; // jwt.access-token-expiration (기본 1시간)
    private Long refreshTokenExpiration = 24 * 60 * 60 * 1000L; // jwt.refresh-token-expiration (기본 1일, 로그인 시점부터 최대 기한)
}
