package com.signglove.controller;

import com.signglove.entity.Gesture;
import com.signglove.entity.User;
import com.signglove.repository.UserRepository;
import com.signglove.service.GestureService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserRepository userRepository;
    private final GestureService gestureService;

    public AdminController(UserRepository userRepository, GestureService gestureService) {
        this.userRepository = userRepository;
        this.gestureService = gestureService;
    }

    @GetMapping
    public String showAdminDashboard(Model model) {
        List<User> users = userRepository.findAll();
        List<Gesture> gestures = gestureService.getAllGestures();

        model.addAttribute("users", users);
        model.addAttribute("gestures", gestures);
        model.addAttribute("totalUsers", users.size());
        model.addAttribute("totalGestures", gestures.size());
        model.addAttribute("newGesture", new Gesture());

        return "admin";
    }

    @PostMapping("/gestures/add")
    public String addGesture(@ModelAttribute("newGesture") Gesture gesture) {
        gesture.setActive(true);
        gestureService.saveGesture(gesture);
        return "redirect:/admin?gestureAdded=true";
    }

    @GetMapping("/gestures/toggle/{id}")
    public String toggleGesture(@PathVariable Long id) {
        gestureService.toggleGestureStatus(id);
        return "redirect:/admin";
    }

    @GetMapping("/gestures/delete/{id}")
    public String deleteGesture(@PathVariable Long id) {
        gestureService.deleteGesture(id);
        return "redirect:/admin";
    }
}
