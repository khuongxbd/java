package com.example.shopp.config;

import com.example.shopp.handler.ChatWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Autowired
    private ChatWebSocketHandler chatWebSocketHandler;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Đăng ký cổng kết nối Socket công khai, cho phép mọi nguồn truy cập (setAllowedOrigins("*"))
        registry.addHandler(chatWebSocketHandler, "/chat-socket").setAllowedOrigins("*");
    }
}