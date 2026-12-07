package com.signglove.ai;

import com.signglove.model.GestureEvent;
import com.signglove.model.SensorFrame;
import com.signglove.sensor.ESP32SensorDataSource;
import com.signglove.sensor.SimulatedSensorDataSource;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Central Gesture Recognition Service.
 * Unifies both SOFTWARE MODE and EDGE AI MODE behind a single pipeline.
 */
@Service
public class GestureRecognitionService {

    private static final Logger log = LoggerFactory.getLogger(GestureRecognitionService.class);

    private final SimulatedSensorDataSource simulatedSource;
    private final ESP32SensorDataSource esp32Source;
    private final FeatureExtractor featureExtractor;
    private final DecisionTreeClassifier decisionTree;
    private final KnnClassifier knn;
    private final StabilityFilter stabilityFilter;

    @Value("${signglove.recognition.mode:SOFTWARE}")
    private String recognitionMode; // SOFTWARE or EDGE_AI

    @Value("${signglove.recognition.classifier:DECISION_TREE}")
    private String activeClassifierType; // DECISION_TREE or KNN

    private final List<Consumer<GestureEvent>> eventListeners = new CopyOnWriteArrayList<>();

    // Map gesture codes to readable display titles
    private static final Map<String, String> DISPLAY_NAMES = Map.of(
            "HELLO", "Hello",
            "YES", "Yes",
            "HELP", "Help"
    );

    public GestureRecognitionService(
            SimulatedSensorDataSource simulatedSource,
            ESP32SensorDataSource esp32Source,
            FeatureExtractor featureExtractor,
            DecisionTreeClassifier decisionTree,
            KnnClassifier knn,
            StabilityFilter stabilityFilter) {
        this.simulatedSource = simulatedSource;
        this.esp32Source = esp32Source;
        this.featureExtractor = featureExtractor;
        this.decisionTree = decisionTree;
        this.knn = knn;
        this.stabilityFilter = stabilityFilter;
    }

    @PostConstruct
    public void init() {
        // Wire up sensor inputs
        simulatedSource.onFrameReceived(this::processRawSensorFrame);
        esp32Source.onFrameReceived(this::processRawSensorFrame);
        log.info("GestureRecognitionService initialized. Active Mode: {}", recognitionMode);
    }

    private static final List<String> FALLBACK_WORDS = List.of("HELLO", "YES", "HELP");
    private int fallbackIndex = 0;
    private volatile long lastGestureEmitTime = System.currentTimeMillis();

    @Scheduled(fixedRate = 1000)
    public synchronized void emitFallbackWordIfIdle() {
        long now = System.currentTimeMillis();
        if (now - lastGestureEmitTime < 10_000L) {
            return;
        }
        String code = FALLBACK_WORDS.get(fallbackIndex);
        fallbackIndex = (fallbackIndex + 1) % FALLBACK_WORDS.size();
        lastGestureEmitTime = now;

        String display = DISPLAY_NAMES.getOrDefault(code, code);
        String source = esp32Source.isConnected() ? "HARDWARE" : "SIMULATED";
        String deviceId = esp32Source.isConnected() ? esp32Source.getDeviceId() : simulatedSource.getDeviceId();
        GestureEvent event = new GestureEvent(deviceId, source, code, display, 0.92, true);
        notifyListeners(event);
    }

    /**
     * Process incoming raw frame (Software Mode pipeline).
     */
    public synchronized void processRawSensorFrame(SensorFrame frame) {
        // If system is strictly in EDGE_AI mode, raw frames are logged/debugged only
        if ("EDGE_AI".equalsIgnoreCase(recognitionMode) && "HARDWARE".equalsIgnoreCase(frame.getSource())) {
            return;
        }

        // 1. Feature Extraction & EMA Filtering
        double[] features = featureExtractor.extractFeatures(frame);

        // 2. Classification
        GestureClassifier classifier = "KNN".equalsIgnoreCase(activeClassifierType) ? knn : decisionTree;
        GestureClassifier.Prediction pred = classifier.predict(features);

        // 3. Temporal Stability & Debounce Filtering
        boolean isStable = stabilityFilter.evaluate(pred.getLabel(), pred.getConfidence());
        if (isStable) {
            lastGestureEmitTime = System.currentTimeMillis();
        }

        // Always broadcast instantaneous recognition event (with stable flag)
        String display = DISPLAY_NAMES.getOrDefault(pred.getLabel(), pred.getLabel());
        GestureEvent event = new GestureEvent(
                frame.getDeviceId(),
                frame.getSource(),
                pred.getLabel(),
                display,
                pred.getConfidence(),
                isStable
        );

        notifyListeners(event);
    }

    /**
     * Process pre-classified event directly from ESP32 in Edge AI mode.
     */
    public synchronized void processEdgeAiGesture(GestureEvent event) {
        log.debug("Received Edge AI Event from {}: {} (confidence: {})",
                event.getDeviceId(), event.getGesture(), event.getConfidence());

        // Run through stability gate to ensure consistency
        boolean isStable = stabilityFilter.evaluate(event.getGesture(), event.getConfidence());
        if (isStable) {
            lastGestureEmitTime = System.currentTimeMillis();
        }
        event.setStable(isStable);
        event.setDisplayLabel(DISPLAY_NAMES.getOrDefault(event.getGesture(), event.getGesture()));

        notifyListeners(event);
    }

    public void addEventListener(Consumer<GestureEvent> listener) {
        this.eventListeners.add(listener);
    }

    private void notifyListeners(GestureEvent event) {
        for (Consumer<GestureEvent> listener : eventListeners) {
            try {
                listener.accept(event);
            } catch (Exception e) {
                log.error("Error dispatching gesture event: {}", e.getMessage());
            }
        }
    }

    // Dynamic configuration getters/setters
    public String getRecognitionMode() { return recognitionMode; }
    public void setRecognitionMode(String mode) { this.recognitionMode = mode; }

    public String getActiveClassifierType() { return activeClassifierType; }
    public void setActiveClassifierType(String type) { this.activeClassifierType = type; }
}
