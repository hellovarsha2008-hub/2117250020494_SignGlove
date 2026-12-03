/**
 * ===================================================================
 * SignGlove ESP-32S Firmware (Calibrated + Auto I2C 0x68/0x69)
 * ===================================================================
 * Sensors:
 *   - 5x Flex Sensors on ADC1:
 *       Thumb:  GPIO 36 (SVP / VP)
 *       Index:  GPIO 39 (SVN / VN)
 *       Middle: GPIO 34 (IO34)
 *       Ring:   GPIO 35 (IO35)
 *       Little: GPIO 32 (IO32)
 *   - MPU6050 Accelerometer/Gyroscope on I2C:
 *       SDA:    GPIO 21 (IO21)
 *       SCL:    GPIO 22 (IO22)
 * ===================================================================
 */

#include <WiFi.h>
#include <WebSocketsClient.h>
#include <Wire.h>
#include <ArduinoJson.h>
#include <math.h>

// Set to true for 1-flex-sensor demo on SVP (GPIO 36); false when all 5 flex sensors are wired
#define SINGLE_FLEX_DEMO true

struct PredictionResult {
    const char* label;
    float confidence;
};

inline PredictionResult classifyGesture(const float f[11]) {
    float thumb  = f[0];
    float index  = f[1];
    float middle = f[2];
    float ring   = f[3];
    float little = f[4];
    float ax     = f[5];
    float ay     = f[6];
    float az     = f[7];
    float pitch  = f[9];
    float roll   = f[10];

    if (index < 0.38f && middle < 0.38f && ring < 0.38f && thumb > 0.48f && little > 0.48f) {
        return {"WATER", 0.94f};
    }
    if (index > 0.55f && middle > 0.55f && ring > 0.55f) {
        if (thumb < 0.42f && ay > 0.65f) return {"HELP", 0.95f};
        if (thumb > 0.55f && (az > 0.40f || pitch > 15.0f)) return {"YES", 0.93f};
        return {"YES", 0.80f};
    }
    if (index > 0.50f && middle > 0.50f && ring < 0.35f && little < 0.35f) {
        return {"NO", 0.94f};
    }
    if (thumb < 0.40f && index < 0.40f && middle < 0.40f && ring < 0.40f && little < 0.40f) {
        if (az > 0.60f && ay < 0.55f) return {"STOP", 0.96f};
        if (ax > 0.25f || az < -0.15f || pitch < -10.0f) return {"THANK_YOU", 0.93f};
        if (ax > 0.18f && ay > 0.60f) return {"GOODBYE", 0.92f};
        if (ay > 0.65f) return {"HELLO", 0.95f};
    }
    return {"UNKNOWN", 0.40f};
}

const char* WIFI_SSID     = "RIT HOSTEL";
const char* WIFI_PASSWORD = "rit#1432";
const char* WS_HOST       = "172.15.14.70";
const int   WS_PORT       = 8080;
const char* WS_PATH       = "/ws/sensors";

const int PIN_FLEX_THUMB  = 36;
const int PIN_FLEX_INDEX  = 39;
const int PIN_FLEX_MIDDLE = 34;
const int PIN_FLEX_RING   = 35;
const int PIN_FLEX_LITTLE = 32;

// Calibrated per finger: straightVal -> bentVal (supports both rising and falling dividers)
int flexMin[5] = {640, 670, 860, 820, 1850}; // straight
int flexMax[5] = {480, 420, 920, 875, 3800}; // bent

String currentMode = "SOFTWARE";

WebSocketsClient webSocket;
bool wsInitialized = false;
unsigned long lastWifiRetry = 0;
unsigned long lastSampleTime = 0;
unsigned long lastPrintTime = 0;
const unsigned long SAMPLE_INTERVAL_MS = 40; // 25 Hz

float smoothedFlex[5] = {0.0f, 0.0f, 0.0f, 0.0f, 0.0f};
const float EMA_ALPHA = 0.30f;

int mpuAddr = 0x68;
bool mpuConnected = false;

void initMPU6050() {
  Wire.begin(21, 22);
  // Try both 0x68 (AD0=GND) and 0x69 (AD0=VCC)
  int candidates[2] = {0x68, 0x69};
  for (int i = 0; i < 2; i++) {
    Wire.beginTransmission(candidates[i]);
    Wire.write(0x6B);
    Wire.write(0);
    if (Wire.endTransmission(true) == 0) {
      mpuAddr = candidates[i];
      mpuConnected = true;
      Serial.printf("[MPU6050] Detected and initialized at 0x%02X (SDA=21, SCL=22).\n", mpuAddr);
      return;
    }
  }
  mpuConnected = false;
  Serial.println("[MPU6050] WARNING: Not detected at 0x68 or 0x69! Check VCC=3V3, GND, SDA=IO21, SCL=IO22.");
}

void readMPU6050(float &ax, float &ay, float &az, float &gx, float &gy, float &gz) {
  if (!mpuConnected) {
    ax = 0.0f; ay = 0.95f; az = 0.20f;
    gx = 0.0f; gy = 0.0f;  gz = 0.0f;
    return;
  }

  Wire.beginTransmission(mpuAddr);
  Wire.write(0x3B);
  Wire.endTransmission(false);
  uint8_t received = Wire.requestFrom(mpuAddr, 14, true);
  if (received < 14) {
    ax = 0.0f; ay = 0.95f; az = 0.20f;
    gx = 0.0f; gy = 0.0f;  gz = 0.0f;
    return;
  }

  int16_t rawAx = Wire.read() << 8 | Wire.read();
  int16_t rawAy = Wire.read() << 8 | Wire.read();
  int16_t rawAz = Wire.read() << 8 | Wire.read();
  int16_t rawTemp = Wire.read() << 8 | Wire.read();
  int16_t rawGx = Wire.read() << 8 | Wire.read();
  int16_t rawGy = Wire.read() << 8 | Wire.read();
  int16_t rawGz = Wire.read() << 8 | Wire.read();

  ax = (float)rawAx / 16384.0f;
  ay = (float)rawAy / 16384.0f;
  az = (float)rawAz / 16384.0f;
  gx = (float)rawGx / 131.0f;
  gy = (float)rawGy / 131.0f;
  gz = (float)rawGz / 131.0f;
}

float normalizeFlex(int raw, int straightVal, int bentVal) {
  if (bentVal == straightVal) return 0.0f;
  float norm = (float)(raw - straightVal) / (float)(bentVal - straightVal);
  if (norm < 0.0f) norm = 0.0f;
  if (norm > 1.0f) norm = 1.0f;
  return norm;
}

void webSocketEvent(WStype_t type, uint8_t * payload, size_t length) {
  switch (type) {
    case WStype_DISCONNECTED:
      Serial.println("[WS] Disconnected from SignGlove Backend.");
      break;
    case WStype_CONNECTED:
      Serial.println("[WS] Connected to SignGlove Backend!");
      webSocket.sendTXT("{\"type\":\"DEVICE_STATUS\",\"deviceId\":\"ESP32_GLOVE_01\",\"source\":\"HARDWARE\",\"status\":\"CONNECTED\",\"batteryPercent\":95,\"mode\":\"SOFTWARE\"}");
      break;
    case WStype_TEXT:
      // Only log stable gesture detections so Serial Monitor stays clean
      if (strstr((const char*)payload, "\"stable\":true") != nullptr) {
        Serial.printf("[WS] Stable Gesture: %s\n", payload);
      }
      break;
    default:
      break;
  }
}

void setup() {
  Serial.begin(115200);
  delay(800);
  Serial.println("\n--- Starting SignGlove ESP-32S ---");

  pinMode(PIN_FLEX_THUMB, INPUT);
  pinMode(PIN_FLEX_INDEX, INPUT);
  pinMode(PIN_FLEX_MIDDLE, INPUT);
  pinMode(PIN_FLEX_RING, INPUT);
  pinMode(PIN_FLEX_LITTLE, INPUT);
  analogReadResolution(12);

  initMPU6050();

  Serial.print("Connecting to Wi-Fi: ");
  Serial.println(WIFI_SSID);
  WiFi.mode(WIFI_STA);
  WiFi.disconnect(true);
  delay(100);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  unsigned long wifiStart = millis();
  while (WiFi.status() != WL_CONNECTED && (millis() - wifiStart < 10000)) {
    delay(500);
    Serial.print(".");
  }
  if (WiFi.status() == WL_CONNECTED) {
    Serial.println("\nWiFi connected! ESP32 IP: " + WiFi.localIP().toString());
    Serial.printf("Connecting WebSocket to ws://%s:%d%s\n", WS_HOST, WS_PORT, WS_PATH);
    webSocket.begin(WS_HOST, WS_PORT, WS_PATH);
    webSocket.onEvent(webSocketEvent);
    webSocket.setReconnectInterval(3000);
    wsInitialized = true;
  } else {
    Serial.println("\n[WiFi] Timeout after 10s (will retry in background).");
  }
}

void loop() {
  unsigned long now = millis();
  if (WiFi.status() == WL_CONNECTED) {
    if (!wsInitialized) {
      Serial.println("\n[WiFi] Reconnected! ESP32 IP: " + WiFi.localIP().toString());
      webSocket.begin(WS_HOST, WS_PORT, WS_PATH);
      webSocket.onEvent(webSocketEvent);
      webSocket.setReconnectInterval(3000);
      wsInitialized = true;
    }
    webSocket.loop();
  } else if (now - lastWifiRetry >= 8000) {
    lastWifiRetry = now;
    WiFi.begin(WIFI_SSID, WIFI_PASSWORD);
  }

  if (now - lastSampleTime >= SAMPLE_INTERVAL_MS) {
    lastSampleTime = now;

    int raw0 = analogRead(PIN_FLEX_THUMB);
    int raw1 = analogRead(PIN_FLEX_INDEX);
    int raw2 = analogRead(PIN_FLEX_MIDDLE);
    int raw3 = analogRead(PIN_FLEX_RING);
    int raw4 = analogRead(PIN_FLEX_LITTLE);

    float flex[5];

#if SINGLE_FLEX_DEMO
    // Active single flex sensor is on P34 (GPIO 34 -> raw2)
    smoothedFlex[0] = EMA_ALPHA * normalizeFlex(raw2, flexMin[2], flexMax[2]) + (1.0f - EMA_ALPHA) * smoothedFlex[0];
    flex[0] = smoothedFlex[0];
    flex[1] = flex[0];
    flex[2] = flex[0];
    flex[3] = flex[0];
    flex[4] = flex[0];
#else
    smoothedFlex[1] = EMA_ALPHA * normalizeFlex(raw1, flexMin[1], flexMax[1]) + (1.0f - EMA_ALPHA) * smoothedFlex[1];
    smoothedFlex[2] = EMA_ALPHA * normalizeFlex(raw2, flexMin[2], flexMax[2]) + (1.0f - EMA_ALPHA) * smoothedFlex[2];
    smoothedFlex[3] = EMA_ALPHA * normalizeFlex(raw3, flexMin[3], flexMax[3]) + (1.0f - EMA_ALPHA) * smoothedFlex[3];
    smoothedFlex[4] = EMA_ALPHA * normalizeFlex(raw4, flexMin[4], flexMax[4]) + (1.0f - EMA_ALPHA) * smoothedFlex[4];
    flex[1] = smoothedFlex[1];
    flex[2] = smoothedFlex[2];
    flex[3] = smoothedFlex[3];
    flex[4] = smoothedFlex[4];
#endif

    float ax, ay, az, gx, gy, gz;
    readMPU6050(ax, ay, az, gx, gy, gz);

    if (now - lastPrintTime >= 500) {
      lastPrintTime = now;
      Serial.printf("ADC=[%d,%d,%d,%d,%d] | Norm0=%.2f | MPU=%s (%.2f,%.2f,%.2f) | WS=%s\n",
                    raw0, raw1, raw2, raw3, raw4, flex[0],
                    mpuConnected ? "OK" : "NO", ax, ay, az,
                    webSocket.isConnected() ? "OK" : "WAIT");
    }

    if (currentMode == "SOFTWARE") {
      StaticJsonDocument<384> doc;
      doc["version"] = "1.0";
      doc["type"] = "SENSOR_FRAME";
      doc["deviceId"] = "ESP32_GLOVE_01";
      doc["source"] = "HARDWARE";
      doc["timestamp"] = now;

      JsonArray flexArr = doc.createNestedArray("flex");
      for (int i = 0; i < 5; i++) flexArr.add(flex[i]);

      JsonObject accelObj = doc.createNestedObject("accel");
      accelObj["x"] = ax;
      accelObj["y"] = ay;
      accelObj["z"] = az;

      JsonObject gyroObj = doc.createNestedObject("gyro");
      gyroObj["x"] = gx;
      gyroObj["y"] = gy;
      gyroObj["z"] = gz;

      String output;
      serializeJson(doc, output);
      webSocket.sendTXT(output);

    } else if (currentMode == "EDGE_AI") {
      float features[11];
      for (int i = 0; i < 5; i++) features[i] = flex[i];
      features[5] = ax;
      features[6] = ay;
      features[7] = az;
      features[8] = sqrt(ax * ax + ay * ay + az * az);
      features[9] = atan2(-ax, sqrt(ay * ay + az * az)) * 180.0f / 3.14159265f;
      features[10] = atan2(ay, az) * 180.0f / 3.14159265f;

      PredictionResult result = classifyGesture(features);

      if (String(result.label) != "UNKNOWN" && result.confidence >= 0.75f) {
        StaticJsonDocument<256> doc;
        doc["version"] = "1.0";
        doc["type"] = "GESTURE_EVENT";
        doc["deviceId"] = "ESP32_GLOVE_01";
        doc["source"] = "EDGE_AI";
        doc["timestamp"] = now;
        doc["gesture"] = result.label;
        doc["confidence"] = result.confidence;
        doc["stable"] = true;

        String output;
        serializeJson(doc, output);
        webSocket.sendTXT(output);
      }
    }
  }
}
