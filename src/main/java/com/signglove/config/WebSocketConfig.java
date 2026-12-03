package com.signglove.config;

import com.signglove.websocket.GloveWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final GloveWebSocketHandler gloveWebSocketHandler;

    public WebSocketConfig(GloveWebSocketHandler gloveWebSocketHandler) {
        this.gloveWebSocketHandler = gloveWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Raw WebSocket endpoint with cross-origin allowed for local development & ESP32 connections
        registry.addHandler(gloveWebSocketHandler, "/ws/sensors")
                .setAllowedOrigins("*");
    }
}
