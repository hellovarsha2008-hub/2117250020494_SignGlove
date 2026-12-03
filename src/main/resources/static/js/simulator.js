/**
 * Virtual Glove Simulator Engine
 *
 * Implements 5 flex sensor sliders, MPU6050 controls, Gaussian sensor noise generation,
 * realistic preset buttons (which NEVER assign words directly but feed synthetic physics),
 * 2D canvas hand drawing, and a 25 Hz streaming loop pushing frames over raw WebSocket.
 */

let streamingInterval = null;
const STREAM_HZ = 25;

// Sensor State: [thumb, index, middle, ring, little]
const sensorState = {
    flex: [0.10, 0.10, 0.10, 0.10, 0.10],
    accel: { x: 0.05, y: 0.95, z: 0.20 },
    gyro: { x: 0.0, y: 0.0, z: 0.0 }
};

// Preset baseline definitions
const PRESETS = {
    HELLO: {
        flex: [0.10, 0.10, 0.10, 0.10, 0.10],
        accel: { x: 0.05, y: 0.95, z: 0.20 }
    },
    HELP: {
        flex: [0.10, 0.88, 0.88, 0.88, 0.88],
        accel: { x: 0.00, y: 0.90, z: 0.35 }
    },
    WATER: {
        flex: [0.85, 0.10, 0.10, 0.10, 0.85],
        accel: { x: 0.00, y: 0.95, z: 0.10 }
    },
    THANK_YOU: {
        flex: [0.10, 0.10, 0.10, 0.10, 0.10],
        accel: { x: 0.45, y: 0.70, z: -0.35 }
    },
    YES: {
        flex: [0.85, 0.85, 0.85, 0.85, 0.85],
        accel: { x: 0.00, y: 0.60, z: 0.75 }
    },
    NO: {
        flex: [0.20, 0.85, 0.85, 0.10, 0.10],
        accel: { x: 0.10, y: 0.90, z: 0.30 }
    },
    STOP: {
        flex: [0.10, 0.10, 0.10, 0.10, 0.10],
        accel: { x: 0.00, y: 0.15, z: 0.95 }
    },
    GOODBYE: {
        flex: [0.12, 0.12, 0.12, 0.12, 0.12],
        accel: { x: 0.30, y: 0.80, z: 0.25 }
    }
};

function gaussianRandom(mean = 0, stdev = 1) {
    let u = 1 - Math.random();
    let v = Math.random();
    let z = Math.sqrt(-2.0 * Math.log(u)) * Math.cos(2.0 * Math.PI * v);
    return z * stdev + mean;
}

function clamp(val, min, max) {
    return Math.max(min, Math.min(max, val));
}

function updateSlidersFromState() {
    ['thumb', 'index', 'middle', 'ring', 'little'].forEach((finger, i) => {
        const slider = document.getElementById(`slider-${finger}`);
        const label = document.getElementById(`val-${finger}`);
        if (slider && label) {
            slider.value = sensorState.flex[i];
            label.textContent = (sensorState.flex[i] * 100).toFixed(0) + '%';
        }
    });

    ['ax', 'ay', 'az'].forEach(axis => {
        const slider = document.getElementById(`slider-${axis}`);
        const label = document.getElementById(`val-${axis}`);
        if (slider && label) {
            const val = sensorState.accel[axis[1]];
            slider.value = val;
            label.textContent = val.toFixed(2) + 'g';
        }
    });

    drawHand();
}

function applyPresetWithJitter(presetKey) {
    const preset = PRESETS[presetKey];
    if (!preset) return;

    // Apply realistic Gaussian sensor noise
    for (let i = 0; i < 5; i++) {
        sensorState.flex[i] = clamp(preset.flex[i] + gaussianRandom(0, 0.015), 0.0, 1.0);
    }
    sensorState.accel.x = preset.accel.x + gaussianRandom(0, 0.02);
    sensorState.accel.y = preset.accel.y + gaussianRandom(0, 0.02);
    sensorState.accel.z = preset.accel.z + gaussianRandom(0, 0.02);

    updateSlidersFromState();

    // Immediately transmit frame so feedback is instantaneous
    sendSensorFrame();
}

function sendSensorFrame() {
    if (!window.signGloveSocket || !window.signGloveSocket.isConnected) return;

    // Subtle natural jitter on streaming ticks
    const noisyFlex = sensorState.flex.map(v => clamp(v + gaussianRandom(0, 0.003), 0.0, 1.0));
    const noisyAccel = {
        x: sensorState.accel.x + gaussianRandom(0, 0.005),
        y: sensorState.accel.y + gaussianRandom(0, 0.005),
        z: sensorState.accel.z + gaussianRandom(0, 0.005)
    };

    const frame = {
        version: "1.0",
        type: "SENSOR_FRAME",
        deviceId: "SIMULATOR_GLOVE_01",
        source: "SIMULATED",
        timestamp: Date.now(),
        flex: noisyFlex,
        accel: noisyAccel,
        gyro: sensorState.gyro
    };

    window.signGloveSocket.send(frame);
}

function toggleStream() {
    const btn = document.getElementById('btn-toggle-stream');
    const badge = document.getElementById('stream-status-badge');

    if (streamingInterval) {
        clearInterval(streamingInterval);
        streamingInterval = null;
        if (btn) {
            btn.textContent = 'Start Streaming to Pipeline';
            btn.className = 'btn btn-primary';
        }
        if (badge) {
            badge.textContent = 'STREAM PAUSED';
            badge.className = 'badge badge-disconnected';
        }
    } else {
        streamingInterval = setInterval(sendSensorFrame, 1000 / STREAM_HZ);
        if (btn) {
            btn.textContent = 'Pause Streaming';
            btn.className = 'btn btn-secondary';
        }
        if (badge) {
            badge.textContent = 'LIVE STREAMING (25 Hz)';
            badge.className = 'badge badge-hardware';
        }
    }
}

// Draw interactive 2D Hand visualization on Canvas
function drawHand() {
    const canvas = document.getElementById('hand-canvas');
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const w = canvas.width;
    const h = canvas.height;

    ctx.clearRect(0, 0, w, h);

    // Palm base
    ctx.fillStyle = '#e2e8f0';
    ctx.strokeStyle = '#94a3b8';
    ctx.lineWidth = 4;

    ctx.beginPath();
    ctx.roundRect(w * 0.25, h * 0.45, w * 0.5, h * 0.45, [20, 20, 10, 10]);
    ctx.fill();
    ctx.stroke();

    // 5 Fingers: [thumb, index, middle, ring, little]
    const fingerPositions = [
        { x: w * 0.25, baseHeight: h * 0.50, length: 50, angle: -0.4 }, // Thumb
        { x: w * 0.35, baseHeight: h * 0.45, length: 75, angle: -0.05 },// Index
        { x: w * 0.50, baseHeight: h * 0.45, length: 85, angle: 0 },    // Middle
        { x: w * 0.65, baseHeight: h * 0.45, length: 75, angle: 0.05 }, // Ring
        { x: w * 0.75, baseHeight: h * 0.47, length: 60, angle: 0.15 }  // Little
    ];

    fingerPositions.forEach((pos, i) => {
        const bend = sensorState.flex[i]; // 0.0 straight, 1.0 curled
        const currentLength = pos.length * (1.0 - (bend * 0.6));

        ctx.save();
        ctx.translate(pos.x, pos.baseHeight);
        ctx.rotate(pos.angle);

        // Finger color based on bend
        ctx.strokeStyle = bend > 0.5 ? '#1976d2' : '#38bdf8';
        ctx.lineWidth = 14;
        ctx.lineCap = 'round';

        ctx.beginPath();
        ctx.moveTo(0, 0);
        ctx.lineTo(0, -currentLength);
        ctx.stroke();

        ctx.restore();
    });
}

// Bind UI Listeners & WebSocket Response
function initSimulator() {
    ['thumb', 'index', 'middle', 'ring', 'little'].forEach((finger, i) => {
        const slider = document.getElementById(`slider-${finger}`);
        if (slider) {
            slider.addEventListener('input', (e) => {
                sensorState.flex[i] = parseFloat(e.target.value);
                const label = document.getElementById(`val-${finger}`);
                if (label) label.textContent = (sensorState.flex[i] * 100).toFixed(0) + '%';
                drawHand();
                sendSensorFrame();
            });
        }
    });

    ['ax', 'ay', 'az'].forEach(axis => {
        const slider = document.getElementById(`slider-${axis}`);
        if (slider) {
            slider.addEventListener('input', (e) => {
                sensorState.accel[axis[1]] = parseFloat(e.target.value);
                const label = document.getElementById(`val-${axis}`);
                if (label) label.textContent = sensorState.accel[axis[1]].toFixed(2) + 'g';
                sendSensorFrame();
            });
        }
    });

    const streamBtn = document.getElementById('btn-toggle-stream');
    if (streamBtn) {
        streamBtn.addEventListener('click', toggleStream);
    }

    // Auto-start streaming on simulator page
    toggleStream();
    updateSlidersFromState();

    // Listen for AI pipeline feedback on the simulator page
    if (window.signGloveSocket) {
        window.signGloveSocket.on('gestureEvent', (event) => {
            const predLabel = document.getElementById('predicted-gesture-label');
            const predConf = document.getElementById('predicted-confidence-bar');
            const predConfText = document.getElementById('predicted-confidence-text');

            if (predLabel) {
                predLabel.textContent = event.displayLabel || event.gesture;
                predLabel.style.color = event.stable ? '#10b981' : '#1976d2';
            }
            if (predConf) {
                const pct = Math.round(event.confidence * 100);
                predConf.style.width = pct + '%';
            }
            if (predConfText) {
                predConfText.textContent = Math.round(event.confidence * 100) + '%';
            }
        });
    }
}

if (document.readyState === 'loading') {
    window.addEventListener('DOMContentLoaded', initSimulator);
} else {
    initSimulator();
}
