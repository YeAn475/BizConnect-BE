package com.springboot.bizconnect.domain.realtime;

import java.util.Collection;

/**
 * 특정 사용자들에게 STOMP로 보낼 실시간 이벤트.
 * 서비스에서 ApplicationEventPublisher로 발행하면, 트랜잭션 커밋 후 RealtimeNotifier가 전송한다.
 *
 * @param emails      받는 사람 (STOMP Principal 이름 = 이메일)
 * @param destination 사용자 큐 이름 (예: "/queue/alarms" → 클라이언트는 "/user/queue/alarms" 구독)
 * @param payload     JSON으로 변환될 내용
 */
public record RealtimeEvent(Collection<String> emails, String destination, Object payload) {

    public static final String ALARMS = "/queue/alarms";
    public static final String CHAT = "/queue/chat";
}
