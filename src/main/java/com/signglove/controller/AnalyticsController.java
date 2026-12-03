package com.signglove.controller;

import com.signglove.ai.DecisionTreeClassifier;
import com.signglove.ai.ModelEvaluationService;
import com.signglove.dto.AnalyticsDto;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class AnalyticsController {

    private final ModelEvaluationService evaluationService;
    private final DecisionTreeClassifier decisionTree;

    public AnalyticsController(ModelEvaluationService evaluationService, DecisionTreeClassifier decisionTree) {
        this.evaluationService = evaluationService;
        this.decisionTree = decisionTree;
    }

    @GetMapping("/analytics")
    public String showAnalyticsPage(
            @RequestParam(value = "model", defaultValue = "DECISION_TREE") String modelType,
            Model model) {
        AnalyticsDto metrics = evaluationService.evaluateClassifier(modelType);
        model.addAttribute("metrics", metrics);
        model.addAttribute("selectedModel", modelType);
        return "analytics";
    }

    @GetMapping("/analytics/export-cpp")
    @ResponseBody
    public ResponseEntity<String> exportCppModelHeader() {
        String cppCode = decisionTree.exportToCppHeader();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"gesture_model.h\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(cppCode);
    }
}
