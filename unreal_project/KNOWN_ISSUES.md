# Known Issues & Remaining Manual Work — UE 5.9

1. **Unreal Engine 5.9 Not Installed in Cloud Container (Blocker for Live Verification):**
   - `UnrealEditor`, `Build.sh`, `RunUAT.sh`, `UHT`, and `UBT` are unavailable here. C++ compilation, Blueprint cooking, PIE playtesting, automation test execution, and packaging have **not** been executed.
2. **External Licensed 3D, Animation & Audio Assets Not Yet Imported:**
   - All **18** packs in `Data/ASSET_IMPORT_MANIFEST.json` v2.0 remain `NEEDS_MANUAL_IMPORT` (12) or `REQUIRED` (6). Zero binary `.fbx`, `.wav`, `.exr`, `.uasset`, or `.umap` files exist in this source-only workspace.
3. **Training & Open-World Maps Use Staging Geometry Markers:**
   - `build_training_map.py` and `build_open_world_map.py` place tagged `STAGING_GEOMETRY` obstacle blocks and `ANCHOR_` water planes so the maps are structurally playable right away, **not** final production art. Swap them out using the imported district kits listed in the manifest.
4. **Blueprint & UMG Asset Creation Required in Editor:**
   - `ABP_BharatHero` (`UBharatAnimInstance`), `BP_BharatCharacter`, `BP_BharatPlayerController`, `BP_BharatGameMode`, and `WBP_BharatRoot` (13 screens) must be created inside Unreal Editor 5.9 after compiling C++.
5. **EOS Dedicated Server Credentials Not Provisioned:**
   - `DefaultEngine.ini` intentionally contains blank `ClientId`/`ClientSecret`/`ProductId`/`SandboxId`/`DeploymentId` placeholders. Online multiplayer cannot connect until real Epic Developer Portal credentials and a compiled dedicated server build are provided.
6. **Live Android Device Thermal & Frame-Time Tuning:**
   - Streaming pools (`512`/`850`/`1300`/`1700 MB`) and FPS caps (`30`/`60`/`90`/`120`) are configured conservatively but have not yet been profiled on physical 6 GB, 8 GB, and 12 GB Android handsets.
7. **Legacy Root Docs Notice:**
   - Root `/BUILD_INSTRUCTIONS.md` and `/DEVELOPMENT_STATUS.md` belong to earlier turns; always use the updated files inside `/unreal_project/` as the authoritative UE 5.9 reference.
