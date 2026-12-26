# Bharat Battle Royale — Forensic Project Audit: Web3D Preview 4.0 vs. Native Unreal Engine 5.9

This audit cleanly separates the **browser-based Web3D Preview 4.0** (inside `/app/`) from the **native Unreal Engine 5.9 C++ project** (inside `/unreal_project/`). Every claim below is backed by direct inspection of files on disk. **No Unreal Engine 5.9 compilation, UHT, PIE, or packaging has been executed**, because UE 5.9, `UnrealBuildTool`, `dotnet`, MSVC, and Clang are not installed in this Linux container.

---

## 1. Two Completely Separate Projects in This Workspace

| Dimension | Web3D Preview 4.0 (`/app/`) | Native Unreal Engine 5.9 (`/unreal_project/`) |
| :--- | :--- | :--- |
| **Role** | Optional visual prototype & Android Compose preview shell | **Primary native game project** |
| **Engine / Renderer** | **Three.js (WebGL / WebGL1 fallback)** bundled as `three.min.js` (**r160**, 655 KB) inside an **Android `WebView`** (`BharatThreeWebView.kt`) | **Unreal Engine 5.9** (Windows DX12 SM6 / DX11 SM5, Android Vulkan / OpenGL ES 3.2) |
| **Not Using** | Not Unreal Engine, not Babylon.js, not PlayCanvas | Not Three.js, not WebGL, not HTML/JS, not WebView |
| **Entry Point** | `app/src/main/assets/web3d/index.html` (`<title>Bharat Battle Royale — BHARAT WEB3D PREVIEW v4.0</title>`) loaded by `BharatThreeWebView.kt` line 371 (`file:///android_asset/web3d/index.html?...`) | `unreal_project/BharatBattleRoyale.uproject` (`"EngineAssociation": "5.9"`) |
| **Scripts / Source** | 6 JS files (`three.min.js`, `textures.js`, `character.js`, `world_builder.js`, `npcs.js`, `game.js`) + Kotlin/Jetpack Compose UI | **37 C++ files** (19 `.h` + 18 `.cpp`, 4,484 lines total), 2 `.Target.cs`, 1 `.Build.cs`, 7 UE Python editor scripts |
| **Legacy Dead Code Note** | Unused `BharatGlView.kt` / `BharatGlRenderer.kt` (OpenGL ES) still exist in `app/src/main/java/com/example/game/engine/` and are not referenced by `GameplayScreen.kt` or `CharacterScreen.kt`. `app/src/main/res/values/strings.xml:24` contains a stale note claiming OpenGL ES is the active renderer. | Clean separation — zero references to `web3d/` or Three.js. |
| **Status** | Kept untouched as an optional visual prototype. | Repaired & statically audited on Git branch `ue59-build-repair`. |

### Exact Evidence for Web3D Preview 4.0 Technology
- `app/src/main/assets/web3d/index.html`: line 6 (`BHARAT WEB3D PREVIEW v4.0`), line 141 (`#v3-watermark`), lines 198–203 loading local scripts `three.min.js`, `textures.js`, `character.js`, `world_builder.js`, `npcs.js`, `game.js`.
- `app/src/main/assets/web3d/three.min.js`: MIT header `Copyright 2010-2023 Three.js Authors`, deprecation banner referencing r150+/r160, internal revision constant `160` (`THREE.WebGLRenderer`, `THREE.ACESFilmicToneMapping`, `THREE.PCFSoftShadowMap`, `THREE.FogExp2`).
- `grep` across `app/src/main/assets/web3d/` returned **zero** matches for Babylon.js or PlayCanvas.
- `app/src/main/java/com/example/ui/screens/GameplayScreen.kt:223` and `CharacterScreen.kt:129` embed `BharatThreeWebView(...)` — the Android WebView wrapper loading the Three.js scene.

---

## 2. Does a Valid Native Unreal Engine 5.9 Project Exist?
**Yes (source-complete native UE 5.9 project, pending Windows build and binary asset generation/import).**

Evidence inside `/unreal_project/`:
- **Descriptor:** `unreal_project/BharatBattleRoyale.uproject` (`FileVersion: 3`, `EngineAssociation: "5.9"`, `TargetPlatforms: ["Windows", "Android"]`, runtime module `BharatBattleRoyale`).
- **Build & Target rules:**
  - `Source/BharatBattleRoyale.Target.cs` (`TargetType.Game`, `DefaultBuildSettings = Latest`, `IncludeOrderVersion = Latest`)
  - `Source/BharatBattleRoyaleEditor.Target.cs` (`TargetType.Editor`, `DefaultBuildSettings = Latest`, `IncludeOrderVersion = Latest`)
  - `Source/BharatBattleRoyale/BharatBattleRoyale.Build.cs` (24 public modules incl. `EnhancedInput`, `UMG`, `CommonUI`, `CommonInput`, `Niagara`, `OnlineSubsystemEOS`, `NavigationSystem`, `AIModule`; private `RenderCore`, `RHI`, plus `UnrealEd` under `Target.bBuildEditor`).
- **Plugins (14 enabled in `.uproject`):**
  - Multi-target: `EnhancedInput`, `CommonUI`, `PCG`, `Water`, `MetaSound`, `Niagara`, `OnlineSubsystem`, `OnlineSubsystemUtils`, `OnlineSubsystemEOS`, `SocketSubsystemEOS`.
  - Editor-only (`"TargetAllowList": ["Editor"]`): `PythonScriptPlugin`, `EditorScriptingUtilities`, `FunctionalTestingEditor`, `AutomationUtils`.
- **C++ Source (37 files, 4,484 lines):**
  - Gameplay & Movement: `BharatCharacter` (318 h / 942 cpp), `BharatAnimInstance`, `BharatAircraft`, `BharatTrainingCourse`, `BharatModularBuilding`, `BharatAtmosphereManager`.
  - Core Framework: `BharatBattleRoyale`, `BharatGameInstance`, `BharatGameMode`, `BharatGameState`, `BharatPlayerController`, `BharatPlayerState`, `BharatTypes`, `BharatDataAssets`, `BharatSaveGame`.
  - Subsystems & UI: `BharatAudioSubsystem`, `BharatSessionSubsystem`, `BharatSettingsSubsystem`, `BharatUIRootWidget`.
  - Automation Tests: `Private/Tests/BharatAutomationTests.cpp` (12 `IMPLEMENT_SIMPLE_AUTOMATION_TEST` suites).
- **Config files (7 `.ini`):** `DefaultEngine.ini`, `DefaultGame.ini`, `DefaultInput.ini`, `DefaultScalability.ini`, `DefaultDeviceProfiles.ini`, `WindowsServerEngine.ini`, `Android/AndroidScalability.ini`.
- **Data catalogs (4 JSON + manifest):** All **32 rows** across `DT_Districts.json` (8), `DT_InteriorLayouts.json` (11), `DT_TrainingCourses.json` (6), and `DT_Cosmetics.json` (7) match their C++ `USTRUCT` fields in `BharatTypes.h` with **0 mismatches**.
- **Editor Python automation (7 scripts):** `bootstrap_project.py`, `build_pbr_materials.py`, `build_training_map.py`, `build_open_world_map.py`, `run_all_editor_setup.py`, `validate_project_assets.py`, `validate_collisions.py`.

---

## 3. Additional Defect Found & Repaired in This Audit
- **`unreal_project/Config/DefaultEngine.ini` (`[/Script/PythonScriptPlugin.PythonScriptPluginSettings]`):** Removed broken `+AdditionalPaths=(Path="../../../Content/Python")`, which resolves three directories above the working path rather than the project's `Content/Python` (automatically registered by UE's `PythonScriptPlugin`).

*(Combined with prior repairs on branch `ue59-build-repair`: 9 C++ IWYU/deprecation fixes, `SocketSubsystemEOS` + `TargetAllowList` in `.uproject`, canonical `[/Script/Engine.Engine]` & `[/Script/SocketSubsystemEOS.NetDriverEOS]` sections in `.ini` files, and 4 Python script API/validation fixes.)*

---

## 4. Verified vs. Missing / Unfinished Work

### Verified (PASS — Static Inspection Only)
- Web3D Preview 4.0 identified as Three.js r160 WebGL inside Android WebView (`/app/`), strictly isolated from `/unreal_project/`.
- `.uproject` JSON, `EngineAssociation: "5.9"`, `Build.cs`, both `.Target.cs`, and 14 plugins validated.
- `python3 -m py_compile unreal_project/Content/Python/*.py` → **PASS**.
- `python3 -B unreal_project/Content/Python/validate_project_assets.py` → **PASS** (0 errors).
- `python3 -B unreal_project/Content/Python/validate_collisions.py` → **PASS** (0 errors).
- C++ structural audit (37 files): balanced braces/parens, `#pragma once`, `.generated.h` last include, `UCLASS`/`USTRUCT` + `GENERATED_BODY()`, **0 circular header cycles**, **0 missing local `Bharat*.h` includes**, and **6 Server RPCs** matched to `_Implementation` → **PASS**.
- All **32 JSON DataTable rows** matched to `BharatTypes.h` `USTRUCT` fields with **0 mismatches** → **PASS**.

### Missing / Unfinished (Requires Unreal Editor 5.9 on Windows or Manual Art Import)
- **0 binary assets exist on disk** (`find unreal_project` for `.umap`, `.uasset`, `.fbx`, `.gltf`, `.glb`, `.wav`, `.png`, `.tga`, `.exr` returned **`0`**).
  - The 5 configured maps (`L_Splash`, `L_MainMenu`, `L_Loading`, `L_TrainingArena`, `L_BharatOpenWorld`), Enhanced Input assets, DataTables, and PBR Materials are generated only when `Content/Python/run_all_editor_setup.py` runs inside **Unreal Editor 5.9**.
- **18 external art/audio packs pending import** (`Data/ASSET_IMPORT_MANIFEST.json` v2.0: `NEEDS_MANUAL_IMPORT`: 12, `REQUIRED`: 6, `IMPORTED`: 0, `VALIDATED`: 0).
- **EOS backend credentials intentionally blank** in `DefaultEngine.ini` (`[/Script/OnlineSubsystemEOS.EOSSettings]`), so live online sessions/matchmaking require Epic Developer Portal credentials supplied locally.
- **`WaterVolume_TrainingPool` bounds** in `build_training_map.py` require manual verification in Unreal Editor after map generation (see `UE59_KNOWN_ISSUES.md`).

### Not Executed in This Environment (NOT RUN)
- Unreal Header Tool (UHT)
- `UnrealBuildTool` compilation (`BharatBattleRoyaleEditor`, Win64, Android)
- Unreal Editor 5.9 startup & `run_all_editor_setup.py` execution
- `Bharat.*` Automation Tests (12 suites in `BharatAutomationTests.cpp`)
- Play In Editor (PIE), physics, camera, lighting, mobile hardware, and EOS server tests
