package com.signglove.controller;

import com.signglove.ai.GestureRecognitionService;
import com.signglove.ai.StabilityFilter;
import com.signglove.dto.UserProfileDto;
import com.signglove.entity.User;
import com.signglove.entity.UserSettings;
import com.signglove.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.security.Principal;

@Controller
public class SettingsController {

    private final UserService userService;
    private final GestureRecognitionService recognitionService;
    private final StabilityFilter stabilityFilter;

    public SettingsController(
            UserService userService,
            GestureRecognitionService recognitionService,
            StabilityFilter stabilityFilter) {
        this.userService = userService;
        this.recognitionService = recognitionService;
        this.stabilityFilter = stabilityFilter;
    }

    @GetMapping("/settings")
    public String showSettingsPage(Model model, Principal principal) {
        User user = userService.findByUsername(principal.getName()).orElseThrow();
        UserSettings s = user.getSettings();

        UserProfileDto dto = new UserProfileDto();
        dto.setFullName(user.getFullName());
        dto.setEmail(user.getEmail());
        if (s != null) {
            dto.setLanguage(s.getLanguage());
            dto.setSpeechVoice(s.getSpeechVoice());
            dto.setSpeechPitch(s.getSpeechPitch());
            dto.setSpeechRate(s.getSpeechRate());
            dto.setRecognitionMode(s.getRecognitionMode());
            dto.setConfidenceThreshold(s.getConfidenceThreshold());
            dto.setDeviceId(s.getDeviceId());
            dto.setDeviceIp(s.getDeviceIp());
            dto.setDevicePort(s.getDevicePort());
            dto.setRecordDebugSensorData(s.isRecordDebugSensorData());
        }

        model.addAttribute("profile", dto);
        model.addAttribute("user", user);
        return "settings";
    }

    @PostMapping("/settings")
    public String updateSettings(
            @ModelAttribute("profile") UserProfileDto profileDto,
            Principal principal,
            Model model) {
        userService.updateProfileAndSettings(principal.getName(), profileDto);

        // Synchronize in-memory AI settings
        if (profileDto.getRecognitionMode() != null) {
            recognitionService.setRecognitionMode(profileDto.getRecognitionMode());
        }
        if (profileDto.getConfidenceThreshold() != null) {
            stabilityFilter.setMinConfidenceThreshold(profileDto.getConfidenceThreshold());
        }

        model.addAttribute("successMessage", "Preferences successfully updated!");
        return "redirect:/settings?saved=true";
    }
}
