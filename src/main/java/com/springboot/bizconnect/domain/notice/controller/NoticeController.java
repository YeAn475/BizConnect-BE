package com.springboot.bizconnect.domain.notice.controller;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.notice.dto.NoticeRequestDto;
import com.springboot.bizconnect.domain.notice.dto.NoticeResponseDto;
import com.springboot.bizconnect.domain.notice.service.NoticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/notice")
@Tag(name = "Notice", description = "공지사항 API (작성·수정·삭제: 운영/개발관리자)")
public class NoticeController {

    private final NoticeService noticeService;

    @GetMapping
    @Operation(summary = "공지 목록", description = "최신순, 삭제된 공지 제외")
    public ResponseEntity<List<NoticeResponseDto>> getList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(noticeService.getList(page, size));
    }

    @GetMapping("/{noticeNo}")
    @Operation(summary = "공지 상세", description = "조회 시 조회수가 1 증가합니다.")
    public ResponseEntity<NoticeResponseDto> getDetail(@PathVariable Long noticeNo) {
        return ResponseEntity.ok(noticeService.getDetail(noticeNo));
    }

    @PostMapping
    @Operation(summary = "공지 작성", description = "운영·개발관리자만 가능")
    public ResponseEntity<NoticeResponseDto> create(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody @Valid NoticeRequestDto requestDto
    ) {
        return ResponseEntity.ok(noticeService.create(userDetails, requestDto));
    }

    @PutMapping("/{noticeNo}")
    @Operation(summary = "공지 수정", description = "운영·개발관리자만 가능")
    public ResponseEntity<NoticeResponseDto> update(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long noticeNo,
            @RequestBody @Valid NoticeRequestDto requestDto
    ) {
        return ResponseEntity.ok(noticeService.update(userDetails, noticeNo, requestDto));
    }

    @DeleteMapping("/{noticeNo}")
    @Operation(summary = "공지 삭제", description = "운영·개발관리자만 가능 (soft delete)")
    public ResponseEntity<Map<String, String>> delete(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long noticeNo
    ) {
        noticeService.delete(userDetails, noticeNo);
        return ResponseEntity.ok(Map.of("message", "공지사항이 삭제되었습니다."));
    }
}
