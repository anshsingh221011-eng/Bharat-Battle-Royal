# Bharat Battle Royale — Unreal Engine 5.9 Rebuild Status

> **Archived Reference Notice:** The existing Kotlin/Compose OpenGL ES application under `/app/` is preserved untouched as an archived reference only and is **not** presented as the finished Unreal Engine 5.9 product.

## Verified Environment & Honesty Statement
- **Unreal Engine 5.9 Toolchain:** **NOT installed** in this Linux cloud container.
- **Not Compiled / Not Tested Here:** `BharatBattleRoyaleEditor`, Windows `.exe`, Android UE5 `.apk/.aab`, Lumen/Nanite rendering, Blueprint/UMG asset cooking, and UE5 Automation Tests **have NOT been compiled or executed here**.
- **Statically Validated Here:**
  - `6 / 6` JSON files validated (`.uproject` + 4 DataTables + `ASSET_IMPORT_MANIFEST.json`)
  - `6 / 6` UE5.9 Python editor scripts syntax-compiled cleanly (`py_compile`)
  - `33 / 33` UE5.9 C++ `.h` / `.cpp` files passed static brace/paren/`#pragma once`/UHT `.generated.h` ordering checks
  - `validate_project_assets.py` confirmed 8 districts, 11 interior categories, 6 training courses, 7 cosmetics, and **9 asset packs marked `NEEDS_MANUAL_IMPORT`**.

## Completed Inside `/unreal_project/`
- **Project & Config (UE 5.9):** `BharatBattleRoyale.uproject`, `Game`/`Editor` Target.cs, `Build.cs`, module entry, `DefaultEngine.ini` (Windows DX12 Lumen/Nanite/VSM; Android Vulkan + ES3.2 fallback with desktop Lumen disabled on mobile), `DefaultGame.ini`, `DefaultInput.ini`, `DefaultScalability.ini`, `DefaultDeviceProfiles.ini` (`Android_Low` 6GB, `Android_Mid` 8GB, `Android_High` 12GB, `Android_Ultra`, `Windows`).
- **C++ Gameplay & Systems (`33` files):**
  - `BharatTypes.h`, `BharatCharacter`, `BharatAnimInstance`, `BharatGameInstance`, `BharatGameMode`, `BharatGameState`, `BharatPlayerState`, `BharatPlayerController`
  - `BharatModularBuilding` (11 furnished interior categories driven by `DT_InteriorLayouts` + streaming cull distances)
  - `BharatTrainingCourse` (`ABharatTrainingCheckpoint` + `ABharatTrainingCourseManager` with personal best persistence)
  - `BharatAtmosphereManager` (day/night sun angle, height fog, Niagara monsoon rain)
  - `BharatAudioSubsystem` (MetaSound mix channels, district ambience, interior reverb attenuation)
  - `BharatSaveGame`, `BharatSettingsSubsystem` (hardware RAM detection & 30/60/90/120 FPS caps), `BharatSessionSubsystem` (50-player honest offline/reconnect architecture), `BharatUIRootWidget` (12 connected CommonUI screens)
  - `BharatAutomationTests.cpp` (4 UE5 automation test cases)
- **Data Catalogs & Asset Specs (`/unreal_project/Data/`):**
  - `DT_Districts.json` (Training + 7 Indian regions), `DT_InteriorLayouts.json` (11 furnished categories), `DT_TrainingCourses.json` (6 drills), `DT_Cosmetics.json` (outfits, headgear, emotes), `ASSET_IMPORT_MANIFEST.json` (exact poly/LOD/ORM PBR specs for manual import).
- **UE5.9 Python Editor Automation (`/unreal_project/Content/Python/`):**
  - `bootstrap_project.py` (creates folders, Enhanced Input actions/IMC, imports JSON DataTables via `DataTableFunctionLibrary.fill_data_table_from_json_file`)
  - `build_pbr_materials.py` (PBR Master Materials + 13 Indian district Material Instances)
  - `build_training_map.py` (assembles `L_TrainingArena` with golden-hour lighting & 6 checkpoints)
  - `build_open_world_map.py` (assembles `L_BharatOpenWorld` with 7 districts, 11 furnished interior buildings, and PCG bounds)
  - `validate_project_assets.py` & `run_all_editor_setup.py`.

## Requires Unreal Editor 5.9 + Manual Licensed Assets on Dev PC
1. Compile `BharatBattleRoyaleEditor` in Visual Studio 2022 / UE5.9.
2. Run `Content/Python/run_all_editor_setup.py` inside Unreal Editor 5.9.
3. Import original/licensed meshes, skeletons, animations, textures, and audio listed in `Data/ASSET_IMPORT_MANIFEST.json` (all 9 packs currently `NEEDS_MANUAL_IMPORT`).
4. Author UMG Widget Blueprints inheriting `UBharatUIRootWidget` and Animation Blueprint inheriting `UBharatAnimInstance`.
5. Bind `ABharatModularBuilding::AssetMeshLibrary` keys to imported static meshes and sculpt Landscape/Water river spline.
6. Run Unreal Automation Tests (`Bharat.*`), profile on 6GB/8GB/12GB Android devices + Windows PC, and package.
