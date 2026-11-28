package com.springboot.bizconnect.domain.auth.service.impl;

import com.springboot.bizconnect.common.RoleUtils;
import com.springboot.bizconnect.domain.auth.RefreshTokenService;
import com.springboot.bizconnect.domain.auth.email.EmailVerificationService;
import com.springboot.bizconnect.domain.auth.dto.login.LoginRequestDto;
import com.springboot.bizconnect.domain.auth.dto.login.LoginResponseDto;
import com.springboot.bizconnect.domain.auth.jwt.JwtTokenProvider;
import com.springboot.bizconnect.domain.auth.service.AuthService;
import com.springboot.bizconnect.domain.user.repository.UserRepository;
import com.springboot.bizconnect.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;

    @Override
    public LoginResponseDto login(LoginRequestDto loginRequestDto) {
        // 이메일은 대소문자·앞뒤 공백 구분 없이 저장/조회 (회원가입과 같은 규칙)
        String email = EmailVerificationService.normalize(loginRequestDto.getEmail());
        // 계정 존재 여부를 알려주지 않도록 실패 메시지는 하나로 통일
        // 이메일 형식이 아닌 아이디(예: admin)는 운영·개발관리자 계정만 로그인 가능
        boolean adminId = !email.contains("@");
        User user = userRepository.findByEmail(email)
                .filter(u -> !adminId || RoleUtils.isPlatformAdmin(u))
                .filter(u -> !Boolean.TRUE.equals(u.getIsDeleted()))
                .filter(u -> passwordEncoder.matches(loginRequestDto.getPassword(), u.getPassword()))
                .orElseThrow(() -> new RuntimeException("이메일 또는 비밀번호가 올바르지 않습니다."));

        String accessToken = jwtTokenProvider.createAccessToken(user.getEmail(), user.getRole().getName());
        String refreshToken = jwtTokenProvider.createRefreshToken(user.getEmail(), user.getRole().getName());

        refreshTokenService.saveRefreshToken(user.getEmail(), refreshToken,
                jwtTokenProvider.getExpiration(refreshToken).getTime() - System.currentTimeMillis());

        return LoginResponseDto.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .build();
    }

    @Override
    public LoginResponseDto refresh(String refreshToken) {

        refreshToken = refreshToken.trim().replace("\"", "");

        // 토큰 유효성 검사
        if(!jwtTokenProvider.validateToken(refreshToken)) {
            throw new RuntimeException("Refresh 토큰이 일치하지 않습니다.");
        }

        // 토큰에서 이메일 추출
        String email = jwtTokenProvider.getEmail(refreshToken);

        // Redis에 저장된 토큰과 비교
        if(!refreshTokenService.validateRefreshToken(email, refreshToken)) {
            throw new RuntimeException("Refresh 토큰이 일치하지 않습니다.");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));

        String newAccessToken = jwtTokenProvider.createAccessToken(user.getEmail(), user.getRole().getName());
        // 새 refresh 토큰도 기존 토큰과 같은 시각에 만료 (로그인 후 최대 1일, 이후에는 다시 로그인해야 함)
        Date expiresAt = jwtTokenProvider.getExpiration(refreshToken);
        String newRefreshToken = jwtTokenProvider.createRefreshToken(user.getEmail(), user.getRole().getName(), expiresAt);

        // new Refresh 토큰 redis에 저장
        refreshTokenService.saveRefreshToken(email, newRefreshToken, expiresAt.getTime() - System.currentTimeMillis());

        return LoginResponseDto.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .build();
    }

    @Override
    public void logout(String email) {
        refreshTokenService.deleteRefreshToken(email);
    }
}
