package com.signglove.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_settings")
public class UserSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false, length = 10)
    private String language = "en-US";

    @Column(name = "speech_voice", length = 50)
    private String speechVoice = "default";

    @Column(name = "speech_pitch")
    private Double speechPitch = 1.0;

    @Column(name = "speech_rate")
    private Double speechRate = 1.0;

    @Column(name = "recognition_mode", nullable = false, length = 20)
    private String recognitionMode = "SOFTWARE"; // SOFTWARE or EDGE_AI

    @Column(name = "confidence_threshold")
    private Double confidenceThreshold = 0.75;

    @Column(name = "device_id", length = 50)
    private String deviceId = "ESP32_GLOVE_01";

    @Column(name = "device_ip", length = 50)
    private String deviceIp = "192.168.1.100";

    @Column(name = "device_port")
    private Integer devicePort = 8080;

    @Column(name = "record_debug_sensor_data", nullable = false)
    private boolean recordDebugSensorData = false;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    public UserSettings() {}

    public UserSettings(User user) {
        this.user = user;
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getSpeechVoice() { return speechVoice; }
    public void setSpeechVoice(String speechVoice) { this.speechVoice = speechVoice; }

    public Double getSpeechPitch() { return speechPitch; }
    public void setSpeechPitch(Double speechPitch) { this.speechPitch = speechPitch; }

    public Double getSpeechRate() { return speechRate; }
    public void setSpeechRate(Double speechRate) { this.speechRate = speechRate; }

    public String getRecognitionMode() { return recognitionMode; }
    public void setRecognitionMode(String recognitionMode) { this.recognitionMode = recognitionMode; }

    public Double getConfidenceThreshold() { return confidenceThreshold; }
    public void setConfidenceThreshold(Double confidenceThreshold) { this.confidenceThreshold = confidenceThreshold; }

    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    public String getDeviceIp() { return deviceIp; }
    public void setDeviceIp(String deviceIp) { this.deviceIp = deviceIp; }

    public Integer getDevicePort() { return devicePort; }
    public void setDevicePort(Integer devicePort) { this.devicePort = devicePort; }

    public boolean isRecordDebugSensorData() { return recordDebugSensorData; }
    public void setRecordDebugSensorData(boolean recordDebugSensorData) { this.recordDebugSensorData = recordDebugSensorData; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
