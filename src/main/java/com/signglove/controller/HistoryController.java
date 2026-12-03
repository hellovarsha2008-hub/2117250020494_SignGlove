package com.signglove.controller;

import com.signglove.entity.TranslationHistory;
import com.signglove.entity.User;
import com.signglove.service.TranslationHistoryService;
import com.signglove.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;
import java.util.List;

@Controller
public class HistoryController {

    private final UserService userService;
    private final TranslationHistoryService historyService;

    public HistoryController(UserService userService, TranslationHistoryService historyService) {
        this.userService = userService;
        this.historyService = historyService;
    }

    @GetMapping("/history")
    public String showHistoryPage(
            @RequestParam(value = "query", required = false) String query,
            Model model,
            Principal principal) {
        User user = userService.findByUsername(principal.getName()).orElseThrow();
        List<TranslationHistory> historyList = historyService.searchTranslations(user, query);

        model.addAttribute("user", user);
        model.addAttribute("historyList", historyList);
        model.addAttribute("query", query != null ? query : "");
        model.addAttribute("totalCount", historyService.getTotalTranslationsCount(user));

        return "history";
    }

    @GetMapping("/history/delete/{id}")
    public String deleteHistoryEntry(@PathVariable Long id) {
        historyService.deleteTranslation(id);
        return "redirect:/history";
    }
}
