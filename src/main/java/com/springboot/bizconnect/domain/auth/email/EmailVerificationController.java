package com.springboot.bizconnect.domain.auth.email;

import com.springboot.bizconnect.domain.auth.email.dto.EmailSendRequestDto;
import com.springboot.bizconnect.domain.auth.email.dto.EmailVerificationResponseDto;
import com.springboot.bizconnect.domain.auth.email.dto.EmailVerifyRequestDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// /api/auth/** 는 SecurityConfig 에서 permitAll (로그인 전 회원가입 화면에서 호출)
@RestController
@RequestMapping("/api/auth/email")
@Tag(name = "Auth", description = "인증 관련 API")
@RequiredArgsConstructor
public class EmailVerificationController {

    private final EmailVerificationService emailVerificationService;

    @PostMapping("/send")
    @Operation(summary = "이메일 인증코드 발송", description = "회원가입할 이메일로 6자리 인증코드를 보냅니다. (5분 유효, 1분에 1번)")
    public ResponseEntity<EmailVerificationResponseDto> send(@RequestBody @Valid EmailSendRequestDto requestDto) {
        return ResponseEntity.ok(emailVerificationService.sendCode(requestDto.getEmail()));
    }

    @PostMapping("/verify")
    @Operation(summary = "이메일 인증코드 확인", description = "인증코드가 맞으면 30분 안에 회원가입할 수 있습니다. (5번 틀리면 다시 요청)")
    public ResponseEntity<EmailVerificationResponseDto> verify(@RequestBody @Valid EmailVerifyRequestDto requestDto) {
        return ResponseEntity.ok(emailVerificationService.verifyCode(requestDto.getEmail(), requestDto.getCode()));
    }
}
