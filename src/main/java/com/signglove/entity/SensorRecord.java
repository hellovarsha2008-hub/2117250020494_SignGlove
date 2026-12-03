package com.signglove.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "sensor_records")
public class SensorRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "device_id", nullable = false, length = 50)
    private String deviceId;

    @Column(name = "input_source", nullable = false, length = 20)
    private String inputSource; // SIMULATED or HARDWARE

    @Column(name = "flex_thumb", nullable = false)
    private Double flexThumb;

    @Column(name = "flex_index", nullable = false)
    private Double flexIndex;

    @Column(name = "flex_middle", nullable = false)
    private Double flexMiddle;

    @Column(name = "flex_ring", nullable = false)
    private Double flexRing;

    @Column(name = "flex_little", nullable = false)
    private Double flexLittle;

    @Column(name = "accel_x", nullable = false)
    private Double accelX;

    @Column(name = "accel_y", nullable = false)
    private Double accelY;

    @Column(name = "accel_z", nullable = false)
    private Double accelZ;

    @Column(name = "gyro_x", nullable = false)
    private Double gyroX;

    @Column(name = "gyro_y", nullable = false)
    private Double gyroY;

    @Column(name = "gyro_z", nullable = false)
    private Double gyroZ;

    @Column(name = "labeled_gesture", length = 50)
    private String labeledGesture;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public SensorRecord() {}

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }

    public String getInputSource() { return inputSource; }
    public void setInputSource(String inputSource) { this.inputSource = inputSource; }

    public Double getFlexThumb() { return flexThumb; }
    public void setFlexThumb(Double flexThumb) { this.flexThumb = flexThumb; }

    public Double getFlexIndex() { return flexIndex; }
    public void setFlexIndex(Double flexIndex) { this.flexIndex = flexIndex; }

    public Double getFlexMiddle() { return flexMiddle; }
    public void setFlexMiddle(Double flexMiddle) { this.flexMiddle = flexMiddle; }

    public Double getFlexRing() { return flexRing; }
    public void setFlexRing(Double flexRing) { this.flexRing = flexRing; }

    public Double getFlexLittle() { return flexLittle; }
    public void setFlexLittle(Double flexLittle) { this.flexLittle = flexLittle; }

    public Double getAccelX() { return accelX; }
    public void setAccelX(Double accelX) { this.accelX = accelX; }

    public Double getAccelY() { return accelY; }
    public void setAccelY(Double accelY) { this.accelY = accelY; }

    public Double getAccelZ() { return accelZ; }
    public void setAccelZ(Double accelZ) { this.accelZ = accelZ; }

    public Double getGyroX() { return gyroX; }
    public void setGyroX(Double gyroX) { this.gyroX = gyroX; }

    public Double getGyroY() { return gyroY; }
    public void setGyroY(Double gyroY) { this.gyroY = gyroY; }

    public Double getGyroZ() { return gyroZ; }
    public void setGyroZ(Double gyroZ) { this.gyroZ = gyroZ; }

    public String getLabeledGesture() { return labeledGesture; }
    public void setLabeledGesture(String labeledGesture) { this.labeledGesture = labeledGesture; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
