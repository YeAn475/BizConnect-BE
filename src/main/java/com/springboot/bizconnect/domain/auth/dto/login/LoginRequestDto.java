package com.springboot.bizconnect.domain.auth.dto.login;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequestDto {
    // 일반 사용자는 이메일, 운영·개발관리자는 관리자 아이디(예: admin)도 허용 → 형식 검사는 서비스에서
    @NotBlank(message = "이메일을 입력해주세요.")
    private String email;
    @NotBlank(message = "비밀번호를 입력해주세요.")
    private String password;
}
