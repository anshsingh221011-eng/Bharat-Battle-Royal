# Bharat Battle Royale — UE 5.9 Build Instructions (Windows PC & Android)

## 1. Prerequisites
1. **Unreal Engine 5.9** installed via Epic Games Launcher (or matching UE 5.9 source build registered in Windows).
   - Enable the **Android** target platform component inside the UE 5.9 installation options if packaging for Android.
2. **Visual Studio 2022** (Community / Professional / Enterprise) with workloads:
   - *Desktop development with C++*
   - *Game development with C++*
   - *MSVC v143 build tools* and *Windows 10/11 SDK* matching UE 5.9 requirements.
3. **Android Toolchain (only required for Android packaging):**
   - Install Android Studio / SDK / NDK / JDK version required by UE 5.9 using Epic's `SetupAndroid.bat` script located at:
     `<UE_5.9_Install>\Engine\Extras\Android\SetupAndroid.bat`
   - Set environment variables via the script (`ANDROID_HOME`, `NDKROOT`, `JAVA_HOME`).
4. **Git** (optional for pulling branch `ue59-build-repair`).

---

## 2. Clone or Switch to the Repair Branch
```powershell
git clone https://github.com/anshsingh221011-eng/Bharat-Battle-Royal.git
cd Bharat-Battle-Royal
git checkout ue59-build-repair
```

The native project root is:
```
unreal_project\BharatBattleRoyale.uproject
```

---

## 3. Generate Visual Studio Project Files
1. Navigate to `unreal_project\` in Windows Explorer.
2. Right-click **`BharatBattleRoyale.uproject`** → **Generate Visual Studio project files**.
   - Alternatively, from PowerShell (replace `<UE_5.9>` with your install path):
     ```powershell
     & "<UE_5.9>\Engine\Build\BatchFiles\Build.bat" -projectfiles -project="$PWD\unreal_project\BharatBattleRoyale.uproject" -game -engine -progress
     ```
3. Confirm **`unreal_project\BharatBattleRoyale.sln`** is generated without errors.

---

## 4. Build the Editor Target (`BharatBattleRoyaleEditor`)
### Option A: Visual Studio 2022
1. Open `unreal_project\BharatBattleRoyale.sln`.
2. Set configuration to **`Development Editor`** and platform to **`Win64`**.
3. Build solution (`Ctrl+Shift+B`) — target **`BharatBattleRoyaleEditor`**.

### Option B: Command Line (`UnrealBuildTool`)
```powershell
& "<UE_5.9>\Engine\Build\BatchFiles\Build.bat" BharatBattleRoyaleEditor Win64 Development -Project="$PWD\unreal_project\BharatBattleRoyale.uproject" -WaitMutex -FromMsBuild
```

Expected result: 0 compile errors and 0 UHT errors. (If any UE 5.9 preview API header difference appears, check `Saved/Logs/` and resolve against the installed UE 5.9 headers.)

---

## 5. First-Time Unreal Editor Setup & Map Generation
1. Double-click `unreal_project\BharatBattleRoyale.uproject` to launch Unreal Editor 5.9.
2. Verify all required plugins load cleanly (`EnhancedInput`, `CommonUI`, `PCG`, `Water`, `MetaSound`, `Niagara`, `OnlineSubsystemEOS`, `SocketSubsystemEOS`, and Editor-only Python/Automation plugins).
3. Run the master editor automation script inside Unreal Editor:
   - Open **Tools → Execute Python Script...**
   - Select `unreal_project/Content/Python/run_all_editor_setup.py`
   - This runs:
     - `bootstrap_project.py` (folders, Enhanced Input actions & `IMC_BharatDefault`, JSON DataTables)
     - `build_pbr_materials.py` (4 master materials with default Engine textures + 16 instances)
     - `build_training_map.py` (`L_TrainingArena`)
     - `build_open_world_map.py` (`L_BharatOpenWorld`)
     - Frontend maps (`L_Splash`, `L_MainMenu`, `L_Loading`)
     - `validate_project_assets.py` & `validate_collisions.py`
4. **Manual check after map generation:**
   - Open `L_TrainingArena` and inspect `WaterVolume_TrainingPool` (`PhysicsVolume` with `water_volume=True`). Ensure the brush bounds properly enclose the visible water pool area (see `UE59_KNOWN_ISSUES.md`).
   - Rebuild Navigation (`Build → Build Paths` / ensure `NavMeshBoundsVolume` generates a valid NavMesh).

---

## 6. Run Automation Tests (`Bharat.*`)
Inside Unreal Editor 5.9:
1. Open **Tools → Session Frontend → Automation**.
2. Filter for **`Bharat.`**.
3. Select all tests and click **Start Tests**.

Or headless via CLI:
```powershell
& "<UE_5.9>\Engine\Binaries\Win64\UnrealEditor-Cmd.exe" "$PWD\unreal_project\BharatBattleRoyale.uproject" -ExecCmds="Automation RunTests Bharat.; Quit" -NullRHI -Unattended -NoSound -TestExit="Automation Test Queue Empty" -ReportExportPath="$PWD\unreal_project\Saved\AutomationReports"
```

---

## 7. Run Static Python Validation Anytime
From repository root (works with or without Unreal Editor):
```powershell
python -m py_compile unreal_project\Content\Python\*.py
python unreal_project\Content\Python\validate_project_assets.py
python unreal_project\Content\Python\validate_collisions.py
```

---

## 8. Package for Windows PC & Android
### Windows PC (`Win64`)
In Unreal Editor: **Platforms → Windows → Package Project** (choose `Development` first, then `Shipping` after asset import).
Verify `WindowsServerEngine.ini` is only used for dedicated server builds (`bIsUsingP2PSockets=false`).

### Android (`ASTC`)
1. Verify `Config/Android/AndroidScalability.ini` keeps mobile Lumen & Virtual Shadow Maps disabled.
2. In Unreal Editor: **Platforms → Android → Package Project** (`ASTC`).
3. Deploy the generated `.apk` to a physical Android device to verify touch controls, performance, and rendering.

---

## 9. Optional: Configure Epic Online Services (EOS)
The EOS config sections are syntactically corrected for UE 5.9, but credentials (`ProductId`, `SandboxId`, `DeploymentId`, `ClientId`, `ClientSecret`) are intentionally empty. Before testing live EOS sessions or dedicated server matchmaking, fill your own Epic Developer Portal credentials in `Config/DefaultEngine.ini` under `[/Script/OnlineSubsystemEOS.EOSSettings]` and `[/Script/SocketSubsystemEOS.NetDriverEOS]` — **never commit live secrets to Git**.
