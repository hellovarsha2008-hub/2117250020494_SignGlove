package com.signglove.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class DeviceStatus {

    private String version = "1.0";
    private String type = "DEVICE_STATUS";
    private String deviceId = "ESP32_GLOVE_01";
    private String source = "SIMULATED"; // SIMULATED or HARDWARE
    private long timestamp = System.currentTimeMillis();
    private String status = "READY"; // DISCONNECTED, CONNECTED, READY, CALIBRATING
    private int batteryPercent = 100;
    private String mode = "SOFTWARE"; // SOFTWARE or EDGE_AI
    private long pingMs = 5;

    public DeviceStatus() {}

    public DeviceStatus(String deviceId, String source, String status, int batteryPercent, String mode) {
        this.deviceId = deviceId;
        this.source = source;
        this.status = status;
        this.batteryPercent = batteryPercent;
        this.mode = mode;
        this.timestamp = System.currentTimeMillis();
    }

    // Getters and Setters
    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getBatteryPercent() { return batteryPercent; }
    public void setBatteryPercent(int batteryPercent) { this.batteryPercent = batteryPercent; }

    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }

    public long getPingMs() { return pingMs; }
    public void setPingMs(long pingMs) { this.pingMs = pingMs; }
}
