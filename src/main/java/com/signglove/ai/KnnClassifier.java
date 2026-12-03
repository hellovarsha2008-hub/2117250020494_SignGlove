package com.signglove.ai;

import org.springframework.stereotype.Component;

import java.util.*;

/**
 * K-Nearest Neighbors (KNN) Classifier.
 * Used in software mode to benchmark against the Decision Tree classifier.
 * Computes weighted Euclidean distance against prototype gesture vectors.
 */
@Component
public class KnnClassifier implements GestureClassifier {

    private static final int K = 3;

    // Feature prototype vectors: [thumb, index, middle, ring, little, ax, ay, az, mag, pitch, roll]
    private static final Map<String, double[]> PROTOTYPES = new LinkedHashMap<>();

    static {
        PROTOTYPES.put("HELLO",     new double[]{0.10, 0.10, 0.10, 0.10, 0.10,  0.05, 0.95, 0.20, 1.0, 5.0,  5.0});
        PROTOTYPES.put("HELP",      new double[]{0.10, 0.90, 0.90, 0.90, 0.90,  0.00, 0.90, 0.35, 1.0, 0.0,  0.0});
        PROTOTYPES.put("WATER",     new double[]{0.85, 0.10, 0.10, 0.10, 0.85,  0.00, 0.98, 0.10, 1.0, 0.0,  0.0});
        PROTOTYPES.put("THANK_YOU", new double[]{0.10, 0.10, 0.10, 0.10, 0.10,  0.45, 0.70, -0.40,1.0, -25.0, 10.0});
        PROTOTYPES.put("YES",       new double[]{0.85, 0.85, 0.85, 0.85, 0.85,  0.00, 0.60, 0.75, 1.0, 45.0, 0.0});
        PROTOTYPES.put("NO",        new double[]{0.20, 0.80, 0.80, 0.10, 0.10,  0.10, 0.90, 0.30, 1.0, 15.0, 5.0});
        PROTOTYPES.put("STOP",      new double[]{0.10, 0.10, 0.10, 0.10, 0.10,  0.00, 0.10, 0.98, 1.0, 80.0, 0.0});
        PROTOTYPES.put("GOODBYE",   new double[]{0.15, 0.15, 0.15, 0.15, 0.15,  0.30, 0.80, 0.25, 1.0, 10.0, 35.0});
    }

    @Override
    public String getClassifierName() {
        return "KNN (K=" + K + ")";
    }

    @Override
    public Prediction predict(double[] features) {
        if (features == null || features.length < 11) {
            return new Prediction("UNKNOWN", 0.0);
        }

        String bestMatch = "UNKNOWN";
        double minDistance = Double.MAX_VALUE;

        // Weights: flex sensors have high weight (2.0), orientation moderate (1.0), pitch/roll scaled (0.02)
        double[] weights = new double[]{2.0, 2.0, 2.0, 2.0, 2.0, 1.0, 1.0, 1.0, 0.5, 0.02, 0.02};

        for (Map.Entry<String, double[]> entry : PROTOTYPES.entrySet()) {
            double[] proto = entry.getValue();
            double distSq = 0.0;
            for (int i = 0; i < 11; i++) {
                double diff = features[i] - proto[i];
                distSq += weights[i] * diff * diff;
            }
            double dist = Math.sqrt(distSq);
            if (dist < minDistance) {
                minDistance = dist;
                bestMatch = entry.getKey();
            }
        }

        // Distance to confidence score (inverse exponential mapping)
        double confidence = Math.exp(-minDistance * 1.5);
        if (confidence < 0.50) {
            return new Prediction("UNKNOWN", confidence);
        }

        return new Prediction(bestMatch, Math.min(0.99, confidence));
    }

    @Override
    public String exportToCppHeader() {
        return "// Note: KNN requires storing all prototype vectors and calculating distances.\n" +
               "// Decision Tree is the recommended classifier for ESP32 DevKit deployment.";
    }
}
