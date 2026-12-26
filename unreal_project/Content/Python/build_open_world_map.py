"""
build_open_world_map.py — Unreal Engine 5.9 Open World & Menu Maps Assembly Script
Idempotently assembles:
- /Game/Maps/L_Splash, /Game/Maps/L_MainMenu, /Game/Maps/L_Loading
- /Game/Maps/L_BharatOpenWorld with 7 organic Indian districts, 11 furnished interior
  ABharatModularBuilding actors linked to DT_InteriorLayouts, BharatAtmosphereManager,
  riverfront water plane anchor, organic road corridor markers, NavMeshBoundsVolume,
  and PCG Forest & Hills vegetation bounds.
"""
import json
import os
import unreal

OPEN_WORLD_PATH = "/Game/Maps/L_BharatOpenWorld"
AUTO_TAG = "BHARAT_AUTO_WORLD"

DISTRICT_BUILDINGS = [
    ("OldCity", "OldCity", "LivingRoom", "LivingRoom_Urban", (-62000, 18000, 0)),
    ("OldCity", "OldCity", "Bedroom", "Bedroom_Heritage", (-60500, 19200, 0)),
    ("OldCity", "OldCity", "Shop", "Shop_Bazaar", (-63400, 17400, 0)),
    ("RiverfrontGhats", "RiverfrontGhats", "Restaurant", "Restaurant_Dhaba", (-82000, 21000, 120)),
    ("ModernCity", "ModernCity", "Office", "Office_Tech", (66000, 11000, 0)),
    ("ModernCity", "ModernCity", "Apartment", "Apartment_Suite", (69200, 13400, 0)),
    ("ModernCity", "ModernCity", "Kitchen", "Kitchen_Modern", (67800, 14800, 0)),
    ("ModernCity", "ModernCity", "Bathroom", "Bathroom_Standard", (68500, 14800, 0)),
    ("Village", "Village", "VillageHouse", "VillageHouse_Courtyard", (-56000, -64000, 180)),
    ("RailwayDistrict", "RailwayDistrict", "RailwayInterior", "Railway_WaitingHall", (58000, -62000, 0)),
    ("IndustrialDistrict", "IndustrialDistrict", "Warehouse", "Warehouse_Depot", (4000, -78000, 0)),
]

# Organic curved corridor anchor waypoints linking the 7 districts (non-grid layout)
ROAD_CORRIDORS = [
    ("OldCity_To_Ghats", (-72000, 20400, 0)),
    ("OldCity_To_ModernCity", (4000, 16200, 0)),
    ("OldCity_To_Village", (-58400, -23000, 90)),
    ("Village_To_Industrial", (-24000, -71500, 80)),
    ("Industrial_To_Railway", (31000, -70800, 0)),
    ("ModernCity_To_Railway", (63200, -25000, 0)),
    ("ModernCity_To_Forest", (35000, 49000, 420)),
]


def _open_or_create_level(level_sub, path):
    if unreal.EditorAssetLibrary.does_asset_exist(path):
        level_sub.load_level(path)
        return False
    level_sub.new_level(path)
    return True


def _clear_auto_actors(actor_sub):
    for actor in actor_sub.get_all_level_actors():
        if actor and AUTO_TAG in actor.get_editor_property("tags"):
            actor_sub.destroy_actor(actor)


def _tag(actor):
    actor.set_editor_property("tags", [AUTO_TAG])
    return actor


def _setup_shell_map(level_sub, actor_sub, map_path, label, report):
    is_new = _open_or_create_level(level_sub, map_path)
    _clear_auto_actors(actor_sub)
    sun = _tag(actor_sub.spawn_actor_from_class(unreal.DirectionalLight, unreal.Vector(0, 0, 500), unreal.Rotator(-20, -35, 0)))
    sun.set_actor_label(f"Sun_{label}")
    sky = _tag(actor_sub.spawn_actor_from_class(unreal.SkyAtmosphere, unreal.Vector(0, 0, 0)))
    sky.set_actor_label(f"Sky_{label}")
    cam = _tag(actor_sub.spawn_actor_from_class(unreal.CameraActor, unreal.Vector(-900, 0, 240), unreal.Rotator(-8, 0, 0)))
    cam.set_actor_label(f"Camera_{label}")
    if level_sub.save_current_level():
        (report["created"] if is_new else report["skipped"]).append(f"Map:{map_path}")
    else:
        report["errors"].append(f"Failed saving shell map: {map_path}")


def _build_open_world(level_sub, actor_sub, report):
    eal = unreal.EditorAssetLibrary
    is_new = _open_or_create_level(level_sub, OPEN_WORLD_PATH)
    _clear_auto_actors(actor_sub)

    sun = _tag(actor_sub.spawn_actor_from_class(unreal.DirectionalLight, unreal.Vector(0, 0, 2500), unreal.Rotator(-24, -40, 0)))
    sun.set_actor_label("Sun_OpenWorld_GoldenHour")
    sun.set_folder_path("Lighting")
    sky_atm = _tag(actor_sub.spawn_actor_from_class(unreal.SkyAtmosphere, unreal.Vector(0, 0, 0)))
    sky_atm.set_actor_label("SkyAtmosphere_OpenWorld")
    sky_atm.set_folder_path("Lighting")
    sky_light = _tag(actor_sub.spawn_actor_from_class(unreal.SkyLight, unreal.Vector(0, 0, 1500)))
    sky_light.set_actor_label("SkyLight_OpenWorld")
    sky_light.set_folder_path("Lighting")
    fog = _tag(actor_sub.spawn_actor_from_class(unreal.ExponentialHeightFog, unreal.Vector(0, 0, 0)))
    fog.set_actor_label("HeightFog_OpenWorld")
    fog.set_folder_path("Lighting")

    atm_mgr_cls = unreal.load_class(None, "/Script/BharatBattleRoyale.BharatAtmosphereManager")
    if atm_mgr_cls:
        atm = _tag(actor_sub.spawn_actor_from_class(atm_mgr_cls, unreal.Vector(0, 0, 800)))
        atm.set_actor_label("BharatAtmosphereManager_OpenWorld")
        atm.set_folder_path("Lighting")
        atm.set_editor_property("SunLight", sun)
        atm.set_editor_property("HeightFog", fog)
    else:
        report["errors"].append("Class not found: BharatAtmosphereManager (compile C++ first)")

    start = _tag(actor_sub.spawn_actor_from_class(unreal.PlayerStart, unreal.Vector(-60000, 20000, 200), unreal.Rotator(0, 180, 0)))
    start.set_actor_label("PlayerStart_RiverfrontOldCity")
    start.set_folder_path("Spawns")

    # Riverfront water plane anchor using M_Bharat_RiverWater_Master
    plane_mesh = unreal.load_asset("/Engine/BasicShapes/Plane.Plane")
    water_mat = eal.load_asset("/Game/Materials/Master/M_Bharat_RiverWater_Master") if eal.does_asset_exist("/Game/Materials/Master/M_Bharat_RiverWater_Master") else None
    if plane_mesh:
        water_actor = _tag(actor_sub.spawn_actor_from_object(plane_mesh, unreal.Vector(-98000, 22000, -140)))
        water_actor.set_actor_scale3d(unreal.Vector(220.0, 950.0, 1.0))
        water_actor.set_actor_label("ANCHOR_RiverWaterSurface_Ghats")
        water_actor.set_folder_path("Districts/RiverfrontGhats")
        smc = water_actor.get_component_by_class(unreal.StaticMeshComponent)
        if smc:
            smc.set_collision_profile_name("NoCollision")
            if water_mat:
                smc.set_material(0, water_mat)

    interior_dt = eal.load_asset("/Game/Data/DT_InteriorLayouts") if eal.does_asset_exist("/Game/Data/DT_InteriorLayouts") else None
    bldg_cls = unreal.load_class(None, "/Script/BharatBattleRoyale.BharatModularBuilding")
    if bldg_cls:
        for idx, (folder, district_name, cat_name, row_name, loc) in enumerate(DISTRICT_BUILDINGS):
            actor = _tag(actor_sub.spawn_actor_from_class(bldg_cls, unreal.Vector(*loc)))
            actor.set_actor_label(f"Bldg_{district_name}_{cat_name}_{idx:02d}")
            actor.set_folder_path(f"Districts/{folder}")
            if interior_dt:
                actor.set_editor_property("InteriorLayoutsTable", interior_dt)
            actor.set_editor_property("InteriorLayoutRowName", row_name)
            actor.set_editor_property("bHasAccessibleRooftop", True)
    else:
        report["errors"].append("Class not found: BharatModularBuilding (compile C++ first)")

    # Organic district corridor spline anchor points
    for name, loc in ROAD_CORRIDORS:
        marker = _tag(actor_sub.spawn_actor_from_class(unreal.TargetPoint, unreal.Vector(*loc)))
        marker.set_actor_label(f"RoadCorridor_{name}")
        marker.set_folder_path("Roads/CorridorAnchors")

    # Aerial Entry / Skydiving aircraft flyover path anchors (380m altitude)
    for label, loc, yaw in [
        ("AerialEntry_AircraftPath_Start", (-96000, -72000, 38000), 42),
        ("AerialEntry_AircraftPath_Mid", (-6000, 8000, 38000), 42),
        ("AerialEntry_AircraftPath_End", (86000, 76000, 38000), 42),
    ]:
        ap = _tag(actor_sub.spawn_actor_from_class(unreal.TargetPoint, unreal.Vector(*loc), unreal.Rotator(0, yaw, 0)))
        ap.set_actor_label(label)
        ap.set_folder_path("AerialEntry/AircraftPath")

    # Ambient district NPC crowd spawn anchors (density driven by SaveGame->NpcCrowdDensity)
    for district_tag, loc in [
        ("OldCity", (-61800, 18400, 40)),
        ("RiverfrontGhats", (-81600, 21400, 140)),
        ("ModernCity", (66400, 11800, 40)),
        ("Village", (-55400, -63600, 200)),
        ("RailwayDistrict", (58400, -61600, 40)),
        ("IndustrialDistrict", (4400, -77400, 40)),
    ]:
        npc_pt = _tag(actor_sub.spawn_actor_from_class(unreal.TargetPoint, unreal.Vector(*loc)))
        npc_pt.set_actor_label(f"NPCAnchor_{district_tag}")
        npc_pt.set_folder_path("AI/NPCAnchors")

    # PCG Forest & Hills bounds + district navigation volume
    forest_vol = _tag(actor_sub.spawn_actor_from_class(unreal.TriggerVolume, unreal.Vector(2000, 86000, 1400)))
    forest_vol.set_actor_scale3d(unreal.Vector(280.0, 240.0, 40.0))
    forest_vol.set_actor_label("PCG_Region_ForestAndHills_Bounds")
    forest_vol.set_folder_path("Districts/ForestAndHills")

    nav_cls = unreal.load_class(None, "/Script/NavigationSystem.NavMeshBoundsVolume")
    if nav_cls:
        nav = _tag(actor_sub.spawn_actor_from_class(nav_cls, unreal.Vector(-10000, -10000, 400)))
        nav.set_actor_scale3d(unreal.Vector(1400.0, 1400.0, 30.0))
        nav.set_actor_label("NavMeshBounds_BharatOpenWorld")
        nav.set_folder_path("Navigation")

    if level_sub.save_current_level():
        (report["created"] if is_new else report["skipped"]).append(f"Map:{OPEN_WORLD_PATH}")
        unreal.log(f"[Bharat] Saved Open World map layout: {OPEN_WORLD_PATH} ({len(DISTRICT_BUILDINGS)} interior actors).")
    else:
        report["errors"].append(f"Failed saving open world level: {OPEN_WORLD_PATH}")


def run():
    report = {"step": "build_open_world_map", "created": [], "skipped": [], "errors": []}
    level_sub = unreal.get_editor_subsystem(unreal.LevelEditorSubsystem)
    actor_sub = unreal.get_editor_subsystem(unreal.EditorActorSubsystem)

    _setup_shell_map(level_sub, actor_sub, "/Game/Maps/L_Splash", "Splash", report)
    _setup_shell_map(level_sub, actor_sub, "/Game/Maps/L_MainMenu", "MainMenu", report)
    _setup_shell_map(level_sub, actor_sub, "/Game/Maps/L_Loading", "Loading", report)
    _build_open_world(level_sub, actor_sub, report)

    unreal.log(
        f"[Bharat] World maps done: created={len(report['created'])}, "
        f"skipped={len(report['skipped'])}, errors={len(report['errors'])}"
    )
    return report


if __name__ == "__main__":
    result = run()
    if result["errors"]:
        raise RuntimeError(f"build_open_world_map failed: {result['errors']}")
