package com.signglove.sensor;

import com.signglove.model.SensorFrame;
import java.util.function.Consumer;

/**
 * Unified interface for all glove sensor sources.
 * Both SimulatedSensorDataSource and ESP32SensorDataSource implement this interface.
 * Switching between simulator and physical hardware requires zero changes to
 * the downstream recognition pipeline, sentence builder, or database.
 */
public interface SensorDataSource {

    /**
     * Start receiving or streaming sensor frames.
     */
    void start();

    /**
     * Stop streaming sensor frames.
     */
    void stop();

    /**
     * Returns true if the glove source is actively streaming data.
     */
    boolean isConnected();

    /**
     * Returns "SIMULATED" or "HARDWARE".
     */
    String getSourceType();

    /**
     * Returns the identifier of the connected glove (e.g., "ESP32_GLOVE_01").
     */
    String getDeviceId();

    /**
     * Register a callback listener to process incoming SensorFrames.
     */
    void onFrameReceived(Consumer<SensorFrame> listener);
}
