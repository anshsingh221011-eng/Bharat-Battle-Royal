# BUILD_INSTRUCTIONS.md — Bharat Battle Royale

## A. Android Playable Build (Built & Verified Here)
- **Prerequisites:** Android Studio Ladybug+ / JDK 17+ / Android SDK 37 (`minSdk 24`).
- **Build APK:**
  ```bash
  ./gradlew :app:assembleDebug
  ```
- **Run Automated Unit & Robolectric Tests:**
  ```bash
  ./gradlew :app:testDebugUnitTest
  ```
- **Install on Device / Emulator:**
  ```bash
  adb install -r app/build/outputs/apk/debug/app-debug.apk
  ```
- **Exact Build Status in This Environment:** Android Gradle Debug build verified via `compile_applet`. No Windows `.exe` generated.

## B. Companion Unreal Engine 5 Project (`/unreal_project/`)
> **NOT compiled in this container** because Unreal Engine 5 is not installed here.

### Required Workstation Setup
1. Install **Unreal Engine 5.4+** via Epic Games Launcher.
2. **Windows Target:** Install Visual Studio 2022 with *Desktop development with C++* and *Game development with C++*.
3. **Android Target:** Install Android Studio, NDK `r25b`/`r26b`, Android SDK API 34, and Java 17, then run `Engine/Extras/Android/SetupAndroid.bat` (or `.sh`).
4. Right-click `unreal_project/BharatBattleRoyale.uproject` -> **Generate Visual Studio project files**.
5. Build `BharatBattleRoyaleEditor` (`Development Editor` / `Win64`).
6. Open the project in UE5 Editor to author `L_MainMenu`, `L_TrainingArena`, and `EnhancedInput` assets (`IA_Move`, `IA_Look`, `IA_Jump`, `IA_Sprint`, `IA_CrouchSlide`, `IA_VaultClimb`).
7. Package via **Platforms -> Windows -> Package Project** or **Platforms -> Android (ASTC)**.
