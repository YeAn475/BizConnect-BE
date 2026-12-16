package com.springboot.bizconnect.domain.inquiry.controller;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.inquiry.dto.InquiryAnswerRequestDto;
import com.springboot.bizconnect.domain.inquiry.dto.InquiryCategoryDto;
import com.springboot.bizconnect.domain.inquiry.dto.InquiryCreateRequestDto;
import com.springboot.bizconnect.domain.inquiry.dto.InquiryResponseDto;
import com.springboot.bizconnect.domain.inquiry.service.InquiryService;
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
@RequestMapping("/api/inquiry")
@Tag(name = "Inquiry", description = "문의 API (답변: 운영/개발관리자)")
public class InquiryController {

    private final InquiryService inquiryService;

    @GetMapping("/categories")
    @Operation(summary = "문의 유형 목록")
    public ResponseEntity<List<InquiryCategoryDto>> getCategories() {
        return ResponseEntity.ok(inquiryService.getCategories());
    }

    @GetMapping
    @Operation(summary = "문의 목록", description = "운영관리자는 전체, 그 외에는 우리 회사 문의. status: PENDING/ANSWERED/CLOSED")
    public ResponseEntity<List<InquiryResponseDto>> getList(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(inquiryService.getList(userDetails, status, page, size));
    }

    @GetMapping("/{inquiryNo}")
    @Operation(summary = "문의 상세 (답변 포함)")
    public ResponseEntity<InquiryResponseDto> getDetail(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long inquiryNo
    ) {
        return ResponseEntity.ok(inquiryService.getDetail(userDetails, inquiryNo));
    }

    @PostMapping
    @Operation(summary = "문의 등록", description = "등록 시 운영관리자에게 알림")
    public ResponseEntity<InquiryResponseDto> create(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody @Valid InquiryCreateRequestDto requestDto
    ) {
        return ResponseEntity.ok(inquiryService.create(userDetails, requestDto));
    }

    @PutMapping("/{inquiryNo}/answer")
    @Operation(summary = "문의 답변 (등록/수정)", description = "운영·개발관리자만 가능. 작성자에게 알림")
    public ResponseEntity<InquiryResponseDto> answer(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long inquiryNo,
            @RequestBody @Valid InquiryAnswerRequestDto requestDto
    ) {
        return ResponseEntity.ok(inquiryService.answer(userDetails, inquiryNo, requestDto.getAnswer()));
    }

    @PutMapping("/{inquiryNo}/close")
    @Operation(summary = "문의 종료", description = "작성자 또는 운영관리자")
    public ResponseEntity<InquiryResponseDto> close(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long inquiryNo
    ) {
        return ResponseEntity.ok(inquiryService.close(userDetails, inquiryNo));
    }

    @DeleteMapping("/{inquiryNo}")
    @Operation(summary = "문의 삭제", description = "작성자 본인, 답변 대기(PENDING) 상태일 때만")
    public ResponseEntity<Map<String, String>> delete(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long inquiryNo
    ) {
        inquiryService.delete(userDetails, inquiryNo);
        return ResponseEntity.ok(Map.of("message", "문의가 삭제되었습니다."));
    }
}
