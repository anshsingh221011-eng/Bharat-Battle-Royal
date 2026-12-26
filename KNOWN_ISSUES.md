# KNOWN_ISSUES.md — Bharat Battle Royale

1. **Unreal Engine 5 Missing in Cloud Container:** This Linux container only provides Android SDK/Gradle/Kotlin tools — no UE5 editor, UBT, UAT, or MSVC toolchain. Native `.uproject` compilation, Lumen/Nanite rendering, `.umap` packaging, and Windows `.exe` binaries were not executed here.
2. **Online Multiplayer Backend Not Provisioned:** The 50-player exploration mode intentionally displays *Offline (Local Mode)* / *Server Not Configured*. No fake local players or simulated network peers are injected.
3. **Stylized Procedural 3D Geometry:** The playable Android OpenGL ES renderer uses batched stylized architectural geometry and world-space shader variation rather than high-poly PBR scanned assets to maintain crisp memory usage and smooth responsiveness on 6GB–8GB RAM devices and the streaming emulator.
4. **Audio Synthesis Fallback:** Procedural sound cues use `AudioTrack` short waveforms on background threads; Robolectric unit tests silently skip hardware audio output.
5. **No Guarantee of Universal 120 FPS:** The 120 FPS target option is exposed for supported high-refresh 12GB flagship hardware, while actual FPS depends on device SoC, thermal throttling, and display refresh rate.
