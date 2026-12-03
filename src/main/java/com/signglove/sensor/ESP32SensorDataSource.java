package com.signglove.sensor;

import com.signglove.model.SensorFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * SensorDataSource implementation for the physical ESP32 Smart Glove.
 *
 * HARDWARE CONFIGURATION (Phase 11):
 * - ESP32 DevKit (Wi-Fi + BLE)
 * - 5x Flex sensors wired to ADC1 pins (GPIO 32, 33, 34, 35, 36) in 10k divider configuration powered at 3.3V
 * - MPU6050 Accelerometer/Gyroscope on I2C (SDA=GPIO 21, SCL=GPIO 22)
 *
 * In this software phase, this class serves as the clean plug-in boundary.
 * When the physical glove is ready, Wi-Fi WebSocket client / BLE incoming data streams
 * are fed through pushHardwareFrame() without altering any downstream system.
 */
@Component
public class ESP32SensorDataSource implements SensorDataSource {

    private static final Logger log = LoggerFactory.getLogger(ESP32SensorDataSource.class);

    private final List<Consumer<SensorFrame>> listeners = new CopyOnWriteArrayList<>();
    private volatile boolean connected = false;
    private volatile long lastHeartbeatTimestamp = 0;
    private String deviceId = "ESP32_GLOVE_01";

    @Override
    public void start() {
        log.info("ESP32SensorDataSource standby: Listening for incoming ESP32 WebSocket connections.");
        // TODO: In Phase 11, initialize network socket listener or BLE GATT service
    }

    @Override
    public void stop() {
        this.connected = false;
        log.info("ESP32SensorDataSource stopped.");
        // TODO: In Phase 11, close active hardware socket session
    }

    @Override
    public boolean isConnected() {
        return connected && (System.currentTimeMillis() - lastHeartbeatTimestamp < 5000);
    }

    @Override
    public String getSourceType() {
        return "HARDWARE";
    }

    @Override
    public String getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(String deviceId) {
        this.deviceId = deviceId;
    }

    @Override
    public void onFrameReceived(Consumer<SensorFrame> listener) {
        listeners.add(listener);
    }

    /**
     * Ingests a raw sensor frame directly from the physical ESP32 (via WebSocket handler).
     */
    public void pushHardwareFrame(SensorFrame frame) {
        this.connected = true;
        this.lastHeartbeatTimestamp = System.currentTimeMillis();
        for (Consumer<SensorFrame> listener : listeners) {
            try {
                listener.accept(frame);
            } catch (Exception e) {
                log.error("Error dispatching hardware frame: {}", e.getMessage());
            }
        }
    }

    public void markHeartbeat() {
        this.connected = true;
        this.lastHeartbeatTimestamp = System.currentTimeMillis();
    }
}
