package com.springboot.bizconnect.config;

import com.springboot.bizconnect.common.CompanyUtils;
import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 회사 업무 API(주문·배정·상품·일정·거래처·구성원 관리 등)는 "회사 소속 아님" 사용자가 호출할 수 없다.
 * 소속 없는 사용자들은 모두 같은 시스템 회사(1번)에 들어 있어서, 막지 않으면 서로의 일정·주문 등이 섞여 보인다.
 * 차단할 경로는 WebMvcConfig 에서 지정한다.
 */
public class CompanyRequiredInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CustomUserDetails details) {
            CompanyUtils.requireAffiliated(details.getUser());
        }
        return true;
    }
}
