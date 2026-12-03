package com.signglove.dto;

public class UserProfileDto {
    private String fullName;
    private String email;
    private String language;
    private String speechVoice;
    private Double speechPitch;
    private Double speechRate;
    private String recognitionMode;
    private Double confidenceThreshold;
    private String deviceId;
    private String deviceIp;
    private Integer devicePort;
    private boolean recordDebugSensorData;

    public UserProfileDto() {}

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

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
}
