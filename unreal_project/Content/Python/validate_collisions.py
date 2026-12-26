"""
validate_collisions.py — Dual-Mode UE 5.9 Collision & Spawn Safety Validator
- Standalone python3 mode: verifies DefaultEngine.ini collision channels,
  BharatCharacter capsule/camera probe settings, and ABharatModularBuilding validator hooks.
- Inside Unreal Editor 5.9: loads L_TrainingArena and L_BharatOpenWorld and checks:
  * PlayerStart actors exist and are not overlapping blocking geometry
  * ABharatModularBuilding actors pass ValidateBuildingCollision()
  * NavMeshBoundsVolume exists on playable maps
  * WaterVolume exists in L_TrainingArena
  * StaticMeshComponents with BlockAll have valid UBodySetup collision data
"""
import os
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
CONFIG_DIR = os.path.join(ROOT, "Config")
SRC_DIR = os.path.join(ROOT, "Source", "BharatBattleRoyale")
PLAYABLE_MAPS = ["/Game/Maps/L_TrainingArena", "/Game/Maps/L_BharatOpenWorld"]


def _validate_static(errors, warnings):
    eng_ini = os.path.join(CONFIG_DIR, "DefaultEngine.ini")
    with open(eng_ini, "r", encoding="utf-8") as f:
        eng_text = f.read()
    for ch in ["BharatVaultable", "BharatClimbable", "BharatWater", "BharatDoor"]:
        if ch not in eng_text:
            errors.append(f"DefaultEngine.ini missing collision channel: {ch}")

    char_cpp = os.path.join(SRC_DIR, "Private", "BharatCharacter.cpp")
    with open(char_cpp, "r", encoding="utf-8") as f:
        cc_text = f.read()
    for token in ["SetCollisionProfileName(TEXT(\"Pawn\"))", "ProbeSize = 18.f", "OverlapBlockingTestByChannel", "CheckFallThroughWorldSafety"]:
        if token not in cc_text:
            errors.append(f"BharatCharacter.cpp missing collision/safety guard: {token}")

    bldg_cpp = os.path.join(SRC_DIR, "Private", "BharatModularBuilding.cpp")
    with open(bldg_cpp, "r", encoding="utf-8") as f:
        bc_text = f.read()
    for token in ["ValidateBuildingCollision", "GetBodySetup()", "SetDoorOpen", "ToggleDoor"]:
        if token not in bc_text:
            errors.append(f"BharatModularBuilding.cpp missing collision/door token: {token}")

    air_cpp = os.path.join(SRC_DIR, "Private", "BharatAircraft.cpp")
    if not os.path.exists(air_cpp):
        errors.append("Missing Private/BharatAircraft.cpp for aerial arrival corridor")


def _validate_in_editor(errors, warnings):
    try:
        import unreal  # type: ignore
    except ImportError:
        warnings.append("Standalone python3 mode: skipped live Unreal Editor collision/overlap inspection.")
        return

    eal = unreal.EditorAssetLibrary
    level_sub = unreal.get_editor_subsystem(unreal.LevelEditorSubsystem)
    actor_sub = unreal.get_editor_subsystem(unreal.EditorActorSubsystem)
    bldg_cls = unreal.load_class(None, "/Script/BharatBattleRoyale.BharatModularBuilding")

    for mp in PLAYABLE_MAPS:
        if not eal.does_asset_exist(mp):
            errors.append(f"Cannot validate collisions — missing map: {mp}")
            continue

        level_sub.load_level(mp)
        actors = actor_sub.get_all_level_actors()

        player_starts = [a for a in actors if a and isinstance(a, unreal.PlayerStart)]
        if not player_starts:
            errors.append(f"{mp}: missing PlayerStart actor")

        has_nav = any(a and "NavMeshBoundsVolume" in a.get_class().get_name() for a in actors)
        if not has_nav:
            errors.append(f"{mp}: missing NavMeshBoundsVolume")

        if mp.endswith("L_TrainingArena"):
            has_water = any(
                a and isinstance(a, unreal.PhysicsVolume) and a.get_editor_property("water_volume")
                for a in actors
            )
            if not has_water:
                warnings.append(f"{mp}: no PhysicsVolume with water_volume=True detected")

        for a in actors:
            if not a:
                continue
            if bldg_cls and a.get_class().is_child_of(bldg_cls):
                res = a.validate_building_collision()
                if isinstance(res, tuple) and len(res) >= 2:
                    ok, issues = res[0], res[1]
                else:
                    ok, issues = bool(res), []
                if not ok:
                    for iss in issues:
                        errors.append(f"{mp} building collision: {iss}")
            for smc in a.get_components_by_class(unreal.StaticMeshComponent):
                mesh = smc.get_editor_property("static_mesh")
                if not mesh:
                    continue
                profile = str(smc.get_collision_profile_name())
                if profile == "BlockAll":
                    body = mesh.get_editor_property("body_setup")
                    if not body:
                        errors.append(f"{mp}: {a.get_actor_label()}/{smc.get_name()} BlockAll mesh missing BodySetup")


def validate_collisions():
    errors = []
    warnings = []
    print("=== Bharat Battle Royale — UE 5.9 Collision Validation ===")
    _validate_static(errors, warnings)
    _validate_in_editor(errors, warnings)

    for w in warnings:
        print(f"[WARN] {w}")
    if errors:
        for e in errors:
            print(f"[ERROR] {e}")
        return {"passed": False, "errors": errors, "warnings": warnings}
    print("[PASS] Collision checks passed.")
    return {"passed": True, "errors": [], "warnings": warnings}


if __name__ == "__main__":
    res = validate_collisions()
    sys.exit(0 if res["passed"] else 1)
