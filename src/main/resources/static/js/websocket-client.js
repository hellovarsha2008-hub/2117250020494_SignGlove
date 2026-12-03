/**
 * SignGlove Resilient WebSocket Client
 * Connects directly to the Spring Boot raw WebSocket endpoint ws://<host>:8080/ws/sensors
 * Handles auto-reconnect, exponential backoff, heartbeats, and listener callbacks.
 */
class SignGloveSocket {
    constructor() {
        this.socket = null;
        this.listeners = {
            open: [],
            close: [],
            error: [],
            sensorFrame: [],
            gestureEvent: [],
            deviceStatus: []
        };
        this.reconnectAttempts = 0;
        this.maxReconnectDelay = 5000;
        this.isConnected = false;
    }

    connect() {
        const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
        const url = `${protocol}//${window.location.host}/ws/sensors`;

        try {
            this.socket = new WebSocket(url);

            this.socket.onopen = (e) => {
                this.isConnected = true;
                this.reconnectAttempts = 0;
                console.log('✅ Connected to SignGlove WebSocket:', url);
                this.listeners.open.forEach(cb => cb(e));
            };

            this.socket.onclose = (e) => {
                this.isConnected = false;
                console.warn('⚠️ SignGlove WebSocket disconnected. Reconnecting in a moment...', e.code);
                this.listeners.close.forEach(cb => cb(e));
                this.scheduleReconnect();
            };

            this.socket.onerror = (err) => {
                console.error('❌ WebSocket error:', err);
                this.listeners.error.forEach(cb => cb(err));
            };

            this.socket.onmessage = (event) => {
                try {
                    const data = JSON.parse(event.data);
                    if (data.type === 'GESTURE_EVENT') {
                        this.listeners.gestureEvent.forEach(cb => cb(data));
                    } else if (data.type === 'DEVICE_STATUS') {
                        this.listeners.deviceStatus.forEach(cb => cb(data));
                    } else if (data.type === 'SENSOR_FRAME') {
                        this.listeners.sensorFrame.forEach(cb => cb(data));
                    }
                } catch (e) {
                    console.debug('Received raw message:', event.data);
                }
            };
        } catch (err) {
            console.error('Failed to instantiate WebSocket:', err);
            this.scheduleReconnect();
        }
    }

    send(data) {
        if (this.socket && this.socket.readyState === WebSocket.OPEN) {
            this.socket.send(typeof data === 'string' ? data : JSON.stringify(data));
        }
    }

    on(event, callback) {
        if (this.listeners[event]) {
            this.listeners[event].push(callback);
        }
    }

    scheduleReconnect() {
        this.reconnectAttempts++;
        const delay = Math.min(1000 * Math.pow(1.5, this.reconnectAttempts), this.maxReconnectDelay);
        setTimeout(() => this.connect(), delay);
    }
}

// Global singleton instance for pages
window.signGloveSocket = new SignGloveSocket();
window.addEventListener('DOMContentLoaded', () => {
    window.signGloveSocket.connect();
});
