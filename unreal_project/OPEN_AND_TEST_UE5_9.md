# Open and Test Bharat Battle Royale in Unreal Engine 5.9

This guide describes what is actually present in this repository and separates generated editor assets from features that still require manual setup.

## 1. Open the correct project

1. Download or clone this repository to a Windows PC.
2. Open `unreal_project/BharatBattleRoyale.uproject` — do not open the root Android project or treat `/app/` as the Unreal game.
3. Use Unreal Engine **5.9**. The project file declares EngineAssociation `5.9`.

## 2. Install the Windows build tools

Install Visual Studio 2022 with both:
- **Game development with C++**
- **Desktop development with C++**

If Visual Studio Installer offers the Windows 10/11 SDK and MSVC toolset components, keep those selected.

## 3. Generate project files and compile

1. Right-click `BharatBattleRoyale.uproject` and choose **Generate Visual Studio project files**.
2. Open the generated `.sln` in Visual Studio 2022.
3. Select **Development Editor** and **Win64**.
4. Build the `BharatBattleRoyaleEditor` target.
5. If compilation fails, stop and fix the first compiler/UHT error before attempting editor automation. Do not delete source files or create a replacement project as a workaround.

## 4. Enable editor Python if needed

The `.uproject` already lists `PythonScriptPlugin` and `EditorScriptingUtilities` as enabled. If the script execution command is missing:
1. Open **Edit → Plugins**.
2. Under **Scripting**, confirm **Python Editor Script Plugin** and **Editor Scripting Utilities** are enabled.
3. Restart Unreal Editor.

Epic's UE 5.9 documentation describes running a new script from **File → Execute Python Script**. Menu placement can vary slightly by editor layout/version.

## 5. Run the project setup script

In Unreal Editor, use **File → Execute Python Script** and select:

`unreal_project/Content/Python/run_all_editor_setup.py`

The orchestrator runs these existing scripts in order:
- `bootstrap_project.py` — creates project content folders, Enhanced Input assets/mapping context, and imports the four JSON data catalogs.
- `build_pbr_materials.py` — creates the procedural material assets.
- `build_training_map.py` — generates `/Game/Maps/L_TrainingArena`.
- `build_open_world_map.py` — generates `/Game/Maps/L_BharatOpenWorld`.
- It then runs the data-catalog and collision validators.

Check the generated report at:

`unreal_project/Saved/Reports/BharatEditorSetupReport.json`

A clean run should report `totalErrors: 0`. If it reports errors, use the first error and the Output Log to diagnose the problem; do not assume later steps succeeded.

## 6. Important limits of the current setup

Do **not** assume this script creates five maps. The current orchestrator calls two map builders, so it generates the Training Arena and Open World maps only. The repository does not contain prebuilt `.umap` files; these maps are generated locally by the editor scripts.

The generated training course intentionally uses placeholder/staging geometry (many actors are tagged `STAGING_GEOMETRY`). The final licensed meshes, character mesh/animations, textures, audio, and other art assets still need to be imported and assigned using `unreal_project/Data/ASSET_IMPORT_MANIFEST.json`.

The C++ source includes an aircraft-carrier class and character traversal code, but the setup orchestrator does not by itself create a complete aircraft sequence, assign a final aircraft mesh, or wire every gameplay Blueprint/UI asset. Follow `FIRST_PLAYABLE_BUILD_CHECKLIST.md` for the remaining Blueprint setup and asset assignment. Therefore, sliding, vaulting, checkpoints, aircraft entry, and parachute flow must be verified in PIE after those dependencies are wired; their presence in source is not proof that the complete game loop already works.

## 7. First editor play-test

After the C++ module compiles, the setup script succeeds, and the required Blueprint wiring is complete:

1. In the Content Browser, open `/Game/Maps/L_TrainingArena`.
2. Build navigation if Unreal reports that navigation data is missing.
3. Press **Play**.
4. Check basic character spawn, camera, movement, jump, the training-course interactions, checkpoint progression, pause, and restart.
5. Review the Output Log for runtime errors.
6. Run the `Bharat.*` automation tests from **Tools → Session Frontend → Automation**.

Record any failed check with the exact error text and editor log. Do not mark a feature as passed until it has been tested in the editor.

## 8. Current verification status

The repository's development status explicitly says the Unreal Engine 5.9 toolchain was not available in the cloud environment. Native Unreal compilation, editor automation, map loading, Windows packaging, Android Unreal packaging, and in-editor gameplay have therefore **not been verified by that environment**. A successful static script check is not the same as a successful Unreal build or play-test.

Useful project documents:
- `FIRST_PLAYABLE_BUILD_CHECKLIST.md`
- `DEVELOPMENT_STATUS.md`
- `KNOWN_ISSUES.md`
- `TEST_REPORT.md`

## Official Unreal documentation

- [Scripting the Unreal Editor Using Python (UE 5.9)](https://dev.epicgames.com/documentation/en-us/unreal-engine/scripting-the-unreal-editor-using-python)
- [Scripting and Automating the Unreal Editor](https://dev.epicgames.com/documentation/unreal-engine/scripting-and-automating-the-unreal-editor)
