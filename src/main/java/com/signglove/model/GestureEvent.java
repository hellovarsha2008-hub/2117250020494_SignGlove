package com.signglove.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class GestureEvent {

    private String version = "1.0";
    private String type = "GESTURE_EVENT";
    private String deviceId = "ESP32_GLOVE_01";
    private String source = "BACKEND_CLASSIFIER"; // BACKEND_CLASSIFIER or EDGE_AI
    private long timestamp = System.currentTimeMillis();
    private String gesture;
    private String displayLabel;
    private double confidence = 0.0;
    private boolean stable = false;

    public GestureEvent() {}

    public GestureEvent(String deviceId, String source, String gesture, String displayLabel, double confidence, boolean stable) {
        this.deviceId = deviceId;
        this.source = source;
        this.gesture = gesture;
        this.displayLabel = displayLabel;
        this.confidence = confidence;
        this.stable = stable;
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

    public String getGesture() { return gesture; }
    public void setGesture(String gesture) { this.gesture = gesture; }

    public String getDisplayLabel() { return displayLabel; }
    public void setDisplayLabel(String displayLabel) { this.displayLabel = displayLabel; }

    public double getConfidence() { return confidence; }
    public void setConfidence(double confidence) { this.confidence = confidence; }

    public boolean isStable() { return stable; }
    public void setStable(boolean stable) { this.stable = stable; }
}
