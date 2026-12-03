# SignGlove: Edge AI Smart Sign Language Translation System

SignGlove is an assistive cyber-physical system designed to empower speech- and hearing-impaired people with seamless two-way vocal communication. It captures hand shape and spatial motion via five flex sensors and an MPU6050 6-axis IMU, translates gestures into spoken words and constructed sentences, and transcribes spoken responses from conversation partners.

---

## 🏗️ Architectural Overview & Two Recognition Modes

```
+-------------------------------------------------------------+
|        Data Source (Unified SensorDataSource Contract)      |
|  [ Virtual Glove Simulator ]  or  [ ESP32 Hardware DevKit ] |
+-------------------------------------------------------------+
                               |
               Raw RFC 6455 WebSocket (/ws/sensors)
                               |
                               v
+-------------------------------------------------------------+
|                Spring Boot 3.3.x Backend                     |
|                                                             |
|  [SOFTWARE MODE]                                            |
|   Raw Frames -> EMA Filter -> Feature Extraction            |
|              -> Decision Tree / KNN -> Stability & Cooldown |
|                                                             |
|  [EDGE AI MODE]                                             |
|   ESP32 Local C++ Classifier -> Direct Gesture Event Gate   |
|                                                             |
|  [Sentence Builder State Machine]                           |
|  [MySQL 8 Persistence & Spring Security Auth]               |
+-------------------------------------------------------------+
                               |
              Bidirectional Event Broadcast
                               |
                               v
+-------------------------------------------------------------+
|                      Thymeleaf Web UI                       |
|   Dashboard | Live Translation | Simulator | Learning Mode  |
|   Emergency | TTS Audio Engine | STT Microphone Transcriber |
+-------------------------------------------------------------+
```

### Decoupled Data Source Design
Switching from the **Virtual Glove Simulator** to the physical **ESP32 DevKit** requires **zero rewrites** of the database, frontend, sentence builder, or ML pipeline. Both sources feed through the identical `SensorDataSource` interface and connect to `ws://localhost:8080/ws/sensors`.

---

## 📜 Shared JSON Message Contracts (v1.0)

### 1. Raw Sensor Frame (`SENSOR_FRAME`)
Sent at 20–50 Hz in Software Mode:
```json
{
  "version": "1.0",
  "type": "SENSOR_FRAME",
  "deviceId": "SIMULATOR_GLOVE_01",
  "source": "SIMULATED",
  "timestamp": 1732641200123,
  "flex": [0.10, 0.10, 0.10, 0.10, 0.10],
  "accel": { "x": 0.05, "y": 0.95, "z": 0.20 },
  "gyro": { "x": 0.0, "y": 0.0, "z": 0.0 }
}
```

### 2. Recognized Gesture Event (`GESTURE_EVENT`)
Emitted by the backend or sent directly by ESP32 in Edge AI Mode:
```json
{
  "version": "1.0",
  "type": "GESTURE_EVENT",
  "deviceId": "ESP32_GLOVE_01",
  "source": "EDGE_AI",
  "timestamp": 1732641200185,
  "gesture": "HELLO",
  "confidence": 0.94,
  "stable": true
}
```

### 3. Device Status (`DEVICE_STATUS`)
```json
{
  "version": "1.0",
  "type": "DEVICE_STATUS",
  "deviceId": "ESP32_GLOVE_01",
  "source": "HARDWARE",
  "status": "CONNECTED",
  "batteryPercent": 95,
  "mode": "SOFTWARE"
}
```

---

## 🛠️ Hardware Wiring Specification (ESP32 DevKit)

| Sensor Channel | ESP32 GPIO Pin | Bus / Type | Notes |
| :--- | :--- | :--- | :--- |
| **Thumb Flex** | GPIO 36 (SENSOR_VP) | ADC1_CH0 | 10K divider at 3.3V |
| **Index Flex** | GPIO 39 (SENSOR_VN) | ADC1_CH3 | 10K divider at 3.3V |
| **Middle Flex**| GPIO 34 | ADC1_CH6 | 10K divider at 3.3V |
| **Ring Flex**  | GPIO 35 | ADC1_CH7 | 10K divider at 3.3V |
| **Little Flex**| GPIO 32 | ADC1_CH4 | 10K divider at 3.3V |
| **MPU6050 SDA**| GPIO 21 | I2C Data | 3.3V pull-up |
| **MPU6050 SCL**| GPIO 22 | I2C Clock| 3.3V pull-up |

> ⚠️ **Critical Rule**: Always use **ADC1** pins for flex sensors. ADC2 is hardware-disabled on the ESP32 while Wi-Fi is active. Never power sensors at 5V.

---

## 🌐 14 Complete Website Modules

1. **Home Page (`/`)**: Project overview, hardware architecture, feature showcase, and access CTAs.
2. **Registration (`/register`)**: Account creation with Bean Validation and BCrypt password encryption.
3. **Login (`/login`)**: Secure login with error messaging and session fixation protection.
4. **Dashboard (`/dashboard`)**: KPI metric cards, connection status pills, recent translation records, and quick links.
5. **Live Translation (`/translate`)**: Real-time gesture word display, confidence bar, stability gate badge, and sentence builder board.
6. **Virtual Glove Simulator (`/simulator`)**: 5 flex sliders, 3-axis MPU6050 controls, 2D interactive canvas hand, 8 realistic preset injections with noise, and 25 Hz streaming toggle.
7. **Learning Mode (`/learning`)**: Gesture academy catalogue, expected finger poses, interactive practice scoring, and trial history.
8. **Communication (`/communication`)**: Two-way assistive suite: Web Speech API Text-to-Speech synthesis and Speech-to-Text microphone transcription.
9. **Emergency Assistance (`/emergency`)**: High-contrast, one-tap emergency buttons (`HELP`, `MEDICAL HELP`, `NEED WATER`, `STOP`) with audio alerts and safety disclaimers.
10. **Translation History (`/history`)**: Filterable table of past words and sentences, timestamps, confidence scores, and deletion.
11. **AI Analytics (`/analytics`)**: Model benchmark holdout evaluation (Confusion Matrix, Precision, Recall, F1) labeled *"simulated-data performance"*, plus C++ header exporter.
12. **Device Monitoring (`/device`)**: Hardware connection telemetry, battery levels, ping latency, and GPIO pinout map.
13. **Profile & Settings (`/settings`)**: Profile details, language, TTS voice parameters, recognition mode, and confidence threshold.
14. **Admin Dashboard (`/admin`)**: Extensible vocabulary management (add gestures to database without coding) and user account controls.

---

## 🚀 Prerequisites & Installation

### Requirements
- **Java**: OpenJDK 17 or higher (Java 21/25 supported)
- **Maven**: Version 3.8+ (or Eclipse / IntelliJ Maven integration)
- **MySQL**: Version 8.x running on `localhost:3306`

### Database Setup
1. Open MySQL workbench or terminal and run:
   ```sql
   CREATE DATABASE IF NOT EXISTS signglove_db;
   ```
2. The initial tables and seed data will be created automatically via JPA and `database/schema.sql`.
3. Default credentials in `src/main/resources/application.properties`:
   - Username: `root`
   - Password: `root` *(Change if your local MySQL uses a different password)*

### Running with Maven / Command Line
```bash
mvn clean spring-boot:run
```

### Running with Eclipse
1. Open Eclipse -> **File** -> **Import** -> **Existing Maven Projects**.
2. Browse to `c:\Users\HI\Desktop\SignGlove` and click **Finish**.
3. Right-click on project -> **Run As** -> **Spring Boot App** (or run `SignGloveApplication.java`).

### Default Pre-Seeded Accounts
- **Admin**: `admin` / `admin123` (Access to `/admin` dashboard)
- **User**: `user` / `user123` (Access to standard translation features)

---

## 🧪 Verification & Testing Workflow

1. Open `http://localhost:8080` in your web browser.
2. Sign in with `user` / `user123`.
3. Open `http://localhost:8080/simulator` in one window and `http://localhost:8080/translate` in another.
4. On the **Simulator** page, click any gesture preset (e.g., **Hello**, **Water**, or **Stop**).
5. Watch the **Live Translation** page immediately receive the raw frame, classify it in the Java backend, pass the stability filter, and append the word to the **Constructed Sentence** board.
6. Click **Speak Aloud** to test browser Text-to-Speech synthesis.
7. Click **Save to History** and verify the entry in `/history`.
8. Navigate to `/analytics` and click **Export C++ Header for ESP32** to download `gesture_model.h` ready for your microcontroller.
