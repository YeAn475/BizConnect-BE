package com.springboot.bizconnect.common;

import com.springboot.bizconnect.entity.User;

/**
 * 회사 소속 여부. user.company 가 null 이면 "회사 소속 없음" (가입 직후, 운영·개발관리자).
 */
public final class CompanyUtils {

    public static final String REQUIRE_COMPANY_MESSAGE =
            "회사에 소속된 뒤 이용할 수 있습니다. 회사 찾기에서 가입을 요청하거나 신규 회사 등록을 요청해주세요.";

    private CompanyUtils() {
    }

    public static boolean isUnaffiliated(User user) {
        return user == null || user.getCompany() == null;
    }

    public static void requireAffiliated(User user) {
        if (isUnaffiliated(user)) throw new RuntimeException(REQUIRE_COMPANY_MESSAGE);
    }

    /** 소속 회사 번호 (없으면 null) */
    public static Long companyNoOf(User user) {
        return isUnaffiliated(user) ? null : user.getCompany().getCompanyNo();
    }

    /** 소속 회사 이름 (없으면 null) */
    public static String companyNameOf(User user) {
        return isUnaffiliated(user) ? null : user.getCompany().getName();
    }
}
