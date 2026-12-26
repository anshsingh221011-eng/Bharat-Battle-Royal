# Bharat Battle Royale — UE 5.9 Known Issues & Manual Requirements

## 1. Unverified Native Build & Runtime Items
Because this cloud environment does **not** have Unreal Engine 5.9, `UnrealBuildTool`, `dotnet`, MSVC, Clang, or Android SDK/NDK installed:
- **No C++ compilation or UHT run** has been executed yet. First build on Windows VS 2022 may still surface minor UE 5.9 preview-specific header or API warnings if Epic changed signatures in 5.9.
- **No Unreal Editor Python execution** has occurred. All Python edits passed standalone `python3 -m py_compile` and static checks, but runtime calls against `unreal.*` must be verified inside Unreal Editor 5.9.
- **No PIE / Gameplay / Multiplayer / Packaging test** has been run.

## 2. Binary Assets & Maps Not Yet Generated or Imported
- There are **no binary `.umap` or `.uasset` files** committed in `unreal_project/Content/`. Maps (`L_Splash`, `L_MainMenu`, `L_Loading`, `L_TrainingArena`, `L_BharatOpenWorld`), DataTables, Enhanced Input assets, and Materials are created when `run_all_editor_setup.py` runs inside Unreal Editor 5.9.
- **`Data/ASSET_IMPORT_MANIFEST.json` v2.0** tracks **18 asset packs**:
  - `NEEDS_MANUAL_IMPORT`: **12**
  - `REQUIRED`: **6**
  - `IMPORTED`: **0**
  - `VALIDATED`: **0**
- Final character meshes, animations, district buildings, foliage, props, SFX/Music, and high-res PBR texture sets (BaseColor / Normal / ORM) **must be sourced and imported manually** before shipping. Do not treat `STAGING_` geometry spawned by map-generation scripts as final art.

## 3. `WaterVolume_TrainingPool` Brush Sizing Caveat (`build_training_map.py`)
- `Content/Python/build_training_map.py` (lines 171–177) spawns a raw `/Script/Engine.PhysicsVolume` actor with `water_volume = True` and calls `set_actor_scale3d(unreal.Vector(4.0, 4.0, 1.4))`.
- In Unreal Editor, scaling a freshly spawned `ABrush` / `APhysicsVolume` without an initialized brush builder / `BrushComponent` bounds can result in a zero-size or misaligned swim volume depending on engine version defaults.
- **Action required after running map generation:** Open `L_TrainingArena` in Unreal Editor 5.9, verify `WaterVolume_TrainingPool`'s brush bounds enclose the visible pool mesh, or replace it with a properly sized `WaterVolume` / Brush placed via the editor's Place Actors panel.

## 4. Material Texture Placeholders (`build_pbr_materials.py`)
- To prevent unbound sampler shader compilation warnings/errors, `build_pbr_materials.py` binds Engine fallback textures (`/Engine/EngineResources/DefaultTexture.DefaultTexture`, `/Engine/EngineMaterials/DefaultNormal.DefaultNormal`, `/Engine/EngineResources/WhiteSquareTexture.WhiteSquareTexture`) to `TextureSampleParameter2D` parameters.
- Replace these default textures inside each `MI_*` material instance after importing real PBR texture packs (`UseTextureMaps = 1.0`).

## 5. Epic Online Services (EOS) Credentials Intentionally Empty
- `Config/DefaultEngine.ini` and `Config/WindowsServerEngine.ini` now use the canonical UE 5.x `[/Script/Engine.Engine]`, `!NetDriverDefinitions=ClearArray`, and `[/Script/SocketSubsystemEOS.NetDriverEOS]` configuration with `SocketSubsystemEOS` enabled.
- However, Epic Developer Portal artifact IDs and client credentials are intentionally blank, so live EOS login, lobby, and dedicated server matchmaking **will not connect** until configured locally (do not commit secrets).

## 6. Mobile / Android Validation Pending
- `Config/Android/AndroidScalability.ini` guards against desktop Lumen and Virtual Shadow Maps, and `DefaultEngine.ini` sets `r.Mobile.ShadingPath=0`.
- Touch UI ergonomics, shader compilation time, ASTC texture sizing, frame pacing, and thermal behavior must be tested on real Android hardware after importing final assets.

## 7. Git Remote Push Status
- Depending on container GitHub credentials, pushing the local `ue59-build-repair` branch to `https://github.com/anshsingh221011-eng/Bharat-Battle-Royal.git` may require manual authentication via GitHub/AI Studio sync. `main` (`df1b5d4`) remains untouched.
