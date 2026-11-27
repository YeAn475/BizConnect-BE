package com.springboot.bizconnect.domain.user;

/**
 * user_status 테이블 값 (근무 상태)
 * 1 근무중, 2 퇴근, 3 휴가, 4 병가, 5 퇴사
 */
public final class UserStatusCodes {
    public static final long WORKING = 1L;     // 근무중 (회원가입 기본값)
    public static final long OFF_WORK = 2L;    // 퇴근 (자정 초기화 값)
    public static final long VACATION = 3L;    // 휴가
    public static final long SICK_LEAVE = 4L;  // 병가
    public static final long RESIGNED = 5L;    // 퇴사 (시스템 전용, 사용자가 선택 불가)

    private UserStatusCodes() {
    }
}
