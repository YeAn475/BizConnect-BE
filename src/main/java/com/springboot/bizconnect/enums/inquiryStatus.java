package com.springboot.bizconnect.enums;

// DB enum('PENDING','ANSWERED','CLOSED')과 일치해야 함 (기존 ACTIVE/INACTIVE/SUSPENDED는 DB와 달라 저장·조회 불가였음)
public enum inquiryStatus {
    PENDING,   // 답변 대기
    ANSWERED,  // 답변 완료
    CLOSED     // 종료
}
