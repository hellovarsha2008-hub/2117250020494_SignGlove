package com.signglove.ai;

import com.signglove.dto.AnalyticsDto;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Benchmark and Validation Service for Gesture Recognition Models.
 * Generates test samples with synthetic sensor noise and evaluates
 * DecisionTreeClassifier and KnnClassifier with precision, recall, and confusion matrix.
 *
 * All results are explicitly marked "simulated-data performance" to maintain
 * scientific rigor before physical glove testing.
 */
@Service
public class ModelEvaluationService {

    private final DecisionTreeClassifier decisionTree;
    private final KnnClassifier knn;

    private static final List<String> GESTURES = List.of(
            "HELLO", "HELP", "WATER", "THANK_YOU", "YES", "NO", "STOP", "GOODBYE"
    );

    public ModelEvaluationService(DecisionTreeClassifier decisionTree, KnnClassifier knn) {
        this.decisionTree = decisionTree;
        this.knn = knn;
    }

    /**
     * Evaluates the requested classifier on a synthetic test split.
     */
    public AnalyticsDto evaluateClassifier(String modelType) {
        GestureClassifier classifier = "KNN".equalsIgnoreCase(modelType) ? knn : decisionTree;

        int numClasses = GESTURES.size();
        int samplesPerClass = 50; // 400 test samples
        int totalSamples = numClasses * samplesPerClass;

        int[][] confusionMatrix = new int[numClasses][numClasses];
        Random random = new Random(42); // deterministic seed for reproducibility

        for (int trueIdx = 0; trueIdx < numClasses; trueIdx++) {
            String trueLabel = GESTURES.get(trueIdx);

            for (int s = 0; s < samplesPerClass; s++) {
                double[] syntheticFeatures = generateSyntheticSample(trueLabel, random);
                GestureClassifier.Prediction pred = classifier.predict(syntheticFeatures);

                int predIdx = GESTURES.indexOf(pred.getLabel());
                if (predIdx >= 0 && predIdx < numClasses) {
                    confusionMatrix[trueIdx][predIdx]++;
                }
            }
        }

        // Calculate Metrics
        int correctTotal = 0;
        Map<String, Double> classPrecision = new LinkedHashMap<>();
        Map<String, Double> classRecall = new LinkedHashMap<>();
        Map<String, Double> classF1 = new LinkedHashMap<>();

        double sumPrecision = 0.0;
        double sumRecall = 0.0;

        for (int i = 0; i < numClasses; i++) {
            String label = GESTURES.get(i);
            int tp = confusionMatrix[i][i];
            correctTotal += tp;

            // Row sum = TP + FN (actual samples for class i)
            int rowSum = 0;
            for (int j = 0; j < numClasses; j++) rowSum += confusionMatrix[i][j];

            // Col sum = TP + FP (predicted samples for class i)
            int colSum = 0;
            for (int j = 0; j < numClasses; j++) colSum += confusionMatrix[j][i];

            double recall = (rowSum > 0) ? (double) tp / rowSum : 0.0;
            double precision = (colSum > 0) ? (double) tp / colSum : 0.0;
            double f1 = (precision + recall > 0) ? (2.0 * precision * recall) / (precision + recall) : 0.0;

            classPrecision.put(label, precision);
            classRecall.put(label, recall);
            classF1.put(label, f1);

            sumPrecision += precision;
            sumRecall += recall;
        }

        AnalyticsDto dto = new AnalyticsDto();
        dto.setModelName(classifier.getClassifierName());
        dto.setTotalSimulatedSamples(totalSamples);
        dto.setDatasetNotice("simulated-data performance (Held-out synthetic test set with Gaussian sensor jitter)");
        dto.setClasses(GESTURES);
        dto.setConfusionMatrix(confusionMatrix);
        dto.setClassPrecision(classPrecision);
        dto.setClassRecall(classRecall);
        dto.setClassF1(classF1);

        dto.setOverallAccuracy((double) correctTotal / totalSamples);
        dto.setOverallPrecision(sumPrecision / numClasses);
        dto.setOverallRecall(sumRecall / numClasses);
        double macroF1 = (dto.getOverallPrecision() + dto.getOverallRecall() > 0)
                ? (2.0 * dto.getOverallPrecision() * dto.getOverallRecall()) / (dto.getOverallPrecision() + dto.getOverallRecall())
                : 0.0;
        dto.setOverallF1(macroF1);

        return dto;
    }

    /**
     * Synthesizes a realistic 11-channel feature vector with sensor noise.
     */
    private double[] generateSyntheticSample(String gesture, Random rng) {
        double[] f = new double[11];
        double noiseStd = 0.035;

        // Default baseline (resting)
        for (int i = 0; i < 5; i++) f[i] = clamp(0.10 + rng.nextGaussian() * noiseStd, 0.0, 1.0);
        f[5] = rng.nextGaussian() * noiseStd;       // ax
        f[6] = 0.95 + rng.nextGaussian() * noiseStd;// ay (upright hand)
        f[7] = 0.20 + rng.nextGaussian() * noiseStd;// az
        f[8] = 1.0;
        f[9] = rng.nextGaussian() * 3.0;            // pitch
        f[10] = rng.nextGaussian() * 3.0;           // roll

        switch (gesture) {
            case "HELLO" -> {
                // all straight, upright
                f[6] = 0.85 + rng.nextGaussian() * noiseStd;
            }
            case "HELP" -> {
                f[0] = clamp(0.12 + rng.nextGaussian() * noiseStd, 0.0, 1.0);
                for (int i = 1; i < 5; i++) f[i] = clamp(0.88 + rng.nextGaussian() * noiseStd, 0.0, 1.0);
                f[6] = 0.90 + rng.nextGaussian() * noiseStd;
                f[7] = 0.35 + rng.nextGaussian() * noiseStd;
            }
            case "WATER" -> {
                f[0] = clamp(0.85 + rng.nextGaussian() * noiseStd, 0.0, 1.0); // thumb bent
                f[1] = clamp(0.10 + rng.nextGaussian() * noiseStd, 0.0, 1.0); // index straight
                f[2] = clamp(0.10 + rng.nextGaussian() * noiseStd, 0.0, 1.0); // middle straight
                f[3] = clamp(0.10 + rng.nextGaussian() * noiseStd, 0.0, 1.0); // ring straight
                f[4] = clamp(0.85 + rng.nextGaussian() * noiseStd, 0.0, 1.0); // little bent
            }
            case "THANK_YOU" -> {
                // all straight, pitch tilted forward
                f[5] = 0.45 + rng.nextGaussian() * noiseStd;
                f[6] = 0.70 + rng.nextGaussian() * noiseStd;
                f[7] = -0.35 + rng.nextGaussian() * noiseStd;
                f[9] = -25.0 + rng.nextGaussian() * 4.0;
            }
            case "YES" -> {
                for (int i = 0; i < 5; i++) f[i] = clamp(0.85 + rng.nextGaussian() * noiseStd, 0.0, 1.0);
                f[7] = 0.75 + rng.nextGaussian() * noiseStd;
            }
            case "NO" -> {
                f[0] = clamp(0.18 + rng.nextGaussian() * noiseStd, 0.0, 1.0);
                f[1] = clamp(0.82 + rng.nextGaussian() * noiseStd, 0.0, 1.0);
                f[2] = clamp(0.82 + rng.nextGaussian() * noiseStd, 0.0, 1.0);
                f[3] = clamp(0.12 + rng.nextGaussian() * noiseStd, 0.0, 1.0);
                f[4] = clamp(0.12 + rng.nextGaussian() * noiseStd, 0.0, 1.0);
            }
            case "STOP" -> {
                f[6] = 0.15 + rng.nextGaussian() * noiseStd;
                f[7] = 0.95 + rng.nextGaussian() * noiseStd;
            }
            case "GOODBYE" -> {
                f[5] = 0.30 + rng.nextGaussian() * noiseStd; // ax side wave
                f[6] = 0.80 + rng.nextGaussian() * noiseStd; // ay
                f[10] = 35.0 + rng.nextGaussian() * 6.0;     // roll wave
            }
        }

        return f;
    }

    private double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }
}
