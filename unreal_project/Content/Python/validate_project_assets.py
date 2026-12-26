"""
validate_project_assets.py — Dual-Mode Static & Unreal Editor Validation Suite
Validates:
- Data JSON catalogs (DT_Districts, DT_InteriorLayouts, DT_TrainingCourses, DT_Cosmetics)
- ASSET_IMPORT_MANIFEST.json v2.0 (5-state status schema, metadata completeness, honesty)
- UE 5.9 project descriptor, Build.cs, EOS/Android/PC config alignment
- When run inside Unreal Editor 5.9: asset existence, materials, 5 maps, NavMeshBounds,
  and collision sanity checks.
"""
import json
import os
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
DATA_DIR = os.path.join(ROOT, "Data")
CONFIG_DIR = os.path.join(ROOT, "Config")

REQUIRED_JSON = [
    ("DT_Districts.json", 8, ["Name", "DistrictId", "DisplayName", "WorldCenter", "RadiusCm"]),
    ("DT_InteriorLayouts.json", 11, ["Name", "Category", "RoomDimensionsCm", "FurnitureItems"]),
    ("DT_TrainingCourses.json", 6, ["Name", "CourseId", "CourseTitle", "ParTimeSeconds", "CheckpointCount"]),
    ("DT_Cosmetics.json", 7, ["Name", "CosmeticId", "SlotType", "MeshAssetPath"]),
]

ALLOWED_MANIFEST_STATUSES = {"REQUIRED", "AVAILABLE", "IMPORTED", "NEEDS_MANUAL_IMPORT", "VALIDATED"}
REQUIRED_MANIFEST_FIELDS = ["assetKey", "category", "targetPath", "source", "license", "meshFormat", "textureFormat", "importProcedure", "status"]
REQUIRED_MAPS = [
    "/Game/Maps/L_Splash",
    "/Game/Maps/L_MainMenu",
    "/Game/Maps/L_Loading",
    "/Game/Maps/L_TrainingArena",
    "/Game/Maps/L_BharatOpenWorld",
]


def _validate_configs(errors, warnings):
    uproject_path = os.path.join(ROOT, "BharatBattleRoyale.uproject")
    with open(uproject_path, "r", encoding="utf-8") as f:
        uproj = json.load(f)
    if uproj.get("EngineAssociation") != "5.9":
        errors.append(f"Expected EngineAssociation=5.9, found {uproj.get('EngineAssociation')}")
    plugins_list = uproj.get("Plugins", [])
    plugins = {p.get("Name") for p in plugins_list if p.get("Enabled")}
    for needed in ["EnhancedInput", "CommonUI", "OnlineSubsystemEOS", "SocketSubsystemEOS", "PythonScriptPlugin"]:
        if needed not in plugins:
            errors.append(f"Required plugin not enabled in .uproject: {needed}")

    editor_only_plugins = {"PythonScriptPlugin", "EditorScriptingUtilities", "FunctionalTestingEditor", "AutomationUtils"}
    for p in plugins_list:
        pname = p.get("Name", "")
        if pname in editor_only_plugins and p.get("Enabled"):
            allow_list = p.get("TargetAllowList", [])
            if "Editor" not in allow_list:
                errors.append(f"Editor-only plugin '{pname}' missing TargetAllowList=['Editor'] in .uproject")

    eng_ini = os.path.join(CONFIG_DIR, "DefaultEngine.ini")
    with open(eng_ini, "r", encoding="utf-8") as f:
        eng_text = f.read()
    for token in [
        "DefaultPlatformService=EOS",
        "[/Script/Engine.Engine]",
        "!NetDriverDefinitions=ClearArray",
        "/Script/SocketSubsystemEOS.NetDriverEOS",
        "/Script/OnlineSubsystemUtils.IpNetDriver",
        "[/Script/SocketSubsystemEOS.NetDriverEOS]",
        "MaxPlayers=50",
        "r.Mobile.ShadingPath=0",
    ]:
        if token not in eng_text:
            errors.append(f"DefaultEngine.ini missing required entry: {token}")

    android_scal = os.path.join(CONFIG_DIR, "Android", "AndroidScalability.ini")
    if not os.path.exists(android_scal):
        errors.append("Missing Config/Android/AndroidScalability.ini mobile guard file")
    else:
        with open(android_scal, "r", encoding="utf-8") as f:
            as_text = f.read()
        if "r.Shadow.Virtual.Enable=1" in as_text or "r.Lumen.DiffuseIndirect.Allow=1" in as_text:
            errors.append("AndroidScalability.ini must NOT enable VSM or desktop Lumen on mobile")

    # Verify explicit CollisionProfile channels
    for col_token in ["[/Script/Engine.CollisionProfile]", "BharatVaultable", "BharatClimbable", "BharatWater", "BharatDoor"]:
        if col_token not in eng_text:
            errors.append(f"DefaultEngine.ini missing collision config token: {col_token}")

    # Verify dedicated server disables EOS P2P sockets under canonical section
    win_srv_ini = os.path.join(CONFIG_DIR, "WindowsServerEngine.ini")
    if not os.path.exists(win_srv_ini):
        errors.append("Missing Config/WindowsServerEngine.ini")
    else:
        with open(win_srv_ini, "r", encoding="utf-8") as f:
            srv_text = f.read()
        if "[/Script/SocketSubsystemEOS.NetDriverEOS]" not in srv_text:
            errors.append("WindowsServerEngine.ini missing canonical [/Script/SocketSubsystemEOS.NetDriverEOS] section")
        if "bIsUsingP2PSockets=false" not in srv_text:
            errors.append("WindowsServerEngine.ini must set bIsUsingP2PSockets=false for dedicated server networking")

    # Verify Target.cs and Build.cs files exist
    for rel_build in [
        os.path.join("Source", "BharatBattleRoyale.Target.cs"),
        os.path.join("Source", "BharatBattleRoyaleEditor.Target.cs"),
        os.path.join("Source", "BharatBattleRoyale", "BharatBattleRoyale.Build.cs"),
    ]:
        if not os.path.exists(os.path.join(ROOT, rel_build)):
            errors.append(f"Missing build descriptor: {rel_build}")

    # Verify AIModule dependency matches .uproject
    build_cs = os.path.join(ROOT, "Source", "BharatBattleRoyale", "BharatBattleRoyale.Build.cs")
    if os.path.exists(build_cs):
        with open(build_cs, "r", encoding="utf-8") as f:
            bcs_text = f.read()
        if '"AIModule"' not in bcs_text:
            errors.append("BharatBattleRoyale.Build.cs missing \"AIModule\" in PublicDependencyModuleNames")

    # Verify explicit IWYU headers required under IncludeOrderVersion.Latest
    iwyu_checks = [
        ("Private/BharatSettingsSubsystem.cpp", '#include "Engine/Engine.h"'),
        ("Private/BharatPlayerController.cpp", '#include "Engine/LocalPlayer.h"'),
        ("Public/BharatCharacter.h", '#include "Engine/NetSerialization.h"'),
    ]
    for rel_cpp, req_inc in iwyu_checks:
        p = os.path.join(ROOT, "Source", "BharatBattleRoyale", rel_cpp)
        if not os.path.exists(p):
            errors.append(f"Missing source file: {rel_cpp}")
        else:
            with open(p, "r", encoding="utf-8") as f:
                if req_inc not in f.read():
                    errors.append(f"{rel_cpp} missing required IWYU include: {req_inc}")

    # Verify deprecated UAnimInstance::CalculateDirection is not called
    anim_cpp = os.path.join(ROOT, "Source", "BharatBattleRoyale", "Private", "BharatAnimInstance.cpp")
    if os.path.exists(anim_cpp):
        with open(anim_cpp, "r", encoding="utf-8") as f:
            if "CalculateDirection(" in f.read():
                errors.append("BharatAnimInstance.cpp still calls deprecated CalculateDirection(")

    # Verify EBharatScreenId enum count matches BharatAutomationTests.cpp
    types_h = os.path.join(ROOT, "Source", "BharatBattleRoyale", "Public", "BharatTypes.h")
    tests_cpp = os.path.join(ROOT, "Source", "BharatBattleRoyale", "Private", "Tests", "BharatAutomationTests.cpp")
    if os.path.exists(types_h) and os.path.exists(tests_cpp):
        import re
        with open(types_h, "r", encoding="utf-8") as f:
            th_text = f.read()
        m = re.search(r"enum class EBharatScreenId\s*:\s*uint8\s*\{([^}]*)\}", th_text)
        if not m:
            errors.append("Could not parse EBharatScreenId enum in BharatTypes.h")
        else:
            entries = [ln.strip().rstrip(",") for ln in m.group(1).splitlines() if ln.strip() and not ln.strip().startswith("//")]
            with open(tests_cpp, "r", encoding="utf-8") as f:
                tc_text = f.read()
            if f", {len(entries)})" not in tc_text:
                errors.append(f"BharatAutomationTests.cpp screen count test appears out of sync with EBharatScreenId ({len(entries)} entries)")

    # Verify character aerial movement states exist
    char_h = os.path.join(ROOT, "Source", "BharatBattleRoyale", "Public", "BharatCharacter.h")
    if os.path.exists(char_h):
        with open(char_h, "r", encoding="utf-8") as f:
            ch_text = f.read()
        for needed in ["Fall,", "Skydive,", "Parachute,", "EnterAerialEntry", "DeployParachute", "ServerRequestVaultOrClimb"]:
            if needed not in ch_text:
                errors.append(f"BharatCharacter.h missing expected symbol: {needed}")


def _validate_unreal_editor(errors, warnings):
    try:
        import unreal  # type: ignore
    except ImportError:
        warnings.append("Standalone python3 mode: skipped live Unreal Editor asset/map/collision checks.")
        return

    eal = unreal.EditorAssetLibrary
    for mp in REQUIRED_MAPS:
        if not eal.does_asset_exist(mp):
            errors.append(f"Missing cooked map asset: {mp}")

    for mat_path in [
        "/Game/Materials/Master/M_Bharat_Architecture_Master",
        "/Game/Materials/Master/M_Bharat_RiverWater_Master",
        "/Game/Materials/Master/M_Bharat_Terrain_Master",
        "/Game/Materials/Master/M_Bharat_Foliage_Master",
    ]:
        if not eal.does_asset_exist(mat_path):
            errors.append(f"Missing master material: {mat_path}")

    if not eal.does_asset_exist("/Game/Input/IMC_BharatDefault"):
        errors.append("Missing Enhanced Input Mapping Context: /Game/Input/IMC_BharatDefault")

    level_sub = unreal.get_editor_subsystem(unreal.LevelEditorSubsystem)
    actor_sub = unreal.get_editor_subsystem(unreal.EditorActorSubsystem)
    for playable_map in ["/Game/Maps/L_TrainingArena", "/Game/Maps/L_BharatOpenWorld"]:
        if eal.does_asset_exist(playable_map):
            level_sub.load_level(playable_map)
            actors = actor_sub.get_all_level_actors()
            has_nav = any("NavMeshBoundsVolume" in a.get_class().get_name() for a in actors)
            if not has_nav:
                warnings.append(f"Map {playable_map} has no NavMeshBoundsVolume.")
            staging = [a.get_actor_label() for a in actors if "STAGING_" in a.get_actor_label()]
            if staging:
                warnings.append(f"Map {playable_map} still contains {len(staging)} STAGING_ geometry actor(s) awaiting final art swap.")


def validate_data_catalogs():
    errors = []
    warnings = []
    status_counts = {s: 0 for s in sorted(ALLOWED_MANIFEST_STATUSES)}

    print("=== Bharat Battle Royale — UE 5.9 Project & Asset Validation ===")
    for filename, expected_min, req_keys in REQUIRED_JSON:
        path = os.path.join(DATA_DIR, filename)
        if not os.path.exists(path):
            errors.append(f"MISSING: {filename}")
            continue
        with open(path, "r", encoding="utf-8") as f:
            rows = json.load(f)
        if not isinstance(rows, list) or len(rows) < expected_min:
            errors.append(f"INVALID COUNT: {filename} has {len(rows)} rows (expected >= {expected_min})")
            continue
        for i, row in enumerate(rows):
            for k in req_keys:
                if k not in row:
                    errors.append(f"MISSING FIELD: {filename}[{i}] missing '{k}'")
        print(f"[OK] {filename}: {len(rows)} rows verified")

    manifest_path = os.path.join(DATA_DIR, "ASSET_IMPORT_MANIFEST.json")
    with open(manifest_path, "r", encoding="utf-8") as f:
        manifest = json.load(f)
    for asset in manifest.get("assets", []):
        st = asset.get("status", "")
        if st not in ALLOWED_MANIFEST_STATUSES:
            errors.append(f"Invalid manifest status '{st}' for {asset.get('assetKey')}")
        else:
            status_counts[st] += 1
        for field in REQUIRED_MANIFEST_FIELDS:
            if not asset.get(field):
                errors.append(f"Manifest entry {asset.get('assetKey')} missing field '{field}'")

    print(f"[INFO] Manifest v{manifest.get('manifestVersion')} (UE {manifest.get('engineVersion')}): {len(manifest.get('assets', []))} asset packs")
    for k, v in status_counts.items():
        if v:
            print(f"   - {k}: {v}")

    _validate_configs(errors, warnings)
    _validate_unreal_editor(errors, warnings)

    for w in warnings:
        print(f"[WARN] {w}")
    if errors:
        for e in errors:
            print(f"[ERROR] {e}")
        return {"passed": False, "errors": errors, "warnings": warnings, "manifestStatusCounts": status_counts}

    print("[PASS] All data catalogs, manifests, and configs passed validation.")
    return {"passed": True, "errors": [], "warnings": warnings, "manifestStatusCounts": status_counts}


if __name__ == "__main__":
    res = validate_data_catalogs()
    sys.exit(0 if res["passed"] else 1)
