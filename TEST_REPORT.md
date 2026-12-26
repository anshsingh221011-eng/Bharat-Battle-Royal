# TEST_REPORT.md — Bharat Battle Royale

## Automated Execution Results (Verified)
- **Command:** `./gradlew :app:testDebugUnitTest`
- **Result:** `BUILD SUCCESSFUL` — **13 / 13 tests passed** (0 failures).
- **Android Build:** `compile_applet` — **Build succeeded** (Kotlin + Jetpack Compose + OpenGL ES 2.0 debug APK compiled).

## Suites Executed
1. **`MovementPhysicsTest` (8 tests — PASSED)**
   - Sprint vs walk velocity and stamina drain
   - Jump arc and ground landing
   - Sprint-to-crouch slide state trigger
   - Banaras river water volume detection
   - District coordinate resolution for all 7 Indian districts + Training Arena
   - Emote trigger and movement interruption
   - Camera collision underground clamp
   - Training course timer start and reset
2. **`SaveRepositoryTest` (2 tests — PASSED, Robolectric API 36)**
   - Full round-trip atomic persistence for graphics presets, resolution scale, FPS cap, audio mute/volumes, tablet layout, sensitivity, HUD button offsets, callsign, outfit, headgear, personal best, visited districts, and weather mode
   - Reset clears saved data cleanly back to defaults
3. **`BharatUiNavigationTest` (1 test — PASSED, Robolectric API 36)**
   - Main Menu -> Lobby -> Back -> Settings -> Controls Tab -> HUD Layout Editor -> Done -> Back -> Profile navigation flow
4. **Template baseline tests (2 tests — PASSED)**

## Not Executed in This Environment
- **Unreal Engine 5 Automation Tests / Blueprint Validation / `.umap` Loading:** UE5 is not installed in this Linux container.
- **Physical Android Device / ADB Instrumentation / Real GPU Frame Timing:** No emulator or ADB access in container.
- **Windows PC Build:** Not built (Windows/UE5 toolchain absent).
- **UE5 Android Package:** Not built (UE5 absent).
