# Bharat Battle Royale — Opening & Running in Unreal Engine 5.9

## 1. Prerequisites (Windows PC)

To open, compile, and run **Bharat Battle Royale** as a native Unreal Engine 5.9 game on your Windows PC, ensure your system meets the following requirements:

- **Operating System:** Windows 10 / 11 64-bit (DirectX 12 capable GPU, e.g. NVIDIA RTX series).
- **Game Engine:** **Unreal Engine 5.9** (installed via Epic Games Launcher).
- **Build Tools:** **Visual Studio 2022 Community / Professional** with the following workloads installed:
  - *Game development with C++*
  - *Desktop development with C++*
  - MSVC v143 build tools & Windows 10/11 SDK.
- **Android Development (Optional for Android export):** Android Studio with Android SDK 35, NDK 26+, and JDK 17 (configured via Unreal Engine Turnkey).

---

## 2. Step-by-Step Instructions

### Step 1: Clone / Extract Project
Ensure you have checked out or extracted the project folder onto your local Windows machine, specifically ensuring the root directory contains:
`unreal_project/BharatBattleRoyale.uproject`

### Step 2: Generate Visual Studio Project Files
1. Right-click on **`BharatBattleRoyale.uproject`**.
2. Select **"Generate Visual Studio project files"**.
3. *Alternative (Command Prompt):*
   ```cmd
   "C:\Program Files\Epic Games\UE_5.9\Engine\Binaries\DotNET\UnrealBuildTool\UnrealBuildTool.exe" -projectfiles -project="C:\PathTo\unreal_project\BharatBattleRoyale.uproject" -game -rocket -progress
   ```

### Step 3: Compile C++ Source Code
1. Double-click **`BharatBattleRoyale.sln`** to open Visual Studio 2022.
2. Set the build configuration to **Development Editor** and platform to **Win64**.
3. Right-click the **BharatBattleRoyale** project in Solution Explorer and select **Build** (or press `Ctrl+Shift+B`).
4. Wait for successful compilation (`0 errors`).

### Step 4: Open in Unreal Editor 5.9
1. Double-click **`BharatBattleRoyale.uproject`**.
2. Unreal Editor 5.9 will load the project with the C++ modules loaded.

### Step 5: Initialize Python Editor Setup (Maps & DataTables)
To generate all 5 master maps (`L_Splash`, `L_MainMenu`, `L_Loading`, `L_TrainingArena`, `L_BharatOpenWorld`), Enhanced Input mappings, and DataTables:
1. In Unreal Editor, open **Tools → Execute Python Script**.
2. Select **`unreal_project/Content/Python/run_all_editor_setup.py`**.
3. Check **`Saved/Reports/BharatEditorSetupReport.json`** for a 0-error confirmation.

### Step 6: Play In Editor (PIE)
1. Open **`/Game/Maps/L_TrainingArena`** or **`/Game/Maps/L_BharatOpenWorld`**.
2. Click the green **Play** button in the editor toolbar.
3. Use WASD / Left Joystick to move, Mouse / Right Joystick to look, Space to jump, Shift to sprint, C to slide, E to vault/climb, and F to drop from the aircraft carrier.

---

## 3. Packaging Builds

### Windows PC Standalone Build
1. In Unreal Editor, go to **Platforms → Windows → Package Project**.
2. Select your destination directory and click **Package**.

### Android APK Build
1. Go to **Platforms → Android → Package Project**.
2. Ensure Android SDK/NDK paths are correctly configured under **Project Settings → Android SDK**.
3. Select **ASTC** texture compression for modern Android devices.
