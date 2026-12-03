package com.signglove.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Arrays;

@JsonIgnoreProperties(ignoreUnknown = true)
public class SensorFrame {

    private String version = "1.0";
    private String type = "SENSOR_FRAME";
    private String deviceId = "ESP32_GLOVE_01";
    private String source = "SIMULATED"; // SIMULATED or HARDWARE
    private long timestamp = System.currentTimeMillis();

    // 5 flex sensors: [thumb, index, middle, ring, little], range 0.0 (open) to 1.0 (bent)
    private double[] flex = new double[]{0.0, 0.0, 0.0, 0.0, 0.0};

    // MPU6050 Accelerometer (g) and Gyroscope (deg/s)
    private Vector3 accel = new Vector3(0.0, 0.0, 1.0);
    private Vector3 gyro = new Vector3(0.0, 0.0, 0.0);

    public SensorFrame() {}

    public SensorFrame(String deviceId, String source, double[] flex, Vector3 accel, Vector3 gyro) {
        this.deviceId = deviceId;
        this.source = source;
        this.flex = flex;
        this.accel = accel;
        this.gyro = gyro;
        this.timestamp = System.currentTimeMillis();
    }

    public static class Vector3 {
        private double x;
        private double y;
        private double z;

        public Vector3() {}

        public Vector3(double x, double y, double z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        public double getX() { return x; }
        public void setX(double x) { this.x = x; }

        public double getY() { return y; }
        public void setY(double y) { this.y = y; }

        public double getZ() { return z; }
        public void setZ(double z) { this.z = z; }

        @Override
        public String toString() {
            return String.format("(%.2f, %.2f, %.2f)", x, y, z);
        }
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

    public double[] getFlex() { return flex; }
    public void setFlex(double[] flex) { this.flex = flex; }

    public Vector3 getAccel() { return accel; }
    public void setAccel(Vector3 accel) { this.accel = accel; }

    public Vector3 getGyro() { return gyro; }
    public void setGyro(Vector3 gyro) { this.gyro = gyro; }

    @Override
    public String toString() {
        return "SensorFrame{" +
                "deviceId='" + deviceId + '\'' +
                ", source='" + source + '\'' +
                ", flex=" + Arrays.toString(flex) +
                ", accel=" + accel +
                ", gyro=" + gyro +
                '}';
    }
}
