package com.signglove.service;

import com.signglove.model.DeviceStatus;
import com.signglove.sensor.ESP32SensorDataSource;
import com.signglove.sensor.SimulatedSensorDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class DeviceMonitoringService {

    private final SimulatedSensorDataSource simulatedSource;
    private final ESP32SensorDataSource esp32Source;

    @Value("${signglove.recognition.mode:SOFTWARE}")
    private String recognitionMode;

    private volatile int batteryPercent = 95;
    private volatile long pingMs = 8;
    private volatile String esp32FirmwareVersion = "v1.0.0-ESP32-STABLE";

    public DeviceMonitoringService(SimulatedSensorDataSource simulatedSource,
                                   ESP32SensorDataSource esp32Source) {
        this.simulatedSource = simulatedSource;
        this.esp32Source = esp32Source;
    }

    public DeviceStatus getOverallStatus() {
        boolean hardwareConnected = esp32Source.isConnected();
        boolean simulatorConnected = simulatedSource.isConnected();

        String activeSource = hardwareConnected ? "HARDWARE" : (simulatorConnected ? "SIMULATED" : "NONE");
        String status = (hardwareConnected || simulatorConnected) ? "CONNECTED" : "DISCONNECTED";
        String deviceId = hardwareConnected ? esp32Source.getDeviceId() : simulatedSource.getDeviceId();

        DeviceStatus ds = new DeviceStatus(deviceId, activeSource, status, batteryPercent, recognitionMode);
        ds.setPingMs(hardwareConnected ? pingMs : 2);
        return ds;
    }

    public Map<String, Object> getDiagnostics() {
        Map<String, Object> diag = new LinkedHashMap<>();
        DeviceStatus status = getOverallStatus();

        diag.put("deviceId", status.getDeviceId());
        diag.put("connectionStatus", status.getStatus());
        diag.put("activeInputSource", status.getSource());
        diag.put("recognitionMode", recognitionMode);
        diag.put("batteryPercent", status.getBatteryPercent());
        diag.put("pingLatencyMs", status.getPingMs());
        diag.put("firmwareVersion", esp32FirmwareVersion);

        // Hardware pin mapping telemetry (for ESP32 verification)
        Map<String, String> pinMap = new LinkedHashMap<>();
        pinMap.put("Flex Thumb", "ADC1 (GPIO 36 - SENSOR_VP)");
        pinMap.put("Flex Index", "ADC1 (GPIO 39 - SENSOR_VN)");
        pinMap.put("Flex Middle", "ADC1 (GPIO 34)");
        pinMap.put("Flex Ring", "ADC1 (GPIO 35)");
        pinMap.put("Flex Little", "ADC1 (GPIO 32)");
        pinMap.put("MPU6050 I2C SDA", "GPIO 21 (3.3V)");
        pinMap.put("MPU6050 I2C SCL", "GPIO 22 (3.3V)");
        diag.put("pinConfiguration", pinMap);

        return diag;
    }

    public void updateTelemetry(int battery, long ping) {
        this.batteryPercent = battery;
        this.pingMs = ping;
    }
}
