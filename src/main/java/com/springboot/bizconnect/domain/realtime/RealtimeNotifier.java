package com.springboot.bizconnect.domain.realtime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/*
 * 실시간 푸시 전송기.
 * AFTER_COMMIT: DB 저장이 확정된 뒤에 보내야 클라이언트가 바로 다시 조회했을 때 데이터가 있음
 * fallbackExecution: 트랜잭션 밖에서 발행된 이벤트도 즉시 전송
 * 전송 실패는 본 요청에 영향을 주지 않도록 로그만 남김 (폴링이 안전망)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RealtimeNotifier {

    private final SimpMessageSendingOperations messagingTemplate;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handle(RealtimeEvent event) {
        for (String email : event.emails()) {
            if (email == null) continue;
            try {
                messagingTemplate.convertAndSendToUser(email, event.destination(), event.payload());
            } catch (Exception e) {
                log.warn("실시간 전송 실패 ({} → {}): {}", event.destination(), email, e.getMessage());
            }
        }
    }
}
