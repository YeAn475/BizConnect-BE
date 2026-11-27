package com.springboot.bizconnect.domain.schedule.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@NoArgsConstructor
public class ScheduleRequestDto {
    @NotBlank(message = "제목을 입력해주세요.")
    @Size(max = 255, message = "제목은 255자 이하로 입력해주세요.")
    private String title;

    private String content;

    // "2026-11-27T09:00" 또는 "2026-11-27T09:00:00" 형식
    @NotNull(message = "시작 일시를 입력해주세요.")
    private LocalDateTime startedAt;

    @NotNull(message = "종료 일시를 입력해주세요.")
    private LocalDateTime endedAt;
}
