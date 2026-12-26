# First Playable Build Checklist (Windows + Unreal Engine 5.9)

Follow these exact steps on a Windows 10/11 PC to compile, assemble, validate, and run the first playable build of **Bharat Battle Royale** (`/unreal_project/BharatBattleRoyale.uproject`).

## Prerequisites
- [ ] **Unreal Engine 5.9** installed via Epic Games Launcher.
- [ ] **Visual Studio 2022** with *Desktop development with C++* and *Game development with C++* workloads.
- [ ] *(Optional for Android APK)* Android Studio, NDK compatible with UE 5.9, SDK API 35, Java 17 (`Engine/Extras/Android/SetupAndroid.bat`).
- [ ] *(Optional for EOS Dedicated Server)* Epic Developer Portal product/sandbox/deployment IDs and Trusted Server Client Credentials (never commit real secrets).

## Phase 1 — Generate & Compile C++ Module
1. [ ] Copy the `/unreal_project/` directory to a local short path (e.g., `C:\Projects\BharatUE59\`).
2. [ ] Right-click `BharatBattleRoyale.uproject` → **Generate Visual Studio project files**.
3. [ ] Open `BharatBattleRoyale.sln` in Visual Studio 2022.
4. [ ] Build configuration: **Development Editor** / **Win64** → build `BharatBattleRoyaleEditor`.
5. [ ] Confirm **0 errors** in the Output window.

## Phase 2 — Run Master Editor Automation
1. [ ] Double-click `BharatBattleRoyale.uproject` to launch Unreal Editor 5.9.
2. [ ] Open **Tools → Execute Python Script…** and run:
   `Content/Python/run_all_editor_setup.py`
3. [ ] Verify `Saved/Reports/BharatEditorSetupReport.json` reports `"totalErrors": 0`.
4. [ ] Confirm generated assets exist:
   - `/Game/Input/IMC_BharatDefault` + 8 Input Actions (`IA_Move`, `IA_Look`, `IA_Jump`, `IA_Sprint`, `IA_CrouchSlide`, `IA_VaultClimb`, `IA_Emote`, `IA_Pause`)
   - `/Game/Data/DT_Districts`, `DT_InteriorLayouts`, `DT_TrainingCourses`, `DT_Cosmetics`
   - `/Game/Materials/Master/` (4 masters) + `/Game/Materials/Instances/` (16 instances)
   - `/Game/Maps/L_Splash`, `L_MainMenu`, `L_Loading`, `L_TrainingArena`, `L_BharatOpenWorld`

## Phase 3 — Author Blueprint Wiring
1. [ ] Create `ABP_BharatHero` (parent: `UBharatAnimInstance`) and connect locomotion/crouch/slide/vault/climb/swim/emote states.
2. [ ] Create `BP_BharatCharacter` (parent: `ABharatCharacter`), assign `IA_Move`..`IA_Emote`, and attach imported hero mesh + `ABP_BharatHero`.
3. [ ] Create `WBP_BharatRoot` (parent: `UBharatUIRootWidget`) implementing all 13 screens (`Splash`, `MainLobby`, `PlayerProfile`, `CharacterPreview`, `Customization`, `ModeSelection`, `Party`, `Friends`, `Training`, `Settings`, `Loading`, `Pause`, `MatchResults`).
4. [ ] Create `BP_BharatPlayerController` (parent: `ABharatPlayerController`), assign `DefaultMappingContext = IMC_BharatDefault`, `IA_Pause = IA_Pause`, and `UIRootWidgetClass = WBP_BharatRoot`.
5. [ ] Set `BP_BharatCharacter` and `BP_BharatPlayerController` as defaults on `BP_BharatGameMode` (or in Project Settings → Maps & Modes).

## Phase 4 — Replace Staging Geometry & Import Licensed Art
1. [ ] Open `Data/ASSET_IMPORT_MANIFEST.json` (18 asset packs, v2.0).
2. [ ] Import licensed Fab, Quixel Megascans, or original Blender assets into their listed `targetPath` folders.
3. [ ] Wire imported texture sets (`BaseColorMap`, `NormalMap`, `ORMMap`) into District Material Instances and enable `UseTextureMaps = 1.0`.
4. [ ] Map imported interior furniture meshes into `ABharatModularBuilding::AssetMeshLibrary`.
5. [ ] Replace `STAGING_` geometry actors in `L_TrainingArena` and `ANCHOR_` water plane in `L_BharatOpenWorld` with final hero meshes and UE5 `WaterBodyRiver`.
6. [ ] Rebuild Navigation (**Build → Build Paths**) on both `L_TrainingArena` and `L_BharatOpenWorld`.
7. [ ] Update each pack's status in `ASSET_IMPORT_MANIFEST.json` only after real import & verification (`IMPORTED` → `VALIDATED`).

## Phase 5 — Automated Tests & Play-Test
1. [ ] Open **Tools → Session Frontend → Automation** and run all 8 `Bharat.*` tests:
   - `Bharat.Session.DefaultsToOffline`
   - `Bharat.SaveGame.DefaultsAreValid`
   - `Bharat.Audio.MuteReturnsZero`
   - `Bharat.Training.CheckpointProgression`
   - `Bharat.UI.HasThirteenScreens`
   - `Bharat.Settings.GraphicsTierFpsCaps`
   - `Bharat.Character.CustomizationAndStateDefaults`
   - `Bharat.World.ModularBuildingSafeRebuild`
2. [ ] Click **Play (PIE)** in `L_TrainingArena`: verify camera orbit, WASD/gamepad movement, sprint, slide under frames, vault over hurdles, jump pads, climb tower, sequential checkpoints 0–5, timer, restart, and pause (`Esc`).
3. [ ] Verify settings persistence across closing and reopening PIE.

## Phase 6 — Package Targets
- [ ] **Windows PC:** **Platforms → Windows → Package Project** (DX12 SM6, Lumen/Nanite/VSM).
- [ ] **Android:** **Platforms → Android → Package Project (ASTC)** (Vulkan + GLES 3.2 fallback, Mobile Forward via `Config/Android/AndroidScalability.ini`).
- [ ] **EOS Dedicated Server (Optional):** Pass Epic Developer Portal credentials via `Config/WindowsServerEngine.ini` overrides or CLI args (`-EOSClientId=... -EOSClientSecret=...`) and launch with `-server -log`.
