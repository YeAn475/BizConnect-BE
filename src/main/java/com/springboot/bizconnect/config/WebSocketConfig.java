package com.springboot.bizconnect.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final WebSocketAuthChannelInterceptor webSocketAuthChannelInterceptor;

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // 클라이언트 → 서버 메시지 prefix
        registry.setApplicationDestinationPrefixes("/app");
        // 서버 → 클라이언트 브로드캐스트 prefix
        // /topic : 채팅방 브로드캐스트, /queue : 특정 사용자 전용(convertAndSendToUser → /user/queue/** 로 변환됨)
        // "/user"는 브로커 prefix가 아니라 아래 user destination prefix 이므로 여기 넣으면 안 됨.
        // (기존 설정은 /queue가 빠져 있어서 /user/queue/errors 로 보내는 에러 메시지가 전달되지 않았음)
        registry.enableSimpleBroker("/topic", "/queue");
        // 특정 사용자에게 메시지 전송할 때 prefix
        registry.setUserDestinationPrefix("/user");
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(webSocketAuthChannelInterceptor);
    }
}
