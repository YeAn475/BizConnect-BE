package com.springboot.bizconnect.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 회사에 소속되어야 쓸 수 있는 API
        registry.addInterceptor(new CompanyRequiredInterceptor())
                .addPathPatterns(
                        "/api/buyerOrder/**",
                        "/api/SupplierOrder/**",
                        "/api/cart/**",
                        "/api/admin/cart/**",
                        "/api/product/**",
                        "/api/schedule/**",
                        "/api/connection/**",
                        "/api/company/",              // 회사 정보 수정 (PATCH)
                        "/api/company/me",            // 우리 회사 상세 조회
                        "/api/company/account",
                        "/api/company/registration",
                        "/api/company/members",
                        "/api/company/join-requests",  // 우리 회사에 들어온 가입 요청 목록
                        "/api/company/join-requests/*/approve",
                        "/api/company/join-requests/*/reject");
        // 비밀번호 초기화(/api/user/{userNo}/password/reset)는 회사 없는 운영관리자도 할 수 있어 서비스에서 권한 확인
        // 회사 찾기·가입 요청·내 가입 요청·신규 회사 등록 요청·문의·공지·채팅·친구·알림은 소속 없이도 사용 가능
    }
}
