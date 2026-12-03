package com.signglove.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "practice_records")
public class PracticeRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gesture_id", nullable = false)
    private Gesture gesture;

    @Column(name = "is_successful", nullable = false)
    private boolean isSuccessful;

    @Column(nullable = false)
    private Double score;

    @Column(name = "attempt_duration_ms")
    private Long attemptDurationMs = 0L;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public PracticeRecord() {}

    public PracticeRecord(User user, Gesture gesture, boolean isSuccessful, Double score, Long durationMs) {
        this.user = user;
        this.gesture = gesture;
        this.isSuccessful = isSuccessful;
        this.score = score;
        this.attemptDurationMs = durationMs;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Gesture getGesture() { return gesture; }
    public void setGesture(Gesture gesture) { this.gesture = gesture; }

    public boolean isSuccessful() { return isSuccessful; }
    public void setSuccessful(boolean successful) { isSuccessful = successful; }

    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }

    public Long getAttemptDurationMs() { return attemptDurationMs; }
    public void setAttemptDurationMs(Long attemptDurationMs) { this.attemptDurationMs = attemptDurationMs; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
