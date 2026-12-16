package com.springboot.bizconnect.domain.alarm.dto.list;

import com.springboot.bizconnect.enums.AlarmType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Setter
@Getter
@Builder
@AllArgsConstructor
public class AlarmListResponseDto {
    private Long alarmNo;
    private String title;
    private String content;
    // 프론트에서 알람 종류별 버튼(회사 승인/거절, 친구 수락/거절)을 띄우기 위해 필요
    private AlarmType alarmType;
    // 친구 요청이면 friendRequestNo, 회사 등록 요청이면 companyRequestNo
    private Long referenceNo;
    // Boolean(래퍼)이어야 JSON 키가 "isRead"로 유지됨 (boolean이면 "read"로 바뀜)
    private Boolean isRead;
    private LocalDateTime createdAt;
}
