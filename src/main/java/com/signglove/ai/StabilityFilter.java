package com.signglove.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Temporal Stability & Debounce Gate.
 *
 * Prevents erratic, jittery misclassifications during hand transition states:
 * 1. Requires N consecutive agreeing frames of the same gesture above the confidence threshold.
 * 2. Enforces a cooldown window (e.g. 1200ms) to suppress repeated duplicate triggers of a sustained gesture.
 */
@Component
public class StabilityFilter {

    private static final Logger log = LoggerFactory.getLogger(StabilityFilter.class);

    private int requiredConsecutiveFrames;
    private long cooldownMs;
    private double minConfidenceThreshold;

    private String candidateGesture = null;
    private int consecutiveCount = 0;
    private long lastEmittedTime = 0;
    private String lastEmittedGesture = null;

    public StabilityFilter(
            @Value("${signglove.recognition.stability-consecutive-frames:3}") int requiredConsecutiveFrames,
            @Value("${signglove.recognition.cooldown-ms:1200}") long cooldownMs,
            @Value("${signglove.recognition.confidence-threshold:0.75}") double minConfidenceThreshold) {
        this.requiredConsecutiveFrames = requiredConsecutiveFrames;
        this.cooldownMs = cooldownMs;
        this.minConfidenceThreshold = minConfidenceThreshold;
    }

    /**
     * Process an instantaneous prediction frame.
     * Returns true if the gesture qualifies as stable and passes cooldown deduplication.
     */
    public synchronized boolean evaluate(String predictedGesture, double confidence) {
        if (predictedGesture == null || "UNKNOWN".equalsIgnoreCase(predictedGesture)) {
            resetCandidate();
            return false;
        }

        if (confidence < minConfidenceThreshold) {
            resetCandidate();
            return false;
        }

        long now = System.currentTimeMillis();

        // Increment count if matching current candidate, otherwise restart candidate tracking
        if (predictedGesture.equals(candidateGesture)) {
            consecutiveCount++;
        } else {
            candidateGesture = predictedGesture;
            consecutiveCount = 1;
        }

        // Check if consecutive agreement threshold reached
        if (consecutiveCount >= requiredConsecutiveFrames) {
            // Suppress duplicate recognition while the same gesture is held continuously
            boolean isSameAsLast = predictedGesture.equals(lastEmittedGesture);
            boolean cooldownActive = (now - lastEmittedTime) < cooldownMs;

            if (isSameAsLast) {
                return false;
            }
            if (cooldownActive && lastEmittedGesture != null) {
                return false;
            }

            // Successfully validated!
            lastEmittedGesture = predictedGesture;
            lastEmittedTime = now;
            resetCandidate();
            log.debug("Stable gesture accepted: {} (confidence: {})", predictedGesture, confidence);
            return true;
        }

        return false;
    }

    public synchronized void resetCandidate() {
        this.candidateGesture = null;
        this.consecutiveCount = 0;
    }

    public synchronized void clearHistory() {
        resetCandidate();
        this.lastEmittedGesture = null;
        this.lastEmittedTime = 0;
    }

    // Getters and Setters for dynamic tuning via Settings page
    public int getRequiredConsecutiveFrames() { return requiredConsecutiveFrames; }
    public void setRequiredConsecutiveFrames(int n) { this.requiredConsecutiveFrames = n; }

    public long getCooldownMs() { return cooldownMs; }
    public void setCooldownMs(long cooldownMs) { this.cooldownMs = cooldownMs; }

    public double getMinConfidenceThreshold() { return minConfidenceThreshold; }
    public void setMinConfidenceThreshold(double threshold) { this.minConfidenceThreshold = threshold; }
}
