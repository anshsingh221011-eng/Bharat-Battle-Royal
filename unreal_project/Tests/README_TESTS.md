# Bharat Battle Royale — UE 5.9 Automated Tests

## Native C++ Automation Suite
Location: `Source/BharatBattleRoyale/Private/Tests/BharatAutomationTests.cpp`

Run inside Unreal Editor 5.9 via:
**Window → Developer Tools → Session Frontend → Automation → Filter `Bharat.`**

Covered suites:
- `Bharat.Session.*` — Offline defaults, EOS login/party/matchmaking honesty (never fakes connected players).
- `Bharat.SaveGame.*` — Defaults for callsign, resolution scale, FPS cap, emote, language, NPC crowd density.
- `Bharat.Audio.*` — Mute returns 0, unmuted positive.
- `Bharat.Training.*` — Ordered checkpoint progression, reset, and `EBharatTrainingMedal` tiers.
- `Bharat.UI.*` — `EBharatScreenId` contains all 14 screens (`0..13`).
- `Bharat.Settings.*` — Graphics tier FPS caps (30 / 60 / 90 / 120).
- `Bharat.Character.*` — Locomotion, stamina, `WorldMinSafeZ`, `CameraBoom` probe size, aerial defaults.
- `Bharat.World.*` — Modular building safe rebuild, door toggle, collision validation, aircraft carrier flight corridor.
- `Bharat.DataAssets.*` — `UBharatCharacterConfigDataAsset`, `UBharatDistrictDataAsset`, `UBharatCosmeticDataAsset` defaults.

## Python Collision & Asset Validation Scripts
- `Content/Python/validate_project_assets.py` — Runs standalone in Python 3 or inside Unreal Editor 5.9.
- `Content/Python/validate_collisions.py` — Runs inside Unreal Editor 5.9 to inspect `UBodySetup`, `PlayerStart` overlap clearance, `NavMeshBoundsVolume`, `WaterVolume`, and `ABharatModularBuilding::ValidateBuildingCollision`.
