package com.signglove.ai;

import com.signglove.model.SensorFrame;
import org.springframework.stereotype.Component;

/**
 * Preprocesses raw sensor signals and extracts a consistent 11-dimensional feature vector:
 * [0-4]: Flex sensor values (Thumb, Index, Middle, Ring, Little) normalized 0.0 to 1.0
 * [5]:   Accel X (g)
 * [6]:   Accel Y (g)
 * [7]:   Accel Z (g)
 * [8]:   Accel Magnitude sqrt(x^2 + y^2 + z^2)
 * [9]:   Pitch angle (degrees) derived from accelerometer
 * [10]:  Roll angle (degrees) derived from accelerometer
 *
 * Implements exponential moving average (EMA) low-pass filtering to remove sensor jitter.
 */
@Component
public class FeatureExtractor {

    private static final double ALPHA = 0.35; // Smoothing factor (0 < ALPHA <= 1)
    private double[] prevFiltered = null;

    /**
     * Extracts and filters features from a SensorFrame.
     */
    public synchronized double[] extractFeatures(SensorFrame frame) {
        double[] raw = new double[11];

        // 5 flex channels
        double[] flex = frame.getFlex();
        if (flex != null && flex.length >= 5) {
            for (int i = 0; i < 5; i++) {
                // Clamp flex values between 0.0 and 1.0
                raw[i] = Math.max(0.0, Math.min(1.0, flex[i]));
            }
        }

        // Accelerometer channels
        SensorFrame.Vector3 accel = frame.getAccel();
        double ax = (accel != null) ? accel.getX() : 0.0;
        double ay = (accel != null) ? accel.getY() : 0.0;
        double az = (accel != null) ? accel.getZ() : 1.0;

        raw[5] = ax;
        raw[6] = ay;
        raw[7] = az;

        // Derived features: magnitude, pitch, roll
        double mag = Math.sqrt(ax * ax + ay * ay + az * az);
        raw[8] = mag;

        // Pitch = atan2(-ax, sqrt(ay^2 + az^2)) in degrees
        double pitch = Math.toDegrees(Math.atan2(-ax, Math.sqrt(ay * ay + az * az)));
        // Roll = atan2(ay, az) in degrees
        double roll = Math.toDegrees(Math.atan2(ay, az));

        raw[9] = pitch;
        raw[10] = roll;

        // Apply Exponential Moving Average (EMA)
        if (prevFiltered == null) {
            prevFiltered = raw.clone();
            return raw;
        }

        double[] filtered = new double[11];
        for (int i = 0; i < 11; i++) {
            filtered[i] = ALPHA * raw[i] + (1.0 - ALPHA) * prevFiltered[i];
        }
        prevFiltered = filtered.clone();

        return filtered;
    }

    /**
     * Reset filter state (e.g. on new stream or calibration).
     */
    public synchronized void resetFilter() {
        this.prevFiltered = null;
    }
}
