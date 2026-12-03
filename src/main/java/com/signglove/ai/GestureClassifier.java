package com.signglove.ai;

/**
 * Common contract for gesture classification engines.
 */
public interface GestureClassifier {

    /**
     * Prediction result containing predicted label and confidence score.
     */
    class Prediction {
        private final String label;
        private final double confidence;

        public Prediction(String label, double confidence) {
            this.label = label;
            this.confidence = confidence;
        }

        public String getLabel() { return label; }
        public double getConfidence() { return confidence; }

        @Override
        public String toString() {
            return String.format("%s (%.1f%%)", label, confidence * 100.0);
        }
    }

    /**
     * Predicts gesture label and confidence from an 11-dimensional feature vector.
     */
    Prediction predict(double[] features);

    /**
     * Name of the classifier algorithm.
     */
    String getClassifierName();

    /**
     * Generates a self-contained C/C++ header (.h) for ESP32 DevKit Edge AI deployment.
     */
    String exportToCppHeader();
}
