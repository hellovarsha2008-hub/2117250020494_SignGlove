package com.signglove.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.signglove.ai.GestureRecognitionService;
import com.signglove.model.DeviceStatus;
import com.signglove.model.GestureEvent;
import com.signglove.model.SensorFrame;
import com.signglove.sensor.ESP32SensorDataSource;
import com.signglove.sensor.SimulatedSensorDataSource;
import com.signglove.service.DeviceMonitoringService;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Raw WebSocket Handler for SignGlove.
 *
 * Facilitates bidirectional, low-latency streaming between:
 * 1. Virtual Glove Simulator (sending simulated SENSOR_FRAME JSON)
 * 2. ESP32 Hardware Glove (sending raw SENSOR_FRAME or Edge AI GESTURE_EVENT)
 * 3. Browser UI clients (receiving live GESTURE_EVENT and DEVICE_STATUS broadcasts)
 */
@Component
public class GloveWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(GloveWebSocketHandler.class);

    private final ObjectMapper objectMapper;
    private final SimulatedSensorDataSource simulatedSource;
    private final ESP32SensorDataSource esp32Source;
    private final GestureRecognitionService recognitionService;
    private final DeviceMonitoringService monitoringService;

    // Active WebSocket sessions across browser tabs & devices
    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();

    public GloveWebSocketHandler(
            ObjectMapper objectMapper,
            SimulatedSensorDataSource simulatedSource,
            ESP32SensorDataSource esp32Source,
            GestureRecognitionService recognitionService,
            DeviceMonitoringService monitoringService) {
        this.objectMapper = objectMapper;
        this.simulatedSource = simulatedSource;
        this.esp32Source = esp32Source;
        this.recognitionService = recognitionService;
        this.monitoringService = monitoringService;
    }

    @PostConstruct
    public void registerRecognitionBroadcaster() {
        // Whenever a gesture event is produced by the AI pipeline, broadcast to all UI views
        recognitionService.addEventListener(this::broadcastGestureEvent);
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.add(session);
        log.info("WebSocket client connected: session id={}", session.getId());

        // Send current device status to the newly connected client
        try {
            DeviceStatus status = monitoringService.getOverallStatus();
            String json = objectMapper.writeValueAsString(status);
            session.sendMessage(new TextMessage(json));
        } catch (Exception e) {
            log.error("Error sending initial device status: {}", e.getMessage());
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        String payload = message.getPayload();
        try {
            JsonNode root = objectMapper.readTree(payload);
            String type = root.path("type").asText("");

            switch (type) {
                case "SENSOR_FRAME" -> {
                    SensorFrame frame = objectMapper.treeToValue(root, SensorFrame.class);
                    if ("HARDWARE".equalsIgnoreCase(frame.getSource())) {
                        esp32Source.pushHardwareFrame(frame);
                    } else {
                        simulatedSource.pushFrame(frame);
                    }
                }
                case "GESTURE_EVENT" -> {
                    // Edge AI direct recognition from ESP32
                    GestureEvent event = objectMapper.treeToValue(root, GestureEvent.class);
                    recognitionService.processEdgeAiGesture(event);
                }
                case "DEVICE_STATUS" -> {
                    int battery = root.path("batteryPercent").asInt(100);
                    monitoringService.updateTelemetry(battery, 5);
                    if ("HARDWARE".equalsIgnoreCase(root.path("source").asText())) {
                        esp32Source.markHeartbeat();
                    }
                }
                case "PING" -> {
                    session.sendMessage(new TextMessage("{\"type\":\"PONG\",\"timestamp\":" + System.currentTimeMillis() + "}"));
                }
                default -> log.debug("Received unhandled WebSocket payload type: {}", type);
            }
        } catch (Exception e) {
            log.error("Failed to parse incoming WebSocket message: {}", e.getMessage());
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("WebSocket transport error for session {}: {}", session.getId(), exception.getMessage());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session);
        log.info("WebSocket client disconnected: session id={}, status={}", session.getId(), status);
    }

    /**
     * Broadcasts recognized gestures to all connected browser clients.
     */
    public void broadcastGestureEvent(GestureEvent event) {
        if (sessions.isEmpty()) return;

        try {
            String json = objectMapper.writeValueAsString(event);
            TextMessage message = new TextMessage(json);

            for (WebSocketSession s : sessions) {
                if (s.isOpen()) {
                    try {
                        s.sendMessage(message);
                    } catch (IOException e) {
                        log.warn("Failed to send WebSocket message to {}: {}", s.getId(), e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            log.error("Error serializing GestureEvent for broadcast: {}", e.getMessage());
        }
    }
}
