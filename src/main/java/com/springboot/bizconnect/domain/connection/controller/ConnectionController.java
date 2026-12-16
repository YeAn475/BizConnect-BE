package com.springboot.bizconnect.domain.connection.controller;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.connection.dto.ConnectionRequestDto;
import com.springboot.bizconnect.domain.connection.dto.ConnectionResponseDto;
import com.springboot.bizconnect.domain.connection.service.ConnectionService;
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
@RequestMapping("/api/connection")
@Tag(name = "Connection", description = "거래처 연결 API (구매사 요청 → 공급사 수락)")
public class ConnectionController {

    private final ConnectionService connectionService;

    @PostMapping
    @Operation(summary = "거래 요청 (구매사 → 공급사)", description = "회사 관리 권한자(2·3·4). 공급사 관리자에게 알림")
    public ResponseEntity<ConnectionResponseDto> request(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody @Valid ConnectionRequestDto requestDto
    ) {
        return ResponseEntity.ok(connectionService.request(userDetails, requestDto.getSupplierCompanyNo()));
    }

    @GetMapping("/received")
    @Operation(summary = "받은 거래 요청·거래 중인 구매사 (공급사 입장)")
    public ResponseEntity<List<ConnectionResponseDto>> getReceived(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(connectionService.getReceived(userDetails));
    }

    @GetMapping("/sent")
    @Operation(summary = "보낸 거래 요청·거래 중인 공급사 (구매사 입장)")
    public ResponseEntity<List<ConnectionResponseDto>> getSent(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(connectionService.getSent(userDetails));
    }

    @PutMapping("/{connectionNo}/approve")
    @Operation(summary = "거래 요청 수락", description = "공급사 관리 권한자. 수락 후 상품 배정 가능")
    public ResponseEntity<ConnectionResponseDto> approve(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long connectionNo
    ) {
        return ResponseEntity.ok(connectionService.approve(userDetails, connectionNo));
    }

    @PutMapping("/{connectionNo}/reject")
    @Operation(summary = "거래 요청 거절")
    public ResponseEntity<ConnectionResponseDto> reject(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long connectionNo
    ) {
        return ResponseEntity.ok(connectionService.reject(userDetails, connectionNo));
    }

    @DeleteMapping("/{connectionNo}")
    @Operation(summary = "거래 요청 취소", description = "구매사, 대기 중일 때만")
    public ResponseEntity<Map<String, String>> cancel(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @PathVariable Long connectionNo
    ) {
        connectionService.cancel(userDetails, connectionNo);
        return ResponseEntity.ok(Map.of("message", "거래 요청을 취소했습니다."));
    }
}
