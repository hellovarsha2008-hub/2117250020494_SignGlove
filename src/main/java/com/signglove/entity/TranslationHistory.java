package com.signglove.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "translation_history")
public class TranslationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "word_or_sentence", nullable = false, columnDefinition = "TEXT")
    private String wordOrSentence;

    @Column(name = "entry_type", nullable = false, length = 20)
    private String entryType = "WORD"; // WORD or SENTENCE

    @Column(nullable = false)
    private Double confidence;

    @Column(name = "input_source", nullable = false, length = 20)
    private String inputSource = "SIMULATED"; // SIMULATED or HARDWARE

    @Column(name = "recognition_mode", nullable = false, length = 20)
    private String recognitionMode = "SOFTWARE"; // SOFTWARE or EDGE_AI

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public TranslationHistory() {}

    public TranslationHistory(User user, String wordOrSentence, String entryType,
                              Double confidence, String inputSource, String recognitionMode) {
        this.user = user;
        this.wordOrSentence = wordOrSentence;
        this.entryType = entryType;
        this.confidence = confidence;
        this.inputSource = inputSource;
        this.recognitionMode = recognitionMode;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getWordOrSentence() { return wordOrSentence; }
    public void setWordOrSentence(String wordOrSentence) { this.wordOrSentence = wordOrSentence; }

    public String getEntryType() { return entryType; }
    public void setEntryType(String entryType) { this.entryType = entryType; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public String getInputSource() { return inputSource; }
    public void setInputSource(String inputSource) { this.inputSource = inputSource; }

    public String getRecognitionMode() { return recognitionMode; }
    public void setRecognitionMode(String recognitionMode) { this.recognitionMode = recognitionMode; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
