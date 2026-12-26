# Bharat Battle Royale — Opening in Unreal Engine 5.9

## Primary Deliverable Location
- **Exact Unreal Project File:** `/unreal_project/BharatBattleRoyale.uproject`
- **Engine Version:** Unreal Engine **5.9**
- **Archived Reference App:** `/app/` (legacy Android OpenGL ES 2.0 prototype — untouched; **not** the Unreal Engine game).

## Why Google AI Studio Preview Shows the Legacy App
The browser Preview can **only** build and stream the archived Gradle `:app` APK (`com.aistudio.bharatroyale.kvnxtr` / `com.example.MainActivity`, OpenGL ES 2.0). **Unreal Engine 5.9 projects cannot be compiled, cooked, or rendered inside Google AI Studio Preview.**

## Project Contents Ready for Unreal Editor 5.9
- **Project & Targets (4):** `BharatBattleRoyale.uproject` (EOS enabled), `Source/BharatBattleRoyale.Target.cs`, `Source/BharatBattleRoyaleEditor.Target.cs`, `Source/BharatBattleRoyale/BharatBattleRoyale.Build.cs`
- **Platform & Rendering Configs (7):** `Config/DefaultEngine.ini`, `Config/DefaultGame.ini`, `Config/DefaultInput.ini`, `Config/DefaultScalability.ini`, `Config/DefaultDeviceProfiles.ini`, `Config/WindowsServerEngine.ini`, `Config/Android/AndroidScalability.ini`
- **C++ Runtime & Automation Tests (33):** 17 headers + 15 runtime `.cpp` + `Private/Tests/BharatAutomationTests.cpp` (8 UE5 automation tests)
- **Data Catalogs & Asset Manifest (5):** `Data/DT_Districts.json` (8), `Data/DT_InteriorLayouts.json` (11), `Data/DT_TrainingCourses.json` (6), `Data/DT_Cosmetics.json` (7), `Data/ASSET_IMPORT_MANIFEST.json` (v2.0, 18 asset packs across 13 categories)
- **UE5.9 Python Editor Automation (6):** `run_all_editor_setup.py`, `bootstrap_project.py`, `build_pbr_materials.py`, `build_training_map.py`, `build_open_world_map.py`, `validate_project_assets.py`
- **Documentation (6):** `README_OPEN_IN_UE5_9.md`, `FIRST_PLAYABLE_BUILD_CHECKLIST.md`, `BUILD_INSTRUCTIONS.md`, `DEVELOPMENT_STATUS.md`, `KNOWN_ISSUES.md`, `TEST_REPORT.md`

See `FIRST_PLAYABLE_BUILD_CHECKLIST.md` for step-by-step compilation, Python setup, Blueprint wiring, asset import, automation tests, and packaging instructions.
