package com.signglove.controller;

import com.signglove.model.DeviceStatus;
import com.signglove.service.DeviceMonitoringService;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Map;

@Controller
public class DeviceController {

    private final DeviceMonitoringService deviceService;

    public DeviceController(DeviceMonitoringService deviceService) {
        this.deviceService = deviceService;
    }

    @GetMapping("/device")
    public String showDevicePage(Model model) {
        DeviceStatus status = deviceService.getOverallStatus();
        Map<String, Object> diagnostics = deviceService.getDiagnostics();

        model.addAttribute("status", status);
        model.addAttribute("diagnostics", diagnostics);
        return "device";
    }

    @GetMapping("/api/device/status")
    @ResponseBody
    public ResponseEntity<DeviceStatus> getDeviceStatusJson() {
        return ResponseEntity.ok(deviceService.getOverallStatus());
    }
}
