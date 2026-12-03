package com.signglove.controller;

import com.signglove.entity.Gesture;
import com.signglove.service.GestureService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;
import java.util.List;

@Controller
public class SimulatorController {

    private final GestureService gestureService;

    public SimulatorController(GestureService gestureService) {
        this.gestureService = gestureService;
    }

    @GetMapping("/simulator")
    public String showSimulatorPage(Model model, Principal principal) {
        List<Gesture> gestures = gestureService.getAllActiveGestures();
        model.addAttribute("gestures", gestures);
        model.addAttribute("username", principal != null ? principal.getName() : "Guest");
        return "simulator";
    }
}
