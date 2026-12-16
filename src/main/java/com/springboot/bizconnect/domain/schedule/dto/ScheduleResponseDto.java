package com.springboot.bizconnect.domain.schedule.dto;

import com.springboot.bizconnect.entity.Schedule;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ScheduleResponseDto {
    private Long scheduleNo;
    private Long userNo;
    private String author;
    private String title;
    private String content;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    // 내가 작성한 일정인지 (수정/삭제 버튼 표시용). Boolean이라 JSON 키가 "isMine"
    private Boolean isMine;

    public static ScheduleResponseDto of(Schedule schedule, Long myUserNo) {
        return ScheduleResponseDto.builder()
                .scheduleNo(schedule.getScheduleNo())
                .userNo(schedule.getUser().getUserNo())
                .author(schedule.getUser().getName())
                .title(schedule.getTitle())
                .content(schedule.getContent())
                .startedAt(schedule.getStartedAt())
                .endedAt(schedule.getEndedAt())
                .createdAt(schedule.getCreatedAt())
                .updatedAt(schedule.getUpdatedAt())
                .isMine(schedule.getUser().getUserNo().equals(myUserNo))
                .build();
    }
}
