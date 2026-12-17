package com.neighbus.config;

import java.security.Principal;
import java.util.Map;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;

import com.neighbus.account.AccountDTO;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws-stomp")
        .setHandshakeHandler(new DefaultHandshakeHandler() {
            // 폼/구글 로그인 모두 Principal 이름을 users.id로 통일 → convertAndSendToUser(receiverId)와 일치
            @Override
            protected Principal determineUser(ServerHttpRequest request, WebSocketHandler wsHandler, Map<String, Object> attributes) {
                Principal p = request.getPrincipal();
                if (p instanceof Authentication auth && auth.getPrincipal() instanceof AccountDTO account) {
                    String id = String.valueOf(account.getId());
                    return () -> id;
                }
                return p;
            }
        })
        .setAllowedOriginPatterns("*")
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // [1] 구독(수신) 접두사 (공개 토픽)
        registry.enableSimpleBroker("/sub", "/queue"); // /queue: 개인 알림(/user/queue/notifications)이 실제로 브로커에 도달하려면 필요
        
        // [2] ✨ 개인 사용자별 큐 접두사 설정 (알림 핵심)
        registry.setUserDestinationPrefix("/user"); 

        // [3] 발행(송신) 접두사
        registry.setApplicationDestinationPrefixes("/pub");
    }
}