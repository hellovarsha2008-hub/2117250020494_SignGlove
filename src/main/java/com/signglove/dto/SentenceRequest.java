package com.signglove.dto;

public class SentenceRequest {
    private String sentence;
    private String inputSource = "SIMULATED";
    private Double averageConfidence = 0.90;

    public SentenceRequest() {}

    public String getSentence() { return sentence; }
    public void setSentence(String sentence) { this.sentence = sentence; }

    public String getInputSource() { return inputSource; }
    public void setInputSource(String inputSource) { this.inputSource = inputSource; }

    public Double getAverageConfidence() { return averageConfidence; }
    public void setAverageConfidence(Double averageConfidence) { this.averageConfidence = averageConfidence; }
}
