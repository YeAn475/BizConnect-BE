package com.springboot.bizconnect.domain.schedule.controller;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.schedule.dto.ScheduleRequestDto;
import com.springboot.bizconnect.domain.schedule.dto.ScheduleResponseDto;
import com.springboot.bizconnect.domain.schedule.service.ScheduleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/schedule")
@Tag(name = "Schedule", description = "회사 공유 캘린더 API")
public class ScheduleController {

    private final ScheduleService scheduleService;

    @GetMapping
    @Operation(summary = "기간 일정 조회", description = "우리 회사 일정 중 [from, to) 기간과 겹치는 일정. userNo를 주면 해당 사용자 일정만")
    public ResponseEntity<List<ScheduleResponseDto>> getList(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Long userNo
    ) {
        return ResponseEntity.ok(scheduleService.getList(userDetails, from, to, userNo));
    }

    @GetMapping("/{scheduleNo}")
    @Operation(summary = "일정 상세")
    public ResponseEntity<ScheduleResponseDto> getDetail(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long scheduleNo
    ) {
        return ResponseEntity.ok(scheduleService.getDetail(userDetails, scheduleNo));
    }

    @PostMapping
    @Operation(summary = "일정 등록")
    public ResponseEntity<ScheduleResponseDto> create(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody @Valid ScheduleRequestDto requestDto
    ) {
        return ResponseEntity.ok(scheduleService.create(userDetails, requestDto));
    }

    @PutMapping("/{scheduleNo}")
    @Operation(summary = "일정 수정", description = "작성자만 가능")
    public ResponseEntity<ScheduleResponseDto> update(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long scheduleNo,
            @RequestBody @Valid ScheduleRequestDto requestDto
    ) {
        return ResponseEntity.ok(scheduleService.update(userDetails, scheduleNo, requestDto));
    }

    @DeleteMapping("/{scheduleNo}")
    @Operation(summary = "일정 삭제", description = "작성자 또는 같은 회사 회사관리자 (soft delete)")
    public ResponseEntity<Map<String, String>> delete(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long scheduleNo
    ) {
        scheduleService.delete(userDetails, scheduleNo);
        return ResponseEntity.ok(Map.of("message", "일정이 삭제되었습니다."));
    }
}
