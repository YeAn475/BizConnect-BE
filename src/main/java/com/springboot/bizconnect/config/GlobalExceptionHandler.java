package com.springboot.bizconnect.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.util.stream.Collectors;

/*
 * 서비스에서 던지는 RuntimeException 메시지를 { "message": "..." } 형태로 내려준다.
 * 이 핸들러가 없으면 예외가 /error 로 포워딩되면서 메시지가 사라지고(또는 403으로 바뀌고)
 * 프론트에서는 "요청 처리 중 오류가 발생했습니다." 같은 일반 메시지밖에 보여줄 수 없다.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // @Valid 검증 실패
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("\n"));
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }

    // 서비스 로직에서 던진 비즈니스 예외 (현재 프로젝트는 전부 RuntimeException 사용)
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, String>> handleRuntime(RuntimeException e) {
        log.warn("요청 처리 실패: {}", e.getMessage(), e);
        String message = e.getMessage() != null ? e.getMessage() : "요청 처리 중 오류가 발생했습니다.";
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("message", message));
    }
}
