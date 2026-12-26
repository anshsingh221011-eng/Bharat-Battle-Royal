"""
bootstrap_project.py — Unreal Engine 5.9 Editor Automation
Creates the complete /Game folder structure, Enhanced Input actions & mapping context
(Keyboard, Mouse2D look, Gamepad sticks/buttons), and imports DataTable JSON catalogs
from /unreal_project/Data/. Safe for repeated runs; returns structured status dict.
"""
import os
import unreal

GAME_FOLDERS = [
    "/Game/Maps",
    "/Game/Data",
    "/Game/Data/Assets",
    "/Game/Input",
    "/Game/Input/Actions",
    "/Game/Blueprints/Core",
    "/Game/Blueprints/Characters",
    "/Game/Blueprints/World",
    "/Game/Blueprints/Training",
    "/Game/UI/Widgets",
    "/Game/UI/Textures",
    "/Game/Materials/Master",
    "/Game/Materials/Instances",
    "/Game/Materials/Terrain",
    "/Game/Materials/Water",
    "/Game/Characters/Hero",
    "/Game/Characters/Headgear",
    "/Game/Animations/Locomotion",
    "/Game/Animations/Emotes",
    "/Game/Environment/OldCity/Meshes",
    "/Game/Environment/Riverfront/Meshes",
    "/Game/Environment/ModernCity/Meshes",
    "/Game/Environment/Village/Meshes",
    "/Game/Environment/Railway/Meshes",
    "/Game/Environment/Industrial/Meshes",
    "/Game/Environment/Forest/Meshes",
    "/Game/Environment/Forest/Rocks",
    "/Game/Environment/Roads/Meshes",
    "/Game/Environment/StreetProps",
    "/Game/Environment/Lighting",
    "/Game/Environment/Interiors/Openings",
    "/Game/Environment/Interiors/Props",
    "/Game/Audio/Ambience",
    "/Game/Audio/SFX",
    "/Game/Audio/Music",
    "/Game/VFX/Weather",
    "/Game/PCG",
]

INPUT_ACTIONS = [
    ("IA_Move", unreal.InputActionValueType.AXIS2D),
    ("IA_Look", unreal.InputActionValueType.AXIS2D),
    ("IA_Jump", unreal.InputActionValueType.BOOLEAN),
    ("IA_Sprint", unreal.InputActionValueType.BOOLEAN),
    ("IA_CrouchSlide", unreal.InputActionValueType.BOOLEAN),
    ("IA_VaultClimb", unreal.InputActionValueType.BOOLEAN),
    ("IA_Emote", unreal.InputActionValueType.BOOLEAN),
    ("IA_Pause", unreal.InputActionValueType.BOOLEAN),
    ("IA_DropFromAircraft", unreal.InputActionValueType.BOOLEAN),
    ("IA_DeployParachute", unreal.InputActionValueType.BOOLEAN),
]

DATA_TABLES = [
    ("DT_Districts.json", "DT_Districts", "/Script/BharatBattleRoyale.BharatDistrictRow"),
    ("DT_InteriorLayouts.json", "DT_InteriorLayouts", "/Script/BharatBattleRoyale.BharatInteriorLayoutRow"),
    ("DT_TrainingCourses.json", "DT_TrainingCourses", "/Script/BharatBattleRoyale.BharatTrainingCourseRow"),
    ("DT_Cosmetics.json", "DT_Cosmetics", "/Script/BharatBattleRoyale.BharatCosmeticRow"),
]


def _make_key(key_name):
    k = unreal.Key()
    k.import_text(key_name)
    return k


def ensure_folders(report):
    eal = unreal.EditorAssetLibrary
    for folder in GAME_FOLDERS:
        if eal.does_directory_exist(folder):
            report["skipped"].append(f"Folder:{folder}")
            continue
        if eal.make_directory(folder):
            report["created"].append(f"Folder:{folder}")
            unreal.log(f"[Bharat] Created folder: {folder}")
        else:
            report["errors"].append(f"Failed to create folder: {folder}")


def create_enhanced_inputs(report):
    asset_tools = unreal.AssetToolsHelpers.get_asset_tools()
    eal = unreal.EditorAssetLibrary

    created_actions = {}
    for name, value_type in INPUT_ACTIONS:
        path = f"/Game/Input/Actions/{name}"
        if eal.does_asset_exist(path):
            created_actions[name] = eal.load_asset(path)
            report["skipped"].append(f"InputAction:{name}")
            continue
        factory = unreal.InputAction_Factory()
        action = asset_tools.create_asset(name, "/Game/Input/Actions", unreal.InputAction, factory)
        if action:
            action.set_editor_property("value_type", value_type)
            eal.save_loaded_asset(action)
            created_actions[name] = action
            report["created"].append(f"InputAction:{name}")
            unreal.log(f"[Bharat] Created InputAction: {path}")
        else:
            report["errors"].append(f"Failed to create InputAction: {path}")

    imc_path = "/Game/Input/IMC_BharatDefault"
    if eal.does_asset_exist(imc_path):
        report["skipped"].append("InputMappingContext:IMC_BharatDefault")
        return

    imc_factory = unreal.InputMappingContext_Factory()
    imc = asset_tools.create_asset("IMC_BharatDefault", "/Game/Input", unreal.InputMappingContext, imc_factory)
    if not imc:
        report["errors"].append(f"Failed to create InputMappingContext: {imc_path}")
        return

    # (action_name, key_name, negate, swizzle_yxz)
    key_bindings = [
        # Keyboard movement
        ("IA_Move", "W", False, True),
        ("IA_Move", "S", True, True),
        ("IA_Move", "D", False, False),
        ("IA_Move", "A", True, False),
        # Gamepad movement & look
        ("IA_Move", "Gamepad_Left2D", False, False),
        ("IA_Look", "Mouse2D", False, False),
        ("IA_Look", "Gamepad_Right2D", False, False),
        # Keyboard + Gamepad actions
        ("IA_Jump", "SpaceBar", False, False),
        ("IA_Jump", "Gamepad_FaceButton_Bottom", False, False),
        ("IA_Sprint", "LeftShift", False, False),
        ("IA_Sprint", "Gamepad_LeftThumbstick", False, False),
        ("IA_CrouchSlide", "C", False, False),
        ("IA_CrouchSlide", "Gamepad_FaceButton_Right", False, False),
        ("IA_VaultClimb", "E", False, False),
        ("IA_VaultClimb", "Gamepad_FaceButton_Top", False, False),
        ("IA_Emote", "B", False, False),
        ("IA_Emote", "Gamepad_DPad_Down", False, False),
        ("IA_Pause", "Escape", False, False),
        ("IA_Pause", "Gamepad_Special_Right", False, False),
        ("IA_DropFromAircraft", "F", False, False),
        ("IA_DropFromAircraft", "Gamepad_FaceButton_Left", False, False),
        ("IA_DeployParachute", "SpaceBar", False, False),
        ("IA_DeployParachute", "Gamepad_FaceButton_Bottom", False, False),
    ]
    for action_name, key_name, negate, swizzle in key_bindings:
        act = created_actions.get(action_name)
        if not act:
            report["errors"].append(f"Missing action for key binding: {action_name} -> {key_name}")
            continue
        mapping = imc.map_key(act, _make_key(key_name))
        if swizzle or negate:
            # UE5 Python returns a copied TArray for struct array properties; write back explicitly.
            mods = list(mapping.get_editor_property("modifiers"))
            if swizzle:
                mods.append(unreal.InputModifierSwizzleAxis())
            if negate:
                mods.append(unreal.InputModifierNegate())
            mapping.set_editor_property("modifiers", mods)

    if eal.save_loaded_asset(imc):
        report["created"].append("InputMappingContext:IMC_BharatDefault")
        unreal.log(f"[Bharat] Created Mapping Context: {imc_path}")
    else:
        report["errors"].append(f"Failed to save Mapping Context: {imc_path}")


def import_data_tables(report):
    proj_dir = unreal.Paths.project_dir()
    data_dir = os.path.join(proj_dir, "Data")
    asset_tools = unreal.AssetToolsHelpers.get_asset_tools()
    eal = unreal.EditorAssetLibrary

    for filename, asset_name, struct_path in DATA_TABLES:
        src = os.path.join(data_dir, filename)
        dest = f"/Game/Data/{asset_name}"
        if not os.path.exists(src):
            report["errors"].append(f"Missing data JSON: {src}")
            continue

        row_struct = unreal.load_object(None, struct_path)
        if not row_struct:
            report["errors"].append(f"C++ struct not found (compile BharatBattleRoyaleEditor first): {struct_path}")
            continue

        if eal.does_asset_exist(dest):
            dt = eal.load_asset(dest)
            if dt and unreal.DataTableFunctionLibrary.fill_data_table_from_json_file(dt, src):
                eal.save_loaded_asset(dt)
                report["skipped"].append(f"DataTableRefreshed:{asset_name}")
                unreal.log(f"[Bharat] Refreshed existing DataTable: {dest}")
            else:
                report["errors"].append(f"Failed refreshing DataTable: {dest}")
            continue

        dt_factory = unreal.DataTableFactory()
        dt_factory.set_editor_property("struct", row_struct)
        dt = asset_tools.create_asset(asset_name, "/Game/Data", unreal.DataTable, dt_factory)
        if not dt:
            report["errors"].append(f"Failed to create DataTable asset: {dest}")
            continue

        if unreal.DataTableFunctionLibrary.fill_data_table_from_json_file(dt, src):
            eal.save_loaded_asset(dt)
            report["created"].append(f"DataTable:{asset_name}")
            unreal.log(f"[Bharat] Imported JSON DataTable: {dest}")
        else:
            report["errors"].append(f"fill_data_table_from_json_file failed for {src} -> {struct_path}")


def run():
    report = {"step": "bootstrap_project", "created": [], "skipped": [], "errors": []}
    ensure_folders(report)
    create_enhanced_inputs(report)
    import_data_tables(report)
    unreal.log(
        f"[Bharat] Bootstrap done: created={len(report['created'])}, "
        f"skipped={len(report['skipped'])}, errors={len(report['errors'])}"
    )
    return report


if __name__ == "__main__":
    result = run()
    if result["errors"]:
        raise RuntimeError(f"bootstrap_project failed with {len(result['errors'])} error(s): {result['errors']}")
