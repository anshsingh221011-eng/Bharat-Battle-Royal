"""
build_training_map.py — Unreal Engine 5.9 Playable Training Facility Assembly
Idempotently builds /Game/Maps/L_TrainingArena with:
- Courtyard staging ground, boundary parapets & NavMeshBoundsVolume
- Sprint arches, waist-high Vault hurdles (105 cm), Slide overhead frames (125 cm clearance),
  stepped Jump pads, Climb tower ledges (<= 300 cm), and Finish arch
- Golden-hour lighting rig, BharatAtmosphereManager, BharatTrainingCourseManager, 6 checkpoints
Note: Generated structural blocks are clearly tagged STAGING_GEOMETRY so validation reminds
artists to swap in final imported sandstone/modular meshes from ASSET_IMPORT_MANIFEST.json.
"""
import unreal

MAP_PATH = "/Game/Maps/L_TrainingArena"
AUTO_TAG = "BHARAT_AUTO_TRAINING"

CHECKPOINTS = [
    (0, (0.0, 1000.0, 120.0), "Sprint Gate — Hold Shift to sprint through the lane"),
    (1, (0.0, 0.0, 120.0), "Vault Hurdle — Approach barrier and tap E to vault"),
    (2, (0.0, -1000.0, 120.0), "Slide Frame — Sprint and press C to slide beneath"),
    (3, (1200.0, -1200.0, 220.0), "Jump Pads — Chain precision jumps across raised slabs"),
    (4, (1800.0, 0.0, 440.0), "Climb Tower — Scale wall ledges up to the lookout deck"),
    (5, (1000.0, 1200.0, 140.0), "Finish Arch — Cross to lock your personal best"),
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


def _tag(actor, extra_tags=None):
    tags = [AUTO_TAG] + (extra_tags or [])
    actor.set_editor_property("tags", tags)
    return actor


def _spawn_block(actor_sub, cube_mesh, mat, label, loc, scale, folder="Training/Obstacles"):
    actor = actor_sub.spawn_actor_from_object(cube_mesh, unreal.Vector(*loc))
    actor.set_actor_scale3d(unreal.Vector(*scale))
    actor.set_actor_label(label)
    actor.set_folder_path(folder)
    smc = actor.get_component_by_class(unreal.StaticMeshComponent)
    if smc:
        smc.set_collision_profile_name("BlockAll")
        if mat:
            smc.set_material(0, mat)
    return _tag(actor, ["STAGING_GEOMETRY"])


def setup_golden_hour_lighting(actor_sub, report):
    sun = _tag(actor_sub.spawn_actor_from_class(unreal.DirectionalLight, unreal.Vector(0, 0, 900), unreal.Rotator(-28, -35, 0)))
    sun.set_actor_label("Sun_GoldenHour")
    sun.set_folder_path("Lighting")
    sun_comp = sun.get_component_by_class(unreal.DirectionalLightComponent)
    if sun_comp:
        sun_comp.set_editor_property("atmosphere_sun_light", True)
        sun_comp.set_intensity(8.5)
        sun_comp.set_light_color(unreal.LinearColor(1.0, 0.78, 0.54))

    sky_atm = _tag(actor_sub.spawn_actor_from_class(unreal.SkyAtmosphere, unreal.Vector(0, 0, 0)))
    sky_atm.set_actor_label("SkyAtmosphere_Bharat")
    sky_atm.set_folder_path("Lighting")

    sky_light = _tag(actor_sub.spawn_actor_from_class(unreal.SkyLight, unreal.Vector(0, 0, 500)))
    sky_light.set_actor_label("SkyLight_Bharat")
    sky_light.set_folder_path("Lighting")
    sl_comp = sky_light.get_component_by_class(unreal.SkyLightComponent)
    if sl_comp:
        sl_comp.set_editor_property("real_time_capture", True)

    fog = _tag(actor_sub.spawn_actor_from_class(unreal.ExponentialHeightFog, unreal.Vector(0, 0, 0)))
    fog.set_actor_label("HeightFog_Bharat")
    fog.set_folder_path("Lighting")
    fog_comp = fog.get_component_by_class(unreal.ExponentialHeightFogComponent)
    if fog_comp:
        fog_comp.set_fog_density(0.008)

    atm_mgr_cls = unreal.load_class(None, "/Script/BharatBattleRoyale.BharatAtmosphereManager")
    if atm_mgr_cls:
        mgr = _tag(actor_sub.spawn_actor_from_class(atm_mgr_cls, unreal.Vector(0, 0, 200)))
        mgr.set_actor_label("BharatAtmosphereManager")
        mgr.set_folder_path("Lighting")
        mgr.set_editor_property("SunLight", sun)
        mgr.set_editor_property("HeightFog", fog)
    else:
        report["errors"].append("Class not found: BharatAtmosphereManager (compile C++ first)")


def build_course_geometry(actor_sub, report):
    eal = unreal.EditorAssetLibrary
    cube_mesh = unreal.load_asset("/Engine/BasicShapes/Cube.Cube")
    if not cube_mesh:
        report["errors"].append("Engine cube mesh not found: /Engine/BasicShapes/Cube.Cube")
        return

    mat_stone = eal.load_asset("/Game/Materials/Instances/MI_Training_CourtStone") if eal.does_asset_exist("/Game/Materials/Instances/MI_Training_CourtStone") else None
    mat_orange = eal.load_asset("/Game/Materials/Instances/MI_Training_HazardOrange") if eal.does_asset_exist("/Game/Materials/Instances/MI_Training_HazardOrange") else None
    mat_teal = eal.load_asset("/Game/Materials/Instances/MI_Training_FinishTeal") if eal.does_asset_exist("/Game/Materials/Instances/MI_Training_FinishTeal") else None
    mat_sand = eal.load_asset("/Game/Materials/Instances/MI_OldCity_Sandstone") if eal.does_asset_exist("/Game/Materials/Instances/MI_OldCity_Sandstone") else mat_stone

    # Ground courtyard slab + low sandstone perimeter walls
    _spawn_block(actor_sub, cube_mesh, mat_stone, "STAGING_TrainingCourtyardFloor", (800, 0, -50), (64.0, 64.0, 1.0), "Training/Arena")
    _spawn_block(actor_sub, cube_mesh, mat_sand, "STAGING_Wall_North", (800, 3150, 140), (64.0, 1.0, 3.0), "Training/Arena")
    _spawn_block(actor_sub, cube_mesh, mat_sand, "STAGING_Wall_South", (800, -3150, 140), (64.0, 1.0, 3.0), "Training/Arena")
    _spawn_block(actor_sub, cube_mesh, mat_sand, "STAGING_Wall_East", (3950, 0, 140), (1.0, 64.0, 3.0), "Training/Arena")
    _spawn_block(actor_sub, cube_mesh, mat_sand, "STAGING_Wall_West", (-2350, 0, 140), (1.0, 64.0, 3.0), "Training/Arena")

    # Sprint Lane arches
    for i, y in enumerate([1450, 1000, 550]):
        _spawn_block(actor_sub, cube_mesh, mat_orange, f"STAGING_SprintArch_L_{i}", (-240, y, 220), (0.6, 0.6, 4.4))
        _spawn_block(actor_sub, cube_mesh, mat_orange, f"STAGING_SprintArch_R_{i}", (240, y, 220), (0.6, 0.6, 4.4))
        _spawn_block(actor_sub, cube_mesh, mat_orange, f"STAGING_SprintArch_Top_{i}", (0, y, 420), (5.4, 0.7, 0.5))

    # Vault Hurdle Run (~105 cm tall — sits inside character Vault band 50..135 cm)
    for i, y in enumerate([220, -40, -300]):
        _spawn_block(actor_sub, cube_mesh, mat_orange, f"STAGING_VaultHurdle_{i}", (0, y, 52), (4.2, 0.5, 1.04))

    # Slide Frame Course (125 cm vertical clearance beneath overhead beam)
    for i, y in enumerate([-760, -1000, -1240]):
        _spawn_block(actor_sub, cube_mesh, mat_sand, f"STAGING_SlidePost_L_{i}", (-220, y, 160), (0.5, 0.5, 3.2))
        _spawn_block(actor_sub, cube_mesh, mat_sand, f"STAGING_SlidePost_R_{i}", (220, y, 160), (0.5, 0.5, 3.2))
        _spawn_block(actor_sub, cube_mesh, mat_orange, f"STAGING_SlideBeam_{i}", (0, y, 160), (4.8, 0.6, 0.7))

    # Precision Jump Pads (stepped elevation climb)
    jump_pads = [
        (520, -1350, 40, (2.4, 2.4, 0.8)),
        (860, -1280, 90, (2.4, 2.4, 1.0)),
        (1200, -1200, 140, (2.8, 2.8, 1.2)),
        (1520, -820, 180, (2.4, 2.4, 1.2)),
    ]
    for i, (x, y, z, sc) in enumerate(jump_pads):
        _spawn_block(actor_sub, cube_mesh, mat_teal, f"STAGING_JumpPad_{i}", (x, y, z), sc)

    # Vertical Climb Tower (stepped climb ledges <= 300 cm delta each)
    _spawn_block(actor_sub, cube_mesh, mat_sand, "STAGING_ClimbTower_Core", (1800, 0, 200), (4.5, 4.5, 4.0))
    _spawn_block(actor_sub, cube_mesh, mat_orange, "STAGING_ClimbLedge_1", (1800, -250, 120), (3.6, 0.8, 0.35))
    _spawn_block(actor_sub, cube_mesh, mat_orange, "STAGING_ClimbLedge_2", (1800, -250, 260), (3.6, 0.8, 0.35))

    # Finish Arch
    _spawn_block(actor_sub, cube_mesh, mat_teal, "STAGING_FinishArch_L", (760, 1200, 220), (0.6, 0.6, 4.4))
    _spawn_block(actor_sub, cube_mesh, mat_teal, "STAGING_FinishArch_R", (1240, 1200, 220), (0.6, 0.6, 4.4))
    _spawn_block(actor_sub, cube_mesh, mat_teal, "STAGING_FinishArch_Top", (1000, 1200, 420), (5.4, 0.7, 0.6))

    # Swimmable Training Pool Basin (water volume + rim walls)
    mat_water = eal.load_asset("/Game/Materials/Master/M_Bharat_RiverWater_Master") if eal.does_asset_exist("/Game/Materials/Master/M_Bharat_RiverWater_Master") else mat_teal
    _spawn_block(actor_sub, cube_mesh, mat_sand, "STAGING_SwimPool_RimN", (-1200, 900, 35), (8.6, 0.5, 0.7), "Training/WaterPool")
    _spawn_block(actor_sub, cube_mesh, mat_sand, "STAGING_SwimPool_RimS", (-1200, 100, 35), (8.6, 0.5, 0.7), "Training/WaterPool")
    _spawn_block(actor_sub, cube_mesh, mat_sand, "STAGING_SwimPool_RimE", (-790, 500, 35), (0.5, 8.2, 0.7), "Training/WaterPool")
    _spawn_block(actor_sub, cube_mesh, mat_sand, "STAGING_SwimPool_RimW", (-1610, 500, 35), (0.5, 8.2, 0.7), "Training/WaterPool")
    plane_mesh = unreal.load_asset("/Engine/BasicShapes/Plane.Plane")
    if plane_mesh:
        water_surface = _tag(actor_sub.spawn_actor_from_object(plane_mesh, unreal.Vector(-1200, 500, 55)), ["STAGING_GEOMETRY"])
        water_surface.set_actor_scale3d(unreal.Vector(8.0, 8.0, 1.0))
        water_surface.set_actor_label("STAGING_SwimPool_WaterSurface")
        water_surface.set_folder_path("Training/WaterPool")
        w_smc = water_surface.get_component_by_class(unreal.StaticMeshComponent)
        if w_smc:
            w_smc.set_collision_profile_name("NoCollision")
            if mat_water:
                w_smc.set_material(0, mat_water)

    phys_vol_cls = unreal.load_class(None, "/Script/Engine.PhysicsVolume")
    if phys_vol_cls:
        pool_vol = _tag(actor_sub.spawn_actor_from_class(phys_vol_cls, unreal.Vector(-1200, 500, -40)))
        pool_vol.set_actor_scale3d(unreal.Vector(4.0, 4.0, 1.4))
        pool_vol.set_actor_label("WaterVolume_TrainingPool")
        pool_vol.set_folder_path("Training/WaterPool")
        pool_vol.set_editor_property("water_volume", True)

    # NPC Coach Anchor near start staging area
    coach_anchor = _tag(actor_sub.spawn_actor_from_class(unreal.TargetPoint, unreal.Vector(280, 1750, 100), unreal.Rotator(0, -145, 0)))
    coach_anchor.set_actor_label("NPCAnchor_TrainingCoach")
    coach_anchor.set_folder_path("Training/NPCAnchors")

    # NavMesh Bounds Volume covering courtyard
    nav_cls = unreal.load_class(None, "/Script/NavigationSystem.NavMeshBoundsVolume")
    if nav_cls:
        nav = _tag(actor_sub.spawn_actor_from_class(nav_cls, unreal.Vector(800, 0, 200)))
        nav.set_actor_scale3d(unreal.Vector(34.0, 34.0, 6.0))
        nav.set_actor_label("NavMeshBounds_TrainingArena")
        nav.set_folder_path("Training/Navigation")
    else:
        report["errors"].append("NavMeshBoundsVolume class unavailable")


def run():
    report = {"step": "build_training_map", "created": [], "skipped": [], "errors": []}
    level_sub = unreal.get_editor_subsystem(unreal.LevelEditorSubsystem)
    actor_sub = unreal.get_editor_subsystem(unreal.EditorActorSubsystem)

    is_new = _open_or_create_level(level_sub, MAP_PATH)
    _clear_auto_actors(actor_sub)

    setup_golden_hour_lighting(actor_sub, report)
    build_course_geometry(actor_sub, report)

    start = _tag(actor_sub.spawn_actor_from_class(unreal.PlayerStart, unreal.Vector(0, 1800, 120), unreal.Rotator(0, -90, 0)))
    start.set_actor_label("PlayerStart_Training")
    start.set_folder_path("Training/Spawns")

    mgr_cls = unreal.load_class(None, "/Script/BharatBattleRoyale.BharatTrainingCourseManager")
    cp_cls = unreal.load_class(None, "/Script/BharatBattleRoyale.BharatTrainingCheckpoint")

    if mgr_cls:
        mgr = _tag(actor_sub.spawn_actor_from_class(mgr_cls, unreal.Vector(0, 0, 100)))
        mgr.set_actor_label("TrainingCourseManager_FullParkour")
        mgr.set_folder_path("Training/Logic")
        mgr.set_editor_property("ActiveCourseId", "FullParkour")
        mgr.set_editor_property("RequiredCheckpoints", len(CHECKPOINTS))
        mgr.set_editor_property("ResetSpawnTransform", start.get_actor_transform())
    else:
        report["errors"].append("Class not found: BharatTrainingCourseManager (compile C++ first)")

    if cp_cls:
        for idx, loc, hint in CHECKPOINTS:
            cp = _tag(actor_sub.spawn_actor_from_class(cp_cls, unreal.Vector(*loc)))
            cp.set_actor_label(f"Checkpoint_{idx:02d}")
            cp.set_folder_path("Training/Checkpoints")
            cp.set_editor_property("CheckpointIndex", idx)
            cp.set_editor_property("CourseId", "FullParkour")
            cp.set_editor_property("TutorialPrompt", unreal.Text(hint))
    else:
        report["errors"].append("Class not found: BharatTrainingCheckpoint (compile C++ first)")

    if level_sub.save_current_level():
        (report["created"] if is_new else report["skipped"]).append(f"Map:{MAP_PATH}")
        unreal.log(f"[Bharat] Saved playable Training Arena map: {MAP_PATH}")
    else:
        report["errors"].append(f"Failed saving level: {MAP_PATH}")
    return report


if __name__ == "__main__":
    result = run()
    if result["errors"]:
        raise RuntimeError(f"build_training_map failed: {result['errors']}")
