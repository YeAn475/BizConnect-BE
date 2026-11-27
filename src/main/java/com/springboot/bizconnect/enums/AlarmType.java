package com.springboot.bizconnect.enums;

public enum AlarmType {
    COMPANY_REGISTER_REQUEST,   // 회사 등록 요청
    COMPANY_CONNECT_REQUEST,    // 거래처 연결 요청 (구매사 → 공급사)
    COMPANY_JOIN_REQUEST,       // 회사 가입 요청 (사용자 → 회사 관리자)
    FRIEND_REQUEST,             // 친구 요청
    ORDER_REQUEST,              // 발주 요청
    INQUIRY_CREATED,            // 문의 등록 (운영관리자에게)
    INQUIRY_ANSWERED,           // 문의 답변 (작성자에게)
    GENERAL                     // 일반 알림 (결과 알림 포함)
}
