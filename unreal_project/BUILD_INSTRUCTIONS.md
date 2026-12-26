# Build Instructions — Bharat Battle Royale (Unreal Engine 5.9)

## Windows PC (Editor & Packaged Client)
1. Install **Unreal Engine 5.9** and **Visual Studio 2022** (*Desktop development with C++*, *Game development with C++*).
2. Right-click `BharatBattleRoyale.uproject` → **Generate Visual Studio project files**.
3. Open `BharatBattleRoyale.sln` and compile `BharatBattleRoyaleEditor` (**Development Editor | Win64**).
4. Launch Unreal Editor 5.9 and run `Tools -> Execute Python Script -> Content/Python/run_all_editor_setup.py`.
5. Package Windows client via **Platforms → Windows → Package Project** (DX12 SM6 default, D3D11 SM5 fallback; Lumen, Nanite, and Virtual Shadow Maps enabled).

## Android (Mobile Forward, Vulkan + OpenGL ES 3.2 Fallback)
1. Configure Android SDK API 35, compatible NDK, and Java 17 using UE 5.9 `SetupAndroid.bat` / `SetupAndroid.sh`.
2. Project configs automatically enforce **Mobile Forward** (`r.Mobile.ShadingPath=0`), disable desktop Lumen/Nanite/VSM via both `Config/DefaultDeviceProfiles.ini` and `Config/Android/AndroidScalability.ini`, and target ARM64 with ASTC textures (`MinSDK 26`, `TargetSDK 35`).
3. Tier targets:
   - `Android_Low` (6 GB RAM): 70% scale, 512 MB pool, 30 FPS cap, dynamic res on.
   - `Android_Mid` (8 GB RAM): 85% scale, 850 MB pool, 60 FPS cap, dynamic res on.
   - `Android_High` (12 GB RAM): 95% scale, 1300 MB pool, 90 FPS cap, dynamic res on.
   - `Android_Ultra` (12 GB+ Flagship): 100% scale, 1700 MB pool, 120 FPS cap.
4. Package via **Platforms → Android → Package Project (ASTC)**.

## Dedicated Server (EOS, 50 Concurrent Participants)
- Uses `OnlineSubsystemEOS.NetDriverEOS` with `OnlineSubsystemUtils.IpNetDriver` fallback (`Config/DefaultEngine.ini` and `Config/WindowsServerEngine.ini`).
- Max players: `50` (`[/Script/Engine.GameSession]` + `ABharatGameMode::PreLogin`).
- **Secrets Policy:** `ClientId`, `ClientSecret`, `ProductId`, `SandboxId`, and `DeploymentId` are intentionally blank in `DefaultEngine.ini`. Inject Epic Developer Portal Trusted Server credentials at deploy time via server config overrides or command-line args.
- Never claim online connectivity unless connected to a live dedicated server build.
