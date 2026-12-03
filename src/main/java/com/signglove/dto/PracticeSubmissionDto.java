package com.signglove.dto;

public class PracticeSubmissionDto {
    private String gestureCode;
    private boolean successful;
    private double score;
    private long durationMs;

    public PracticeSubmissionDto() {}

    public String getGestureCode() { return gestureCode; }
    public void setGestureCode(String gestureCode) { this.gestureCode = gestureCode; }

    public boolean isSuccessful() { return successful; }
    public void setSuccessful(boolean successful) { this.successful = successful; }

    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }

    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }
}
