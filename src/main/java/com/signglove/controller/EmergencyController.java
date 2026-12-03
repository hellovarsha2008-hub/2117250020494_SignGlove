package com.signglove.controller;

import com.signglove.entity.User;
import com.signglove.model.GestureEvent;
import com.signglove.service.TranslationHistoryService;
import com.signglove.service.UserService;
import com.signglove.websocket.GloveWebSocketHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@Controller
public class EmergencyController {

    private final UserService userService;
    private final TranslationHistoryService historyService;
    private final GloveWebSocketHandler webSocketHandler;

    public EmergencyController(UserService userService,
                               TranslationHistoryService historyService,
                               GloveWebSocketHandler webSocketHandler) {
        this.userService = userService;
        this.historyService = historyService;
        this.webSocketHandler = webSocketHandler;
    }

    @GetMapping("/emergency")
    public String showEmergencyPage(Model model, Principal principal) {
        String username = (principal != null) ? principal.getName() : "user";
        User user = userService.findByUsername(username).orElseGet(() -> 
            userService.findByUsername("user").orElse(null)
        );
        model.addAttribute("user", user);
        return "emergency";
    }

    @PostMapping("/api/emergency/trigger")
    @ResponseBody
    public ResponseEntity<Map<String, String>> triggerEmergency(
            @RequestBody Map<String, String> payload,
            Principal principal) {
        String message = payload.getOrDefault("message", "EMERGENCY: Immediate assistance required!");
        String username = (principal != null) ? principal.getName() : "user";

        User user = userService.findByUsername(username).orElseGet(() ->
            userService.findByUsername("user").orElse(null)
        );

        if (user != null) {
            historyService.recordTranslation(user, message, "SENTENCE", 1.0, "SIMULATED", "EMERGENCY_OVERRIDE");
        }

        // Broadcast to all connected WebSocket clients (Live Translation, Dashboard, etc.)
        GestureEvent alertEvent = new GestureEvent(
                "EMERGENCY_SYSTEM",
                "EMERGENCY",
                "EMERGENCY_ALERT",
                message,
                1.0,
                true
        );
        webSocketHandler.broadcastGestureEvent(alertEvent);

        return ResponseEntity.ok(Map.of("status", "DISPATCHED", "message", message));
    }
}
