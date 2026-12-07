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
#include <WebServer.h>
#include <Preferences.h>
#include <WebSocketsClient.h>
#include <Wire.h>
#include <ArduinoJson.h>
#include <math.h>

// Set to false to read all wired flex sensors (Index, Ring, Little, etc.)
#define SINGLE_FLEX_DEMO false

struct PredictionResult {
    const char* label;
    float confidence;
};

inline PredictionResult classifyGesture(const float f[11]) {
    float index  = f[1];
    float ring   = f[3];
    float little = f[4];

    // 1. YES: Bend Index finger (or closed fist)
    if (index > 0.55f) {
        return {"YES", 0.95f};
    }
    // 2. HELP: Bend Little or Ring finger (Index straight)
    if (little > 0.55f || ring > 0.55f) {
        return {"HELP", 0.94f};
    }
    // 3. HELLO: Open hand (all straight)
    if (index < 0.45f && ring < 0.45f && little < 0.45f) {
        return {"HELLO", 0.95f};
    }
    return {"UNKNOWN", 0.40f};
}

// Default fallback credentials (overridden by saved Wi-Fi Portal settings in flash)
String wifiSsid = "RIT HOSTEL";
String wifiPass = "rit#1432";
String wsHost   = "172.15.14.70";
const int   WS_PORT = 8080;
const char* WS_PATH = "/ws/sensors";

Preferences prefs;
WebServer configServer(80);
bool apPortalActive = false;

const int PIN_FLEX_THUMB  = 36;
const int PIN_FLEX_INDEX  = 39;
const int PIN_FLEX_MIDDLE = 34;
const int PIN_FLEX_RING   = 35;
const int PIN_FLEX_LITTLE = 32;

// Auto-calibrated straight-hand baseline (sampled on boot)
int baseFlex[5] = {0, 0, 0, 0, 0};
const float BEND_DELTA = 80.0f; // ADC change from straight -> full bend (1.0)

float normalizeFromBaseline(int raw, int baseVal) {
  // Ignore disconnected/loose/shorted wires both at boot and mid-run
  if (baseVal < 20 || baseVal > 4050) return 0.0f;
  if (raw < 20 || raw > 4050) return 0.0f;
  float norm = fabs((float)raw - (float)baseVal) / BEND_DELTA;
  if (norm < 0.0f) norm = 0.0f;
  if (norm > 1.0f) norm = 1.0f;
  return norm;
}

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

void loadSavedWifi() {
  prefs.begin("signglove", true);
  String s = prefs.getString("ssid", "");
  String p = prefs.getString("pass", "");
  String h = prefs.getString("host", "");
  prefs.end();
  if (s.length() > 0) wifiSsid = s;
  if (p.length() > 0) wifiPass = p;
  if (h.length() > 0) wsHost   = h;
}

void saveWifiConfig(const String& s, const String& p, const String& h) {
  prefs.begin("signglove", false);
  prefs.putString("ssid", s);
  prefs.putString("pass", p);
  prefs.putString("host", h);
  prefs.end();
  wifiSsid = s;
  wifiPass = p;
  wsHost   = h;
}

void startConfigPortal() {
  if (apPortalActive) return;
  WiFi.mode(WIFI_AP_STA);
  WiFi.softAP("SignGlove-Setup");
  apPortalActive = true;

  configServer.on("/", HTTP_GET, []() {
    int n = WiFi.scanNetworks();
    String options = "";
    for (int i = 0; i < n; i++) {
      String ssid = WiFi.SSID(i);
      options += "<option value='" + ssid + "'>" + ssid + " (" + String(WiFi.RSSI(i)) + " dBm)</option>";
    }
    String html = "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'>"
      "<title>SignGlove Wi-Fi Setup</title>"
      "<style>body{font-family:sans-serif;max-width:420px;margin:24px auto;padding:16px;background:#f8fafc}"
      "input,select,button{width:100%;padding:10px;margin:6px 0 14px;box-sizing:border-box;border-radius:6px;border:1px solid #cbd5e1}"
      "button{background:#2563eb;color:#fff;border:none;font-weight:bold;cursor:pointer}</style></head><body>"
      "<h2>SignGlove Wi-Fi Setup</h2>"
      "<form method='POST' action='/save'>"
      "<label>Nearby Wi-Fi Networks</label><select onchange=\"document.getElementById('s').value=this.value\">"
      "<option value=''>-- Pick a network or type below --</option>" + options + "</select>"
      "<label>Wi-Fi Name (SSID)</label><input id='s' name='ssid' value='" + wifiSsid + "' required>"
      "<label>Wi-Fi Password</label><input name='pass' type='password' placeholder='Leave blank if open'>"
      "<label>Laptop IP (Backend Host)</label><input name='host' value='" + wsHost + "' required>"
      "<button type='submit'>Save &amp; Connect</button></form></body></html>";
    configServer.send(200, "text/html", html);
  });

  configServer.on("/save", HTTP_POST, []() {
    String s = configServer.arg("ssid");
    String p = configServer.arg("pass");
    String h = configServer.arg("host");
    saveWifiConfig(s, p, h);
    configServer.send(200, "text/html", "<h3>Saved! Connecting to " + s + "...</h3><p>You can close this page.</p>");
    delay(800);
    ESP.restart();
  });

  configServer.begin();
  Serial.println("\n[WiFi Portal] Connect to Wi-Fi 'SignGlove-Setup' and open http://192.168.4.1");
}

void handleSerialConfig() {
  if (!Serial.available()) return;
  String cmd = Serial.readStringUntil('\n');
  cmd.trim();
  if (cmd.startsWith("WIFI:")) {
    // Format: WIFI:MySSID,MyPassword,192.168.1.50
    String body = cmd.substring(5);
    int c1 = body.indexOf(',');
    int c2 = body.indexOf(',', c1 + 1);
    if (c1 > 0 && c2 > c1) {
      String s = body.substring(0, c1);
      String p = body.substring(c1 + 1, c2);
      String h = body.substring(c2 + 1);
      saveWifiConfig(s, p, h);
      Serial.println("[WiFi] Saved via Serial! Restarting...");
      delay(500);
      ESP.restart();
    } else {
      Serial.println("[WiFi] Use format: WIFI:SSID,PASSWORD,LAPTOP_IP");
    }
  } else if (cmd == "RESETWIFI") {
    prefs.begin("signglove", false);
    prefs.clear();
    prefs.end();
    Serial.println("[WiFi] Cleared saved Wi-Fi! Restarting...");
    delay(500);
    ESP.restart();
  }
}

void setup() {
  Serial.begin(115200);
  delay(800);
  Serial.println("\n--- Starting SignGlove ESP-32S ---");
  loadSavedWifi();

  pinMode(PIN_FLEX_THUMB, INPUT);
  pinMode(PIN_FLEX_INDEX, INPUT);
  pinMode(PIN_FLEX_MIDDLE, INPUT);
  pinMode(PIN_FLEX_RING, INPUT);
  pinMode(PIN_FLEX_LITTLE, INPUT);
  analogReadResolution(12);

  // Auto-calibrate straight-hand baseline (20 samples)
  long sums[5] = {0, 0, 0, 0, 0};
  for (int s = 0; s < 20; s++) {
    sums[0] += analogRead(PIN_FLEX_THUMB);
    sums[1] += analogRead(PIN_FLEX_INDEX);
    sums[2] += analogRead(PIN_FLEX_MIDDLE);
    sums[3] += analogRead(PIN_FLEX_RING);
    sums[4] += analogRead(PIN_FLEX_LITTLE);
    delay(20);
  }
  for (int i = 0; i < 5; i++) baseFlex[i] = (int)(sums[i] / 20);
  Serial.printf("Auto-calibrated straight baseline: [%d,%d,%d,%d,%d]\n",
                baseFlex[0], baseFlex[1], baseFlex[2], baseFlex[3], baseFlex[4]);

  initMPU6050();

  Serial.print("Connecting to Wi-Fi: ");
  Serial.println(wifiSsid);
  WiFi.mode(WIFI_STA);
  WiFi.disconnect(true);
  delay(100);
  WiFi.begin(wifiSsid.c_str(), wifiPass.c_str());
  unsigned long wifiStart = millis();
  while (WiFi.status() != WL_CONNECTED && (millis() - wifiStart < 10000)) {
    delay(500);
    Serial.print(".");
  }
  if (WiFi.status() == WL_CONNECTED) {
    Serial.println("\nWiFi connected! ESP32 IP: " + WiFi.localIP().toString());
    Serial.printf("Connecting WebSocket to ws://%s:%d%s\n", wsHost.c_str(), WS_PORT, WS_PATH);
    webSocket.begin(wsHost.c_str(), WS_PORT, WS_PATH);
    webSocket.onEvent(webSocketEvent);
    webSocket.setReconnectInterval(3000);
    wsInitialized = true;
  } else {
    Serial.println("\n[WiFi] Could not connect to '" + wifiSsid + "'. Starting setup portal...");
    startConfigPortal();
  }
}

void loop() {
  unsigned long now = millis();
  handleSerialConfig();
  if (apPortalActive) {
    configServer.handleClient();
  }

  if (WiFi.status() == WL_CONNECTED) {
    if (!wsInitialized) {
      Serial.println("\n[WiFi] Reconnected! ESP32 IP: " + WiFi.localIP().toString());
      webSocket.begin(wsHost.c_str(), WS_PORT, WS_PATH);
      webSocket.onEvent(webSocketEvent);
      webSocket.setReconnectInterval(3000);
      wsInitialized = true;
    }
    webSocket.loop();
  } else if (now - lastWifiRetry >= 10000) {
    lastWifiRetry = now;
    WiFi.begin(wifiSsid.c_str(), wifiPass.c_str());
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
    smoothedFlex[0] = EMA_ALPHA * normalizeFromBaseline(raw1, baseFlex[1]) + (1.0f - EMA_ALPHA) * smoothedFlex[0];
    flex[0] = smoothedFlex[0];
    flex[1] = flex[0];
    flex[2] = flex[0];
    flex[3] = flex[0];
    flex[4] = flex[0];
#else
    smoothedFlex[0] = EMA_ALPHA * normalizeFromBaseline(raw0, baseFlex[0]) + (1.0f - EMA_ALPHA) * smoothedFlex[0];
    smoothedFlex[1] = EMA_ALPHA * normalizeFromBaseline(raw1, baseFlex[1]) + (1.0f - EMA_ALPHA) * smoothedFlex[1];
    smoothedFlex[2] = EMA_ALPHA * normalizeFromBaseline(raw2, baseFlex[2]) + (1.0f - EMA_ALPHA) * smoothedFlex[2];
    smoothedFlex[3] = EMA_ALPHA * normalizeFromBaseline(raw3, baseFlex[3]) + (1.0f - EMA_ALPHA) * smoothedFlex[3];
    smoothedFlex[4] = EMA_ALPHA * normalizeFromBaseline(raw4, baseFlex[4]) + (1.0f - EMA_ALPHA) * smoothedFlex[4];
    flex[0] = smoothedFlex[0];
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
