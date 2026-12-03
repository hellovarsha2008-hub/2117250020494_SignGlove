package com.signglove.controller;

import com.signglove.entity.TranslationHistory;
import com.signglove.entity.User;
import com.signglove.model.DeviceStatus;
import com.signglove.service.DeviceMonitoringService;
import com.signglove.service.GestureService;
import com.signglove.service.TranslationHistoryService;
import com.signglove.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;
import java.util.List;

@Controller
public class DashboardController {

    private final UserService userService;
    private final TranslationHistoryService historyService;
    private final GestureService gestureService;
    private final DeviceMonitoringService deviceService;

    public DashboardController(
            UserService userService,
            TranslationHistoryService historyService,
            GestureService gestureService,
            DeviceMonitoringService deviceService) {
        this.userService = userService;
        this.historyService = historyService;
        this.gestureService = gestureService;
        this.deviceService = deviceService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model, Principal principal) {
        User user = userService.findByUsername(principal.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found."));

        long totalTranslations = historyService.getTotalTranslationsCount(user);
        long todayTranslations = historyService.getTodayTranslationsCount(user);
        long activeGestures = gestureService.getAllActiveGestures().size();
        List<TranslationHistory> recentTranslations = historyService.getRecentTranslations(user, 5);
        DeviceStatus deviceStatus = deviceService.getOverallStatus();

        model.addAttribute("user", user);
        model.addAttribute("totalTranslations", totalTranslations);
        model.addAttribute("todayTranslations", todayTranslations);
        model.addAttribute("activeGestures", activeGestures);
        model.addAttribute("recentTranslations", recentTranslations);
        model.addAttribute("deviceStatus", deviceStatus);

        return "dashboard";
    }
}
