"""
build_pbr_materials.py — Unreal Engine 5.9 PBR Master Material & Instance Generator
Creates 4 parameterized PBR Master Materials (Architecture with BaseColor/Normal/ORM/Wetness
texture hooks, River Water with Fresnel/Panner flow, Terrain ground master, and Masked Foliage
master) plus 16 district & training Material Instances. Idempotent and error-tracked.
"""
import unreal

MASTER_DIR = "/Game/Materials/Master"
INSTANCE_DIR = "/Game/Materials/Instances"

DISTRICT_INSTANCES = {
    "MI_OldCity_Sandstone":     {"BaseTint": (0.85, 0.62, 0.37, 1.0), "Roughness": 0.78, "Metallic": 0.00, "Weathering": 0.35, "Wetness": 0.00},
    "MI_OldCity_OchrePlaster":  {"BaseTint": (0.74, 0.48, 0.24, 1.0), "Roughness": 0.84, "Metallic": 0.00, "Weathering": 0.45, "Wetness": 0.00},
    "MI_Ghats_WetStone":        {"BaseTint": (0.68, 0.50, 0.32, 1.0), "Roughness": 0.42, "Metallic": 0.00, "Weathering": 0.55, "Wetness": 0.65},
    "MI_Metro_Concrete":        {"BaseTint": (0.78, 0.82, 0.87, 1.0), "Roughness": 0.62, "Metallic": 0.00, "Weathering": 0.15, "Wetness": 0.00},
    "MI_Metro_CurtainGlass":    {"BaseTint": (0.16, 0.44, 0.56, 1.0), "Roughness": 0.08, "Metallic": 0.85, "Weathering": 0.05, "Wetness": 0.00},
    "MI_Village_Terracotta":    {"BaseTint": (0.72, 0.33, 0.19, 1.0), "Roughness": 0.82, "Metallic": 0.00, "Weathering": 0.40, "Wetness": 0.00},
    "MI_Village_MudWall":       {"BaseTint": (0.82, 0.65, 0.42, 1.0), "Roughness": 0.90, "Metallic": 0.00, "Weathering": 0.50, "Wetness": 0.00},
    "MI_Railway_RedBrick":      {"BaseTint": (0.69, 0.26, 0.21, 1.0), "Roughness": 0.80, "Metallic": 0.00, "Weathering": 0.42, "Wetness": 0.05},
    "MI_Industrial_Steel":      {"BaseTint": (0.36, 0.40, 0.47, 1.0), "Roughness": 0.38, "Metallic": 0.78, "Weathering": 0.48, "Wetness": 0.00},
    "MI_Industrial_Rust":       {"BaseTint": (0.64, 0.29, 0.14, 1.0), "Roughness": 0.68, "Metallic": 0.35, "Weathering": 0.62, "Wetness": 0.00},
    "MI_Forest_MossStone":      {"BaseTint": (0.30, 0.42, 0.28, 1.0), "Roughness": 0.86, "Metallic": 0.00, "Weathering": 0.58, "Wetness": 0.25},
    "MI_Bazaar_FabricSaffron":  {"BaseTint": (1.00, 0.48, 0.09, 1.0), "Roughness": 0.92, "Metallic": 0.00, "Weathering": 0.20, "Wetness": 0.00},
    "MI_Bazaar_FabricTeal":     {"BaseTint": (0.00, 0.72, 0.62, 1.0), "Roughness": 0.92, "Metallic": 0.00, "Weathering": 0.20, "Wetness": 0.00},
    "MI_Training_CourtStone":   {"BaseTint": (0.80, 0.72, 0.60, 1.0), "Roughness": 0.76, "Metallic": 0.00, "Weathering": 0.22, "Wetness": 0.00},
    "MI_Training_HazardOrange": {"BaseTint": (0.96, 0.42, 0.08, 1.0), "Roughness": 0.48, "Metallic": 0.10, "Weathering": 0.12, "Wetness": 0.00},
    "MI_Training_FinishTeal":   {"BaseTint": (0.04, 0.78, 0.68, 1.0), "Roughness": 0.36, "Metallic": 0.25, "Weathering": 0.05, "Wetness": 0.00},
}


def _assign_default_texture(expr, asset_path):
    tex = unreal.EditorAssetLibrary.load_asset(asset_path)
    if tex:
        expr.set_editor_property("texture", tex)
    else:
        unreal.log_warning(f"[Bharat] Default texture not found for sampler binding: {asset_path}")


def create_architecture_master(report):
    path = f"{MASTER_DIR}/M_Bharat_Architecture_Master"
    eal = unreal.EditorAssetLibrary
    mel = unreal.MaterialEditingLibrary
    if eal.does_asset_exist(path):
        report["skipped"].append("Material:M_Bharat_Architecture_Master")
        return eal.load_asset(path)

    asset_tools = unreal.AssetToolsHelpers.get_asset_tools()
    mat = asset_tools.create_asset("M_Bharat_Architecture_Master", MASTER_DIR, unreal.Material, unreal.MaterialFactoryNew())
    if not mat:
        report["errors"].append(f"Failed creating {path}")
        return None

    # Texture parameter slots ready for Quixel/Fab ORM workflow
    tex_base = mel.create_material_expression(mat, unreal.MaterialExpressionTextureSampleParameter2D, -980, -340)
    tex_base.set_editor_property("parameter_name", "BaseColorMap")
    tex_base.set_editor_property("sampler_type", unreal.MaterialSamplerType.SAMPLERTYPE_COLOR)
    _assign_default_texture(tex_base, "/Engine/EngineResources/DefaultTexture.DefaultTexture")

    tex_normal = mel.create_material_expression(mat, unreal.MaterialExpressionTextureSampleParameter2D, -980, 260)
    tex_normal.set_editor_property("parameter_name", "NormalMap")
    tex_normal.set_editor_property("sampler_type", unreal.MaterialSamplerType.SAMPLERTYPE_NORMAL)
    _assign_default_texture(tex_normal, "/Engine/EngineMaterials/DefaultNormal.DefaultNormal")

    tex_orm = mel.create_material_expression(mat, unreal.MaterialExpressionTextureSampleParameter2D, -980, -40)
    tex_orm.set_editor_property("parameter_name", "ORMMap")
    tex_orm.set_editor_property("sampler_type", unreal.MaterialSamplerType.SAMPLERTYPE_LINEAR_COLOR)
    _assign_default_texture(tex_orm, "/Engine/EngineResources/WhiteSquareTexture.WhiteSquareTexture")

    use_tex = mel.create_material_expression(mat, unreal.MaterialExpressionScalarParameter, -680, -440)
    use_tex.set_editor_property("parameter_name", "UseTextureMaps")
    use_tex.set_editor_property("default_value", 0.0)

    tint_param = mel.create_material_expression(mat, unreal.MaterialExpressionVectorParameter, -680, -240)
    tint_param.set_editor_property("parameter_name", "BaseTint")
    tint_param.set_editor_property("default_value", unreal.LinearColor(0.85, 0.62, 0.37, 1.0))

    rough_param = mel.create_material_expression(mat, unreal.MaterialExpressionScalarParameter, -680, 20)
    rough_param.set_editor_property("parameter_name", "Roughness")
    rough_param.set_editor_property("default_value", 0.72)

    metal_param = mel.create_material_expression(mat, unreal.MaterialExpressionScalarParameter, -680, 140)
    metal_param.set_editor_property("parameter_name", "Metallic")
    metal_param.set_editor_property("default_value", 0.0)

    weather_param = mel.create_material_expression(mat, unreal.MaterialExpressionScalarParameter, -680, 260)
    weather_param.set_editor_property("parameter_name", "Weathering")
    weather_param.set_editor_property("default_value", 0.30)

    wet_param = mel.create_material_expression(mat, unreal.MaterialExpressionScalarParameter, -680, 380)
    wet_param.set_editor_property("parameter_name", "Wetness")
    wet_param.set_editor_property("default_value", 0.0)

    # Multiply tint with optional texture BaseColor
    mul_tex_tint = mel.create_material_expression(mat, unreal.MaterialExpressionMultiply, -500, -340)
    mel.connect_material_expressions(tex_base, "RGB", mul_tex_tint, "A")
    mel.connect_material_expressions(tint_param, "", mul_tex_tint, "B")

    lerp_src = mel.create_material_expression(mat, unreal.MaterialExpressionLinearInterpolate, -320, -260)
    mel.connect_material_expressions(tint_param, "", lerp_src, "A")
    mel.connect_material_expressions(mul_tex_tint, "", lerp_src, "B")
    mel.connect_material_expressions(use_tex, "", lerp_src, "Alpha")

    darken_mul = mel.create_material_expression(mat, unreal.MaterialExpressionMultiply, -320, -100)
    darken_mul.set_editor_property("const_b", 0.70)
    mel.connect_material_expressions(lerp_src, "", darken_mul, "A")

    lerp_base = mel.create_material_expression(mat, unreal.MaterialExpressionLinearInterpolate, -120, -220)
    mel.connect_material_expressions(lerp_src, "", lerp_base, "A")
    mel.connect_material_expressions(darken_mul, "", lerp_base, "B")
    mel.connect_material_expressions(weather_param, "", lerp_base, "Alpha")

    # ORM-driven Roughness/Metallic with Wetness darkening rough response
    lerp_rough_tex = mel.create_material_expression(mat, unreal.MaterialExpressionLinearInterpolate, -420, 0)
    mel.connect_material_expressions(rough_param, "", lerp_rough_tex, "A")
    mel.connect_material_expressions(tex_orm, "G", lerp_rough_tex, "B")
    mel.connect_material_expressions(use_tex, "", lerp_rough_tex, "Alpha")

    wet_rough = mel.create_material_expression(mat, unreal.MaterialExpressionLinearInterpolate, -180, 40)
    wet_rough.set_editor_property("const_b", 0.18)
    mel.connect_material_expressions(lerp_rough_tex, "", wet_rough, "A")
    mel.connect_material_expressions(wet_param, "", wet_rough, "Alpha")

    lerp_metal_tex = mel.create_material_expression(mat, unreal.MaterialExpressionLinearInterpolate, -420, 140)
    mel.connect_material_expressions(metal_param, "", lerp_metal_tex, "A")
    mel.connect_material_expressions(tex_orm, "B", lerp_metal_tex, "B")
    mel.connect_material_expressions(use_tex, "", lerp_metal_tex, "Alpha")

    mel.connect_material_property(lerp_base, "", unreal.MaterialProperty.MP_BASE_COLOR)
    mel.connect_material_property(wet_rough, "", unreal.MaterialProperty.MP_ROUGHNESS)
    mel.connect_material_property(lerp_metal_tex, "", unreal.MaterialProperty.MP_METALLIC)
    mel.connect_material_property(tex_normal, "RGB", unreal.MaterialProperty.MP_NORMAL)
    mel.connect_material_property(tex_orm, "R", unreal.MaterialProperty.MP_AMBIENT_OCCLUSION)

    mel.recompile_material(mat)
    eal.save_loaded_asset(mat)
    report["created"].append("Material:M_Bharat_Architecture_Master")
    unreal.log(f"[Bharat] Created PBR Master Material with ORM/Normal slots: {path}")
    return mat


def create_river_water_master(report):
    path = f"{MASTER_DIR}/M_Bharat_RiverWater_Master"
    eal = unreal.EditorAssetLibrary
    mel = unreal.MaterialEditingLibrary
    if eal.does_asset_exist(path):
        report["skipped"].append("Material:M_Bharat_RiverWater_Master")
        return eal.load_asset(path)

    asset_tools = unreal.AssetToolsHelpers.get_asset_tools()
    mat = asset_tools.create_asset("M_Bharat_RiverWater_Master", MASTER_DIR, unreal.Material, unreal.MaterialFactoryNew())
    if not mat:
        report["errors"].append(f"Failed creating {path}")
        return None
    mat.set_editor_property("blend_mode", unreal.BlendMode.BLEND_TRANSLUCENT)

    shallow = mel.create_material_expression(mat, unreal.MaterialExpressionVectorParameter, -600, -240)
    shallow.set_editor_property("parameter_name", "WaterColor")
    shallow.set_editor_property("default_value", unreal.LinearColor(0.06, 0.50, 0.54, 1.0))

    deep = mel.create_material_expression(mat, unreal.MaterialExpressionVectorParameter, -600, -80)
    deep.set_editor_property("parameter_name", "DeepColor")
    deep.set_editor_property("default_value", unreal.LinearColor(0.02, 0.22, 0.30, 1.0))

    fresnel = mel.create_material_expression(mat, unreal.MaterialExpressionFresnel, -600, 80)
    color_lerp = mel.create_material_expression(mat, unreal.MaterialExpressionLinearInterpolate, -280, -140)
    mel.connect_material_expressions(shallow, "", color_lerp, "A")
    mel.connect_material_expressions(deep, "", color_lerp, "B")
    mel.connect_material_expressions(fresnel, "", color_lerp, "Alpha")

    panner = mel.create_material_expression(mat, unreal.MaterialExpressionPanner, -820, 260)
    panner.set_editor_property("speed_x", 0.03)
    panner.set_editor_property("speed_y", 0.015)

    flow_norm = mel.create_material_expression(mat, unreal.MaterialExpressionTextureSampleParameter2D, -560, 260)
    flow_norm.set_editor_property("parameter_name", "WaterNormalMap")
    flow_norm.set_editor_property("sampler_type", unreal.MaterialSamplerType.SAMPLERTYPE_NORMAL)
    _assign_default_texture(flow_norm, "/Engine/EngineMaterials/DefaultNormal.DefaultNormal")
    mel.connect_material_expressions(panner, "", flow_norm, "UVs")

    rough = mel.create_material_expression(mat, unreal.MaterialExpressionScalarParameter, -320, 40)
    rough.set_editor_property("parameter_name", "Roughness")
    rough.set_editor_property("default_value", 0.08)

    opacity = mel.create_material_expression(mat, unreal.MaterialExpressionScalarParameter, -320, 160)
    opacity.set_editor_property("parameter_name", "Opacity")
    opacity.set_editor_property("default_value", 0.84)

    mel.connect_material_property(color_lerp, "", unreal.MaterialProperty.MP_BASE_COLOR)
    mel.connect_material_property(rough, "", unreal.MaterialProperty.MP_ROUGHNESS)
    mel.connect_material_property(opacity, "", unreal.MaterialProperty.MP_OPACITY)
    mel.connect_material_property(flow_norm, "RGB", unreal.MaterialProperty.MP_NORMAL)

    mel.recompile_material(mat)
    eal.save_loaded_asset(mat)
    report["created"].append("Material:M_Bharat_RiverWater_Master")
    unreal.log(f"[Bharat] Created Water Master Material with Fresnel/Panner: {path}")
    return mat


def create_terrain_master(report):
    path = f"{MASTER_DIR}/M_Bharat_Terrain_Master"
    eal = unreal.EditorAssetLibrary
    mel = unreal.MaterialEditingLibrary
    if eal.does_asset_exist(path):
        report["skipped"].append("Material:M_Bharat_Terrain_Master")
        return eal.load_asset(path)

    asset_tools = unreal.AssetToolsHelpers.get_asset_tools()
    mat = asset_tools.create_asset("M_Bharat_Terrain_Master", MASTER_DIR, unreal.Material, unreal.MaterialFactoryNew())
    if not mat:
        report["errors"].append(f"Failed creating {path}")
        return None

    soil_col = mel.create_material_expression(mat, unreal.MaterialExpressionVectorParameter, -480, -140)
    soil_col.set_editor_property("parameter_name", "PrimaryGroundTint")
    soil_col.set_editor_property("default_value", unreal.LinearColor(0.56, 0.41, 0.27, 1.0))

    rough = mel.create_material_expression(mat, unreal.MaterialExpressionScalarParameter, -480, 40)
    rough.set_editor_property("parameter_name", "Roughness")
    rough.set_editor_property("default_value", 0.88)

    mel.connect_material_property(soil_col, "", unreal.MaterialProperty.MP_BASE_COLOR)
    mel.connect_material_property(rough, "", unreal.MaterialProperty.MP_ROUGHNESS)
    mel.recompile_material(mat)
    eal.save_loaded_asset(mat)
    report["created"].append("Material:M_Bharat_Terrain_Master")
    return mat


def create_foliage_master(report):
    path = f"{MASTER_DIR}/M_Bharat_Foliage_Master"
    eal = unreal.EditorAssetLibrary
    mel = unreal.MaterialEditingLibrary
    if eal.does_asset_exist(path):
        report["skipped"].append("Material:M_Bharat_Foliage_Master")
        return eal.load_asset(path)

    asset_tools = unreal.AssetToolsHelpers.get_asset_tools()
    mat = asset_tools.create_asset("M_Bharat_Foliage_Master", MASTER_DIR, unreal.Material, unreal.MaterialFactoryNew())
    if not mat:
        report["errors"].append(f"Failed creating {path}")
        return None
    mat.set_editor_property("blend_mode", unreal.BlendMode.BLEND_MASKED)
    mat.set_editor_property("two_sided", True)

    leaf_tex = mel.create_material_expression(mat, unreal.MaterialExpressionTextureSampleParameter2D, -520, -120)
    leaf_tex.set_editor_property("parameter_name", "FoliageAtlas")
    _assign_default_texture(leaf_tex, "/Engine/EngineResources/DefaultTexture.DefaultTexture")
    rough = mel.create_material_expression(mat, unreal.MaterialExpressionScalarParameter, -420, 120)
    rough.set_editor_property("parameter_name", "Roughness")
    rough.set_editor_property("default_value", 0.68)

    mel.connect_material_property(leaf_tex, "RGB", unreal.MaterialProperty.MP_BASE_COLOR)
    mel.connect_material_property(leaf_tex, "A", unreal.MaterialProperty.MP_OPACITY_MASK)
    mel.connect_material_property(rough, "", unreal.MaterialProperty.MP_ROUGHNESS)
    mel.recompile_material(mat)
    eal.save_loaded_asset(mat)
    report["created"].append("Material:M_Bharat_Foliage_Master")
    return mat


def create_material_instances(parent_mat, report):
    eal = unreal.EditorAssetLibrary
    mel = unreal.MaterialEditingLibrary
    asset_tools = unreal.AssetToolsHelpers.get_asset_tools()

    for name, params in DISTRICT_INSTANCES.items():
        path = f"{INSTANCE_DIR}/{name}"
        if eal.does_asset_exist(path):
            report["skipped"].append(f"MI:{name}")
            continue
        mi_factory = unreal.MaterialInstanceConstantFactoryNew()
        mi = asset_tools.create_asset(name, INSTANCE_DIR, unreal.MaterialInstanceConstant, mi_factory)
        if not mi:
            report["errors"].append(f"Failed creating MI: {path}")
            continue
        mel.set_material_instance_parent(mi, parent_mat)
        mel.set_material_instance_vector_parameter_value(mi, "BaseTint", unreal.LinearColor(*params["BaseTint"]))
        mel.set_material_instance_scalar_parameter_value(mi, "Roughness", params["Roughness"])
        mel.set_material_instance_scalar_parameter_value(mi, "Metallic", params["Metallic"])
        mel.set_material_instance_scalar_parameter_value(mi, "Weathering", params["Weathering"])
        mel.set_material_instance_scalar_parameter_value(mi, "Wetness", params["Wetness"])
        eal.save_loaded_asset(mi)
        report["created"].append(f"MI:{name}")


def run():
    report = {"step": "build_pbr_materials", "created": [], "skipped": [], "errors": []}
    master = create_architecture_master(report)
    create_river_water_master(report)
    create_terrain_master(report)
    create_foliage_master(report)
    if master:
        create_material_instances(master, report)
    unreal.log(
        f"[Bharat] Materials done: created={len(report['created'])}, "
        f"skipped={len(report['skipped'])}, errors={len(report['errors'])}"
    )
    return report


if __name__ == "__main__":
    result = run()
    if result["errors"]:
        raise RuntimeError(f"build_pbr_materials failed: {result['errors']}")
