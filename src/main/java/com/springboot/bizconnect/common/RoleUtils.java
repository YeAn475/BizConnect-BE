package com.springboot.bizconnect.common;

import com.springboot.bizconnect.entity.User;

import java.util.Arrays;

/**
 * role_no 기반 권한 체크 공통 유틸.
 * 1: 일반, 2: 회사관리자, 3: 운영관리자, 4: 개발관리자
 * (FE src/lib/permissions.ts 의 RULES 와 같은 기준을 유지할 것)
 */
public final class RoleUtils {

    public static final long USER = 1L;
    public static final long COMPANY_ADMIN = 2L;
    public static final long OPERATION_ADMIN = 3L;
    public static final long DEV_ADMIN = 4L;

    private RoleUtils() {
    }

    public static boolean hasRole(User user, long... roleNos) {
        if (user == null || user.getRole() == null) return false;
        long roleNo = user.getRole().getRoleNo();
        return Arrays.stream(roleNos).anyMatch(r -> r == roleNo);
    }

    public static void requireRole(User user, String message, long... roleNos) {
        if (!hasRole(user, roleNos)) throw new RuntimeException(message);
    }

    /** 운영·개발관리자 (플랫폼 관리자) */
    public static boolean isPlatformAdmin(User user) {
        return hasRole(user, OPERATION_ADMIN, DEV_ADMIN);
    }
}
