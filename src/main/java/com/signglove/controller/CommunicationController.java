package com.signglove.controller;

import com.signglove.entity.User;
import com.signglove.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
public class CommunicationController {

    private final UserService userService;

    public CommunicationController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/communication")
    public String showCommunicationPage(Model model, Principal principal) {
        User user = userService.findByUsername(principal.getName()).orElseThrow();
        model.addAttribute("user", user);
        model.addAttribute("settings", user.getSettings());
        return "communication";
    }
}
