package com.example.shopp.config;

import com.example.shopp.socket.ChatHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Đường dẫn để client kết nối: ws://localhost:8080/chat
        registry.addHandler(new ChatHandler(), "/chat").setAllowedOrigins("*");
    }
}