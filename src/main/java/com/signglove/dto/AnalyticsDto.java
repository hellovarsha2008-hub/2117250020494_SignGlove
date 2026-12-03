package com.signglove.dto;

import java.util.List;
import java.util.Map;

public class AnalyticsDto {
    private String modelName;
    private double overallAccuracy;
    private double overallPrecision;
    private double overallRecall;
    private double overallF1;
    private int totalSimulatedSamples;
    private String datasetNotice = "simulated-data performance";
    private List<String> classes;
    private int[][] confusionMatrix;
    private Map<String, Double> classPrecision;
    private Map<String, Double> classRecall;
    private Map<String, Double> classF1;

    public AnalyticsDto() {}

    public String getModelName() { return modelName; }
    public void setModelName(String modelName) { this.modelName = modelName; }

    public double getOverallAccuracy() { return overallAccuracy; }
    public void setOverallAccuracy(double overallAccuracy) { this.overallAccuracy = overallAccuracy; }

    public double getOverallPrecision() { return overallPrecision; }
    public void setOverallPrecision(double overallPrecision) { this.overallPrecision = overallPrecision; }

    public double getOverallRecall() { return overallRecall; }
    public void setOverallRecall(double overallRecall) { this.overallRecall = overallRecall; }

    public double getOverallF1() { return overallF1; }
    public void setOverallF1(double overallF1) { this.overallF1 = overallF1; }

    public int getTotalSimulatedSamples() { return totalSimulatedSamples; }
    public void setTotalSimulatedSamples(int totalSimulatedSamples) { this.totalSimulatedSamples = totalSimulatedSamples; }

    public String getDatasetNotice() { return datasetNotice; }
    public void setDatasetNotice(String datasetNotice) { this.datasetNotice = datasetNotice; }

    public List<String> getClasses() { return classes; }
    public void setClasses(List<String> classes) { this.classes = classes; }

    public int[][] getConfusionMatrix() { return confusionMatrix; }
    public void setConfusionMatrix(int[][] confusionMatrix) { this.confusionMatrix = confusionMatrix; }

    public Map<String, Double> getClassPrecision() { return classPrecision; }
    public void setClassPrecision(Map<String, Double> classPrecision) { this.classPrecision = classPrecision; }

    public Map<String, Double> getClassRecall() { return classRecall; }
    public void setClassRecall(Map<String, Double> classRecall) { this.classRecall = classRecall; }

    public Map<String, Double> getClassF1() { return classF1; }
    public void setClassF1(Map<String, Double> classF1) { this.classF1 = classF1; }
}
