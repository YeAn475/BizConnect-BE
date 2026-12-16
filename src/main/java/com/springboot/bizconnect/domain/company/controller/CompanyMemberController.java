package com.springboot.bizconnect.domain.company.controller;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.company.dto.join.CompanyJoinRequestResponseDto;
import com.springboot.bizconnect.domain.company.dto.member.CompanyMemberResponseDto;
import com.springboot.bizconnect.domain.company.service.CompanyMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@Tag(name = "CompanyMember", description = "회사 가입 요청 · 구성원 · 비밀번호 초기화 API")
public class CompanyMemberController {

    private final CompanyMemberService companyMemberService;

    // ==================== 회사 가입 요청 ====================

    @PostMapping("/api/company/{companyNo}/join")
    @Operation(summary = "회사 가입 요청", description = "해당 회사의 관리 권한자(2·3·4)에게 알림")
    public ResponseEntity<CompanyJoinRequestResponseDto> requestJoin(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long companyNo
    ) {
        return ResponseEntity.ok(companyMemberService.requestJoin(userDetails, companyNo));
    }

    @GetMapping("/api/company/join-requests")
    @Operation(summary = "우리 회사로 온 대기 중 가입 요청", description = "회사 관리 권한자(2·3·4)")
    public ResponseEntity<List<CompanyJoinRequestResponseDto>> getPendingJoinRequests(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(companyMemberService.getPendingJoinRequests(userDetails));
    }

    @GetMapping("/api/company/join-requests/me")
    @Operation(summary = "내 가입 요청 목록")
    public ResponseEntity<List<CompanyJoinRequestResponseDto>> getMyJoinRequests(
            @AuthenticationPrincipal CustomUserDetails userDetails
    ) {
        return ResponseEntity.ok(companyMemberService.getMyJoinRequests(userDetails));
    }

    @PutMapping("/api/company/join-requests/{requestNo}/approve")
    @Operation(summary = "가입 승인", description = "요청자의 소속 회사가 변경되고 알림 전송")
    public ResponseEntity<CompanyJoinRequestResponseDto> approveJoin(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long requestNo
    ) {
        return ResponseEntity.ok(companyMemberService.approveJoin(userDetails, requestNo));
    }

    @PutMapping("/api/company/join-requests/{requestNo}/reject")
    @Operation(summary = "가입 거절")
    public ResponseEntity<CompanyJoinRequestResponseDto> rejectJoin(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long requestNo
    ) {
        return ResponseEntity.ok(companyMemberService.rejectJoin(userDetails, requestNo));
    }

    @DeleteMapping("/api/company/join-requests/{requestNo}")
    @Operation(summary = "가입 요청 취소", description = "본인, 대기 중일 때만")
    public ResponseEntity<Map<String, String>> cancelJoin(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long requestNo
    ) {
        companyMemberService.cancelJoin(userDetails, requestNo);
        return ResponseEntity.ok(Map.of("message", "가입 요청을 취소했습니다."));
    }

    // ==================== 구성원 / 비밀번호 초기화 ====================

    @GetMapping("/api/company/members")
    @Operation(summary = "회사 구성원 목록", description = "기본: 우리 회사. companyNo 지정은 운영·개발관리자만")
    public ResponseEntity<List<CompanyMemberResponseDto>> getMembers(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(required = false) Long companyNo
    ) {
        return ResponseEntity.ok(companyMemberService.getMembers(userDetails, companyNo));
    }

    @PutMapping("/api/user/{userNo}/password/reset")
    @Operation(summary = "비밀번호 초기화 (관리자)",
            description = "회사관리자(같은 회사) 또는 운영·개발관리자가 임시 비밀번호를 발급합니다. 응답의 임시 비밀번호는 다시 조회할 수 없습니다.")
    public ResponseEntity<Map<String, String>> resetPassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long userNo
    ) {
        String tempPassword = companyMemberService.resetPassword(userDetails, userNo);
        return ResponseEntity.ok(Map.of(
                "tempPassword", tempPassword,
                "message", "임시 비밀번호가 발급되었습니다. 사용자에게 전달해주세요."
        ));
    }
}
