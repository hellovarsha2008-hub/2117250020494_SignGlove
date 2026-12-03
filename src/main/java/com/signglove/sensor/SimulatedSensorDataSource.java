package com.signglove.sensor;

import com.signglove.model.SensorFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * SensorDataSource implementation for the Virtual Glove Simulator.
 * Receives simulated sensor frames from the frontend canvas/sliders via WebSocket
 * and dispatches them to the recognition pipeline.
 */
@Component
public class SimulatedSensorDataSource implements SensorDataSource {

    private static final Logger log = LoggerFactory.getLogger(SimulatedSensorDataSource.class);

    private final List<Consumer<SensorFrame>> listeners = new CopyOnWriteArrayList<>();
    private volatile boolean connected = false;
    private volatile long lastFrameTimestamp = 0;
    private final String deviceId = "SIMULATOR_GLOVE_01";

    @Override
    public void start() {
        this.connected = true;
        log.info("SimulatedSensorDataSource activated.");
    }

    @Override
    public void stop() {
        this.connected = false;
        log.info("SimulatedSensorDataSource deactivated.");
    }

    @Override
    public boolean isConnected() {
        // Considered connected if last frame was within 5 seconds
        return connected && (System.currentTimeMillis() - lastFrameTimestamp < 5000);
    }

    @Override
    public String getSourceType() {
        return "SIMULATED";
    }

    @Override
    public String getDeviceId() {
        return deviceId;
    }

    @Override
    public void onFrameReceived(Consumer<SensorFrame> listener) {
        listeners.add(listener);
    }

    /**
     * Ingest a frame coming from the Virtual Glove Simulator (via WebSocket).
     */
    public void pushFrame(SensorFrame frame) {
        this.connected = true;
        this.lastFrameTimestamp = System.currentTimeMillis();
        for (Consumer<SensorFrame> listener : listeners) {
            try {
                listener.accept(frame);
            } catch (Exception e) {
                log.error("Error dispatching simulated frame: {}", e.getMessage());
            }
        }
    }
}
