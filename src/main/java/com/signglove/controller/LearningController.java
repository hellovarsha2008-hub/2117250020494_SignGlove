package com.signglove.controller;

import com.signglove.dto.PracticeSubmissionDto;
import com.signglove.entity.Gesture;
import com.signglove.entity.PracticeRecord;
import com.signglove.entity.User;
import com.signglove.service.LearningService;
import com.signglove.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Controller
public class LearningController {

    private final LearningService learningService;
    private final UserService userService;

    public LearningController(LearningService learningService, UserService userService) {
        this.learningService = learningService;
        this.userService = userService;
    }

    @GetMapping("/learning")
    public String showLearningPage(Model model, Principal principal) {
        User user = userService.findByUsername(principal.getName()).orElseThrow();
        List<Gesture> gestures = learningService.getLearningCatalogue();
        List<PracticeRecord> history = learningService.getUserPracticeHistory(user);
        long successfulCount = learningService.getSuccessfulPracticeCount(user);
        double avgScore = learningService.getAveragePracticeScore(user);

        model.addAttribute("user", user);
        model.addAttribute("gestures", gestures);
        model.addAttribute("practiceHistory", history);
        model.addAttribute("successfulCount", successfulCount);
        model.addAttribute("averageScore", Math.round(avgScore * 10.0) / 10.0);

        return "learning";
    }

    @PostMapping("/api/learning/practice")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> submitPractice(
            @RequestBody PracticeSubmissionDto dto,
            Principal principal) {
        User user = userService.findByUsername(principal.getName()).orElseThrow();
        PracticeRecord saved = learningService.recordPracticeAttempt(user, dto);

        return ResponseEntity.ok(Map.of(
                "status", "SUCCESS",
                "isSuccessful", saved.isSuccessful(),
                "score", saved.getScore(),
                "message", saved.isSuccessful() ? "Excellent! Gesture performed correctly." : "Close attempt! Adjust finger bend and try again."
        ));
    }
}
