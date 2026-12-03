package com.signglove.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

@Entity
@Table(name = "gestures")
public class Gesture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(name = "gesture_code", nullable = false, unique = true, length = 50)
    private String gestureCode;

    @NotBlank
    @Column(name = "display_label", nullable = false, length = 100)
    private String displayLabel;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(length = 50)
    private String category = "GENERAL";

    @Column(name = "icon_name", length = 50)
    private String iconName = "hand";

    // Expected normalized finger flex values (0.0 straight to 1.0 fully bent)
    @Column(name = "flex_thumb_expected")
    private Double flexThumbExpected = 0.0;

    @Column(name = "flex_index_expected")
    private Double flexIndexExpected = 0.0;

    @Column(name = "flex_middle_expected")
    private Double flexMiddleExpected = 0.0;

    @Column(name = "flex_ring_expected")
    private Double flexRingExpected = 0.0;

    @Column(name = "flex_little_expected")
    private Double flexLittleExpected = 0.0;

    // Expected Accelerometer orientation (g)
    @Column(name = "accel_x_expected")
    private Double accelXExpected = 0.0;

    @Column(name = "accel_y_expected")
    private Double accelYExpected = 0.0;

    @Column(name = "accel_z_expected")
    private Double accelZExpected = 0.0;

    @Column(name = "tolerance")
    private Double tolerance = 0.20;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Gesture() {}

    public Gesture(String gestureCode, String displayLabel, String description, String category,
                   Double thumb, Double index, Double middle, Double ring, Double little,
                   Double ax, Double ay, Double az) {
        this.gestureCode = gestureCode;
        this.displayLabel = displayLabel;
        this.description = description;
        this.category = category;
        this.flexThumbExpected = thumb;
        this.flexIndexExpected = index;
        this.flexMiddleExpected = middle;
        this.flexRingExpected = ring;
        this.flexLittleExpected = little;
        this.accelXExpected = ax;
        this.accelYExpected = ay;
        this.accelZExpected = az;
        this.active = true;
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getGestureCode() { return gestureCode; }
    public void setGestureCode(String gestureCode) { this.gestureCode = gestureCode; }

    public String getDisplayLabel() { return displayLabel; }
    public void setDisplayLabel(String displayLabel) { this.displayLabel = displayLabel; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getIconName() { return iconName; }
    public void setIconName(String iconName) { this.iconName = iconName; }

    public Double getFlexThumbExpected() { return flexThumbExpected; }
    public void setFlexThumbExpected(Double flexThumbExpected) { this.flexThumbExpected = flexThumbExpected; }

    public Double getFlexIndexExpected() { return flexIndexExpected; }
    public void setFlexIndexExpected(Double flexIndexExpected) { this.flexIndexExpected = flexIndexExpected; }

    public Double getFlexMiddleExpected() { return flexMiddleExpected; }
    public void setFlexMiddleExpected(Double flexMiddleExpected) { this.flexMiddleExpected = flexMiddleExpected; }

    public Double getFlexRingExpected() { return flexRingExpected; }
    public void setFlexRingExpected(Double flexRingExpected) { this.flexRingExpected = flexRingExpected; }

    public Double getFlexLittleExpected() { return flexLittleExpected; }
    public void setFlexLittleExpected(Double flexLittleExpected) { this.flexLittleExpected = flexLittleExpected; }

    public Double getAccelXExpected() { return accelXExpected; }
    public void setAccelXExpected(Double accelXExpected) { this.accelXExpected = accelXExpected; }

    public Double getAccelYExpected() { return accelYExpected; }
    public void setAccelYExpected(Double accelYExpected) { this.accelYExpected = accelYExpected; }

    public Double getAccelZExpected() { return accelZExpected; }
    public void setAccelZExpected(Double accelZExpected) { this.accelZExpected = accelZExpected; }

    public Double getTolerance() { return tolerance; }
    public void setTolerance(Double tolerance) { this.tolerance = tolerance; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
