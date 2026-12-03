package com.signglove.controller;

import com.signglove.dto.SentenceRequest;
import com.signglove.entity.User;
import com.signglove.model.DeviceStatus;
import com.signglove.service.DeviceMonitoringService;
import com.signglove.service.SentenceBuilderService;
import com.signglove.service.TranslationHistoryService;
import com.signglove.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@Controller
public class TranslationController {

    private final UserService userService;
    private final TranslationHistoryService historyService;
    private final SentenceBuilderService sentenceService;
    private final DeviceMonitoringService deviceService;

    public TranslationController(
            UserService userService,
            TranslationHistoryService historyService,
            SentenceBuilderService sentenceService,
            DeviceMonitoringService deviceService) {
        this.userService = userService;
        this.historyService = historyService;
        this.sentenceService = sentenceService;
        this.deviceService = deviceService;
    }

    @GetMapping("/translate")
    public String showTranslationPage(Model model, Principal principal) {
        User user = userService.findByUsername(principal.getName()).orElseThrow();
        DeviceStatus status = deviceService.getOverallStatus();

        model.addAttribute("user", user);
        model.addAttribute("deviceStatus", status);
        model.addAttribute("currentSentence", sentenceService.getCurrentSentence(user.getUsername()));

        return "translate";
    }

    @PostMapping("/api/translation/sentence/add")
    @ResponseBody
    public ResponseEntity<Map<String, String>> addWord(
            @RequestBody Map<String, String> payload,
            Principal principal) {
        String word = payload.get("word");
        String updatedSentence = sentenceService.addWord(principal.getName(), word);
        return ResponseEntity.ok(Map.of("sentence", updatedSentence));
    }

    @PostMapping("/api/translation/sentence/backspace")
    @ResponseBody
    public ResponseEntity<Map<String, String>> backspaceWord(Principal principal) {
        String updatedSentence = sentenceService.removeLastWord(principal.getName());
        return ResponseEntity.ok(Map.of("sentence", updatedSentence));
    }

    @PostMapping("/api/translation/sentence/clear")
    @ResponseBody
    public ResponseEntity<Map<String, String>> clearSentence(Principal principal) {
        sentenceService.clear(principal.getName());
        return ResponseEntity.ok(Map.of("sentence", ""));
    }

    @PostMapping("/api/translation/sentence/save")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> saveSentence(
            @RequestBody SentenceRequest request,
            Principal principal) {
        User user = userService.findByUsername(principal.getName()).orElseThrow();
        if (request.getSentence() != null && !request.getSentence().isBlank()) {
            historyService.recordTranslation(
                    user,
                    request.getSentence().trim(),
                    "SENTENCE",
                    request.getAverageConfidence(),
                    request.getInputSource(),
                    user.getSettings() != null ? user.getSettings().getRecognitionMode() : "SOFTWARE"
            );
            // Clear builder buffer after successful save
            sentenceService.clear(user.getUsername());
        }
        return ResponseEntity.ok(Map.of("status", "SUCCESS", "message", "Sentence saved to history."));
    }
}
