# Detection App (Palm & Finger Capture)

A native Android application designed for high-quality palm and finger biometric capture, featuring real-time quality analysis, simulated minutiae validation, and comprehensive result reporting with location metadata.

## 🚀 Tech Stack

- **Language:** Kotlin
- **Architecture:** MVVM with Clean Architecture principles.
- **UI Framework:** Android ViewBinding, Navigation Component, Material Design.
- **Camera:** CameraX (Core, Camera2, Lifecycle, View).
- **ML & CV:** 
  - **MediaPipe Tasks Vision:** Hand Landmarker for real-time hand tracking and handedness detection.
  - **OpenCV:** Advanced image processing for quality analysis (blur, luminosity).
- **Dependency Injection:** Hilt (Dagger Hilt).
- **Database:** Room Persistence Library for local history and metadata storage.
- **Networking/Async:** Kotlin Coroutines and Flow.
- **Location:** Google Play Services Location (FusedLocationProviderClient) for geotagging captures.
- **Logging:** Timber.

## 📁 Project Structure

```text
com.crazycoderz.detectionapp
├── camera        # CameraX configuration, lifecycle management, and frame analysis dispatchers.
├── core          # Base Fragment/Activity, DI modules, and common utilities.
├── data          # Data layer: Room DB, DAOs, and Repository implementations.
├── detection     # MediaPipe integration, Blur/Luminosity analyzers, and dorsal-side heuristics.
├── domain        # Business logic: Domain models and Repository interfaces.
├── location      # LocationResolver for fetching current/last known coordinates and geocoding.
├── matching      # Logic for validating finger captures against enrolled palm metadata.
├── overlay       # Custom UI components for real-time camera guidance (guidelines, boxes).
├── storage       # ImageStorageManager for Scoped Storage (MediaStore) image and JSON saving.
├── ui            # UI Layer: Activities, Fragments (Camera, Result, History), and ViewModels.
└── utils         # Extension functions and helper classes.
```

## 🔄 Application Flow

1.  **Permissions:** Upon launch, the app requests Camera and Location permissions.
2.  **Palm Enrollment:** 
    - The `CameraFragment` guides the user to place their palm within the guide.
    - Real-time analyzers check for **Luminosity** (auto-adjusting exposure) and **Blur**.
    - **HandDetectionManager** (MediaPipe) identifies the hand, side (Palm vs. Dorsal), and handedness (Left vs. Right).
    - Once a high-quality frame is detected, the palm is captured and saved.
3.  **Finger Capture Sequence:**
    - The app prompts for five fingers in sequence: Thumb, Index, Middle, Ring, and Little.
    - Each finger is analyzed for quality and matched against the enrolled palm to ensure consistency.
4.  **Data Persistence:**
    - Images are saved to `Pictures/Finger Data` with a specific naming convention: `{HandType}_Hand_{timestamp}.jpg`.
    - Session metadata (including location, camera specs, and quality scores) is saved to the Room database and as a JSON file in `Documents/Finger Data`.
5.  **Results & History:**
    - The `ResultFragment` displays a summary of the capture session.
    - The `HistoryFragment` allows users to browse and search past capture sessions.

## 🛠️ Build & Setup

1.  **SDK Path:** Ensure your `local.properties` file has the correct Android SDK path:
    ```properties
    sdk.dir=/path/to/your/android/sdk
    ```
2.  **Build:**
    ```bash
    ./gradlew assembleDebug
    ```
3.  **Test:**
    ```bash
    ./gradlew testDebugUnitTest
    ```

## 📝 Quality Metrics Reported

- **Luminosity Score:** Average brightness of the frame.
- **Blur Score:** Laplacian variance-based sharpness detection.
- **Camera Specs:** Lens aperture, focal length, and ISO.
- **Location:** Detailed address (City, State, Country) and Lat/Long coordinates.
- **Handedness:** Verification of Left/Right hand.
