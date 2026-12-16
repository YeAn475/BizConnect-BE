package com.springboot.bizconnect.domain.chat.controller;

import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.chat.dto.send.SendMessageRequestDto;
import com.springboot.bizconnect.domain.chat.dto.send.SendMessageResponseDto;
import com.springboot.bizconnect.domain.chat.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Controller;

import java.security.Principal;

@Slf4j
@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {

    private final ChatService chatService;
    private final SimpMessageSendingOperations messagingTemplate;

    /*
     * ────────────────────────────────────────────────────────
     * WebSocket 연결 방법 (STOMP)
     * ────────────────────────────────────────────────────────
     * 1. 연결 엔드포인트
     *    - SockJS: http://localhost:8301/ws
     *    - 순수 WebSocket: ws://localhost:8301/ws/websocket
     *
     * 2. CONNECT 헤더
     *    Authorization: Bearer {accessToken}
     *
     * 3. 메시지 전송 (클라이언트 → 서버)
     *    destination: /app/chat.send
     *    body: {"chatroomNo": 1, "content": "안녕하세요"}
     *
     * 4. 메시지 수신 구독 (서버 → 클라이언트)
     *    SUBSCRIBE /topic/chatroom/{chatroomNo}
     *
     * 5. 에러 수신 구독
     *    SUBSCRIBE /user/queue/errors
     * ────────────────────────────────────────────────────────
     */
    // spring-security-messaging(STOMP용 @AuthenticationPrincipal 리졸버)이 의존성에 없어서
    // @AuthenticationPrincipal은 여기서 항상 null로 resolve된다. Principal로 직접 꺼내온다.
    @MessageMapping("/chat.send")
    public void sendMessage(
            @Payload SendMessageRequestDto requestDto,
            Principal principal
    ) {
        try {
            CustomUserDetails userDetails = (CustomUserDetails) ((UsernamePasswordAuthenticationToken) principal).getPrincipal();
            SendMessageResponseDto response = chatService.sendMessage(userDetails, requestDto);
            messagingTemplate.convertAndSend(
                    "/topic/chatroom/" + requestDto.getChatroomNo(),
                    response
            );
            // 다른 참여자들에게 "새 메시지" 신호 → 보고 있지 않은 방의 안 읽음 배지·목록 즉시 갱신
            java.util.Map<String, Object> signal = java.util.Map.of(
                    "type", "MESSAGE",
                    "chatroomNo", response.getChatroomNo(),
                    "messageNo", response.getMessageNo());
            for (String email : chatService.getMemberEmails(requestDto.getChatroomNo(), principal.getName())) {
                messagingTemplate.convertAndSendToUser(email, "/queue/chat", signal);
            }
        } catch (Exception e) {
            log.error("메시지 전송 실패: {}", e.getMessage());
            messagingTemplate.convertAndSendToUser(
                    principal.getName(),
                    "/queue/errors",
                    e.getMessage()
            );
        }
    }
}
