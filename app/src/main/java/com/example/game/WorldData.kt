package com.example.game

import kotlin.math.sqrt

enum class BlockShape {
    BOX,
    PYRAMID,   // Shikhara / pitched roof / spire
    CYLINDER,  // Pillars, water tanks, silos, tree trunks, banyan canopy
}

enum class ObstacleKind {
    SOLID,      // Normal building/wall/platform you can stand on top of
    VAULTABLE,  // Waist-high barrier or crate you can vault cleanly across
    CLIMBABLE,  // Wall/ladder/container edge you can climb upward onto
    LOW_SLIDE,  // Elevated bar/arch you must slide or crouch under
    DECOR,      // Non-colliding visual detail (canopy foliage, lanterns, signs, rails)
}

data class WorldBlock(
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val color: Int,
    val shape: BlockShape = BlockShape.BOX,
    val kind: ObstacleKind = ObstacleKind.SOLID,
    val emissive: Boolean = false,
    val district: DistrictId = DistrictId.TRAINING,
) {
    val minX: Float get() = cx - sx * 0.5f
    val maxX: Float get() = cx + sx * 0.5f
    val minY: Float get() = cy - sy * 0.5f
    val maxY: Float get() = cy + sy * 0.5f
    val minZ: Float get() = cz - sz * 0.5f
    val maxZ: Float get() = cz + sz * 0.5f
}

data class WaterVolume(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float,
    val surfaceY: Float,
    val floorY: Float,
)

data class ParkourCheckpoint(
    val index: Int,
    val x: Float,
    val y: Float,
    val z: Float,
    val radius: Float,
    val title: String,
    val tip: String,
)

data class RoadStrip(
    val cx: Float,
    val cz: Float,
    val sx: Float,
    val sz: Float,
    val color: Int,
)

/**
 * Single source of truth for the entire Bharat Battle Royale 3D world:
 * - Dedicated Training Facility (Parkour Arena)
 * - 7 distinct Indian-inspired districts (Banaras, Metro, Village, Railway, Industrial, Forest, Bazaar)
 * Both OpenGL ES renderer and CharacterController collision physics read directly from this data.
 */
object BharatWorldData {
    const val WORLD_HALF_EXTENT = 108f

    val waterVolumes = listOf(
        // Flowing Banaras river along the western ghats
        WaterVolume(minX = -108f, maxX = -76f, minZ = -26f, maxZ = 76f, surfaceY = -0.35f, floorY = -2.2f),
    )

    val checkpoints = listOf(
        ParkourCheckpoint(0, 0f, 1.0f, 10f, 2.8f, "Sprint Gate", "Toggle SPRINT and charge straight through"),
        ParkourCheckpoint(1, 0f, 1.2f, 0f, 2.8f, "Vault Hurdle", "Tap VAULT near the saffron barrier"),
        ParkourCheckpoint(2, 0f, 1.0f, -10f, 2.8f, "Slide Gate", "Sprint then tap SLIDE to slip under the beam"),
        ParkourCheckpoint(3, 12f, 2.2f, -12f, 3.0f, "Jump Platforms", "Time your JUMPs across the sandstone pads"),
        ParkourCheckpoint(4, 18f, 4.4f, 0f, 3.0f, "Climb Tower", "Approach the blue wall and hold/tap CLIMB"),
        ParkourCheckpoint(5, 10f, 1.4f, 12f, 3.2f, "Finish Arch", "Sprint down the deck to seal your record!"),
    )

    val roads: List<RoadStrip> by lazy { buildRoads() }
    val blocks: List<WorldBlock> by lazy { buildAllBlocks() }
    val solidBlocks: List<WorldBlock> by lazy { blocks.filter { it.kind != ObstacleKind.DECOR } }

    fun detectDistrict(x: Float, z: Float): DistrictId {
        // Check closest district center within influence radius
        var best = DistrictId.TRAINING
        var bestDist = Float.MAX_VALUE
        for (d in DistrictId.entries) {
            val dx = x - d.centerX
            val dz = z - d.centerZ
            val dist = sqrt(dx * dx + dz * dz)
            if (dist <= d.radius && dist < bestDist) {
                bestDist = dist
                best = d
            }
        }
        return best
    }

    fun isPointInWater(x: Float, z: Float): WaterVolume? =
        waterVolumes.firstOrNull { x in it.minX..it.maxX && z in it.minZ..it.maxZ }

    private fun buildRoads(): List<RoadStrip> = listOf(
        // Central East-West Grand Avenue connecting Banaras -> Training -> Metro
        RoadStrip(0f, 20f, 150f, 8f, 0xFF3A3F4A.toInt()),
        // Central North-South spine connecting Forest -> Training -> Industrial
        RoadStrip(0f, -6f, 8f, 152f, 0xFF3A3F4A.toInt()),
        // Northern Village-Industrial-Railway beltway
        RoadStrip(0f, -46f, 146f, 7f, 0xFF474642.toInt()),
        // Market promenade
        RoadStrip(34f, 46f, 44f, 6.5f, 0xFF5D4D42.toInt()),
        // Training courtyard apron
        RoadStrip(4f, 0f, 46f, 40f, 0xFF4A4E59.toInt()),
        // Banaras ghat stone walkway
        RoadStrip(-66f, 20f, 20f, 92f, 0xFFCBA678.toInt()),
        // Metro boulevard
        RoadStrip(64f, 8f, 46f, 44f, 0xFF323946.toInt()),
        // Forest dirt trail
        RoadStrip(0f, 68f, 7f, 40f, 0xFF7B6143.toInt()),
    )

    private fun buildAllBlocks(): List<WorldBlock> {
        val list = mutableListOf<WorldBlock>()
        buildTrainingArena(list)
        buildBanarasGhats(list)
        buildModernMetroCity(list)
        buildTraditionalVillage(list)
        buildRailwayDistrict(list)
        buildIndustrialDistrict(list)
        buildForestAndHills(list)
        buildMarketBazaar(list)
        buildPerimeterLandmarks(list)
        return list
    }

    // ------------------------------------------------------------------
    // 0. DEDICATED TRAINING FACILITY (Parkour Arena)
    // ------------------------------------------------------------------
    private fun buildTrainingArena(out: MutableList<WorldBlock>) {
        val sandstone = 0xFFD9B07E.toInt()
        val concrete = 0xFF6B7482.toInt()
        val darkSteel = 0xFF2B3442.toInt()
        val saffron = 0xFFFF7A18.toInt()
        val teal = 0xFF00D1B2.toInt()
        val cream = 0xFFEDE2CC.toInt()

        // Gate pillars at spawn & finish
        out += WorldBlock(-4.5f, 2.5f, 15f, 1.2f, 5f, 1.2f, sandstone, district = DistrictId.TRAINING)
        out += WorldBlock(4.5f, 2.5f, 15f, 1.2f, 5f, 1.2f, sandstone, district = DistrictId.TRAINING)
        out += WorldBlock(0f, 5.1f, 15f, 10.6f, 0.9f, 1.5f, saffron, district = DistrictId.TRAINING)

        // Sprint track side curbs
        out += WorldBlock(-5f, 0.25f, 6f, 0.5f, 0.5f, 16f, cream, kind = ObstacleKind.DECOR)
        out += WorldBlock(5f, 0.25f, 6f, 0.5f, 0.5f, 16f, cream, kind = ObstacleKind.DECOR)

        // Vault hurdle 1 & 2 (waist-high, saffron striped look)
        out += WorldBlock(0f, 0.65f, 3.2f, 5.2f, 1.3f, 0.9f, saffron, kind = ObstacleKind.VAULTABLE)
        out += WorldBlock(-3.2f, 0.65f, -3.5f, 2.8f, 1.3f, 1.4f, teal, kind = ObstacleKind.VAULTABLE)
        out += WorldBlock(3.2f, 0.65f, -3.5f, 2.8f, 1.3f, 1.4f, teal, kind = ObstacleKind.VAULTABLE)

        // Low Slide Barrier (clearance under beam = 1.45m; standing=1.8m, crouch/slide=0.95m!)
        out += WorldBlock(-3.2f, 1.75f, -8.5f, 0.7f, 3.5f, 0.7f, darkSteel)
        out += WorldBlock(3.2f, 1.75f, -8.5f, 0.7f, 3.5f, 0.7f, darkSteel)
        out += WorldBlock(0f, 2.4f, -8.5f, 6.2f, 1.85f, 0.8f, saffron, kind = ObstacleKind.LOW_SLIDE)

        // Jump gap platforms heading east toward Checkpoint 3
        out += WorldBlock(6.5f, 0.55f, -12f, 3.8f, 1.1f, 4.2f, concrete)
        out += WorldBlock(12f, 1.0f, -12f, 4.4f, 2.0f, 4.4f, sandstone)
        out += WorldBlock(18f, 1.35f, -9f, 4.4f, 2.7f, 4.4f, concrete)

        // Climbable Training Tower (teal climbing grip side!)
        out += WorldBlock(18f, 2.0f, 0f, 5.2f, 4.0f, 5.6f, darkSteel, kind = ObstacleKind.CLIMBABLE)
        // Visual climbing rungs/grip panels on south face
        for (i in 0..4) {
            out += WorldBlock(18f, 0.7f + i * 0.72f, -2.9f, 2.6f, 0.22f, 0.22f, teal, kind = ObstacleKind.DECOR, emissive = true)
        }
        // Rooftop deck parapet + finish bridge steps
        out += WorldBlock(18f, 4.45f, 2.5f, 5.2f, 0.9f, 0.45f, saffron, kind = ObstacleKind.DECOR)
        out += WorldBlock(14.5f, 1.55f, 6.2f, 4.2f, 3.1f, 4.0f, sandstone)
        out += WorldBlock(10.5f, 0.7f, 10.5f, 5.0f, 1.4f, 4.6f, concrete)

        // Finish arch
        out += WorldBlock(7.5f, 2.6f, 12f, 0.9f, 5.2f, 0.9f, teal)
        out += WorldBlock(12.5f, 2.6f, 12f, 0.9f, 5.2f, 0.9f, teal)
        out += WorldBlock(10f, 5.1f, 12f, 6.2f, 0.9f, 1.1f, teal, emissive = true)

        // Flanking courtyard pavilion / training office interior (accessible doorway!)
        addAccessiblePavilion(out, -15f, -2f, 12f, 10f, 4.6f, sandstone, saffron, DistrictId.TRAINING)

        // Street lamps & banners
        listOf(-7f to 10f, 7f to 10f, -7f to -14f, 16f to 14f).forEach { (lx, lz) ->
            addStreetLamp(out, lx, lz, DistrictId.TRAINING)
        }
    }

    // ------------------------------------------------------------------
    // 1. BANARAS-INSPIRED OLD CITY & RIVERFRONT GHATS
    // ------------------------------------------------------------------
    private fun buildBanarasGhats(out: MutableList<WorldBlock>) {
        val warmStone = 0xFFD99F5F.toInt()
        val deepOchre = 0xFFBC7B3E.toInt()
        val creamStone = 0xFFEDE0C8.toInt()
        val vermilion = 0xFFD6452E.toInt()
        val diyaGold = 0xFFFFCA42.toInt()
        val boatWood = 0xFF6B4423.toInt()

        // Stepped ghats descending into the swimmable river (x = -72 down to -78)
        for (step in 0..3) {
            out += WorldBlock(
                cx = -69f - step * 2.2f,
                cy = 0.6f - step * 0.38f,
                cz = 20f,
                sx = 2.4f,
                sy = 1.2f,
                sz = 84f,
                color = if (step % 2 == 0) warmStone else deepOchre,
                district = DistrictId.BANARAS,
            )
        }

        // Three iconic Shikhara temples overlooking the ghats
        addTemple(out, -54f, 6f, 11f, 11f, 7.5f, warmStone, vermilion, DistrictId.BANARAS)
        addTemple(out, -56f, 32f, 9f, 9f, 6.2f, creamStone, 0xFFFF7A18.toInt(), DistrictId.BANARAS)
        addTemple(out, -54f, -18f, 8.5f, 8.5f, 6.0f, deepOchre, vermilion, DistrictId.BANARAS)

        // Ghat archway corridors & stepped old-city havelis with balconies & rooftops
        addHaveliBuilding(out, -44f, 20f, 10f, 8f, 9.5f, deepOchre, creamStone, DistrictId.BANARAS)
        addHaveliBuilding(out, -44f, 42f, 11f, 10f, 7.8f, warmStone, vermilion, DistrictId.BANARAS)
        addHaveliBuilding(out, -44f, -4f, 10f, 9f, 8.2f, 0xFFE3B778.toInt(), deepOchre, DistrictId.BANARAS)

        // Wooden boats resting on the river surface
        listOf(-82f to 10f, -86f to 28f, -83f to 46f).forEach { (bx, bz) ->
            out += WorldBlock(bx, -0.15f, bz, 2.2f, 0.5f, 6.2f, boatWood, kind = ObstacleKind.VAULTABLE, district = DistrictId.BANARAS)
            out += WorldBlock(bx, 0.5f, bz, 1.4f, 0.8f, 2.2f, vermilion, kind = ObstacleKind.DECOR, district = DistrictId.BANARAS)
        }

        // Glowing riverfront diya lamps along the ghats
        for (z in -16..56 step 8) {
            out += WorldBlock(-73.5f, 0.65f, z.toFloat(), 0.45f, 0.9f, 0.45f, deepOchre, kind = ObstacleKind.DECOR, district = DistrictId.BANARAS)
            out += WorldBlock(-73.5f, 1.2f, z.toFloat(), 0.35f, 0.35f, 0.35f, diyaGold, kind = ObstacleKind.DECOR, emissive = true, district = DistrictId.BANARAS)
        }
    }

    // ------------------------------------------------------------------
    // 2. MODERN INDIAN CITY (TECH QUARTER)
    // ------------------------------------------------------------------
    private fun buildModernMetroCity(out: MutableList<WorldBlock>) {
        val glassBlue = 0xFF3E7CA6.toInt()
        val glassTeal = 0xFF286F7A.toInt()
        val sleekConcrete = 0xFFCAD4E0.toInt()
        val darkFrame = 0xFF223044.toInt()
        val neonTeal = 0xFF00D1B2.toInt()
        val saffronSign = 0xFFFF7A18.toInt()

        // High-rise glass & concrete towers with glowing bands
        val towers = listOf(
            Triple(62f, -6f, 28f) to (13f to 11f),
            Triple(82f, 12f, 34f) to (14f to 14f),
            Triple(66f, 28f, 22f) to (12f to 10f),
            Triple(84f, -14f, 24f) to (12f to 12f),
        )
        towers.forEachIndexed { idx, (pos, size) ->
            val (tx, tz, h) = pos
            val (sx, sz) = size
            val wall = if (idx % 2 == 0) glassBlue else glassTeal
            out += WorldBlock(tx, h * 0.5f, tz, sx, h, sz, wall, district = DistrictId.METRO)
            // Base lobby podium with bright fascia
            out += WorldBlock(tx, 2.2f, tz, sx + 1.8f, 4.4f, sz + 1.8f, sleekConcrete, district = DistrictId.METRO)
            // Rooftop crown & neon band
            out += WorldBlock(tx, h + 0.5f, tz, sx + 0.6f, 1.0f, sz + 0.6f, darkFrame, district = DistrictId.METRO)
            out += WorldBlock(tx, h - 1.5f, tz, sx + 0.35f, 0.45f, sz + 0.35f, if (idx % 2 == 0) neonTeal else saffronSign, kind = ObstacleKind.DECOR, emissive = true, district = DistrictId.METRO)
            // Rooftop water tank / AC unit
            out += WorldBlock(tx + 2f, h + 2.0f, tz - 1.5f, 2.2f, 2.0f, 2.2f, sleekConcrete, BlockShape.CYLINDER, district = DistrictId.METRO)
        }

        // Elevated Skybridge connecting twin towers!
        out += WorldBlock(72f, 11.5f, 4f, 18f, 3.0f, 4.2f, glassTeal, district = DistrictId.METRO)
        out += WorldBlock(72f, 13.1f, 4f, 18.2f, 0.35f, 4.4f, neonTeal, kind = ObstacleKind.DECOR, emissive = true, district = DistrictId.METRO)

        // Metro viaduct pillars along eastern boulevard
        for (z in -22..38 step 12) {
            out += WorldBlock(48f, 3.2f, z.toFloat(), 1.8f, 6.4f, 1.8f, sleekConcrete, BlockShape.CYLINDER, district = DistrictId.METRO)
        }
        out += WorldBlock(48f, 6.8f, 8f, 4.5f, 1.2f, 68f, darkFrame, district = DistrictId.METRO)

        // Palm/boulevard trees & street lights
        listOf(56f to 16f, 56f to 3f, 70f to 16f).forEach { (px, pz) ->
            addTree(out, px, pz, 0xFF28B463.toInt(), 0xFF6E4E34.toInt(), 1.15f, DistrictId.METRO)
            addStreetLamp(out, px + 3.5f, pz + 2.5f, DistrictId.METRO)
        }
    }

    // ------------------------------------------------------------------
    // 3. TRADITIONAL VILLAGE (GAON)
    // ------------------------------------------------------------------
    private fun buildTraditionalVillage(out: MutableList<WorldBlock>) {
        val mudWall = 0xFFD9A66C.toInt()
        val limeWhite = 0xFFECE2CE.toInt()
        val tileRoof = 0xFFB85432.toInt()
        val leafGreen = 0xFF3E8E41.toInt()
        val woodTrunk = 0xFF5D4037.toInt()

        // Cluster of sloped-roof village cottages with courtyard walls
        val homes = listOf(
            Triple(-52f, -58f, 9f) to mudWall,
            Triple(-68f, -52f, 8f) to limeWhite,
            Triple(-64f, -72f, 10f) to mudWall,
            Triple(-44f, -70f, 8.5f) to 0xFFE6C596.toInt(),
        )
        homes.forEach { (pos, wallColor) ->
            val (hx, hz, s) = pos
            out += WorldBlock(hx, 2.1f, hz, s, 4.2f, s * 0.8f, wallColor, district = DistrictId.VILLAGE)
            // Sloped terracotta tile roof
            out += WorldBlock(hx, 5.4f, hz, s + 1.4f, 2.6f, s * 0.8f + 1.4f, tileRoof, BlockShape.PYRAMID, district = DistrictId.VILLAGE)
            // Door & awning
            out += WorldBlock(hx, 1.1f, hz + s * 0.41f, 1.6f, 2.2f, 0.25f, woodTrunk, kind = ObstacleKind.DECOR, district = DistrictId.VILLAGE)
        }

        // Village stone well in central courtyard
        out += WorldBlock(-56f, 0.7f, -60f, 3.2f, 1.4f, 3.2f, 0xFF8C7B6B.toInt(), BlockShape.CYLINDER, kind = ObstacleKind.VAULTABLE, district = DistrictId.VILLAGE)
        out += WorldBlock(-56f, 0.9f, -60f, 2.2f, 1.1f, 2.2f, 0xFF2B6B7A.toInt(), BlockShape.CYLINDER, kind = ObstacleKind.DECOR, district = DistrictId.VILLAGE)

        // Grand Banyan shade tree & village haystacks
        addTree(out, -58f, -50f, leafGreen, woodTrunk, 1.8f, DistrictId.VILLAGE)
        addTree(out, -74f, -64f, 0xFF2E7D32.toInt(), woodTrunk, 1.4f, DistrictId.VILLAGE)
        out += WorldBlock(-46f, 1.1f, -56f, 2.8f, 2.2f, 2.8f, 0xFFD4AC3E.toInt(), BlockShape.CYLINDER, kind = ObstacleKind.VAULTABLE, district = DistrictId.VILLAGE)
    }

    // ------------------------------------------------------------------
    // 4. RAILWAY DISTRICT (JUNCTION)
    // ------------------------------------------------------------------
    private fun buildRailwayDistrict(out: MutableList<WorldBlock>) {
        val brickRed = 0xFFB04335.toInt()
        val creamTrim = 0xFFF0DFC2.toInt()
        val steelTrack = 0xFF6B7785.toInt()
        val coachBlue = 0xFF2563A8.toInt()
        val coachCream = 0xFFEFDFBE.toInt()
        val roofGrey = 0xFF4A5563.toInt()

        // Red-brick railway station building with canopy
        out += WorldBlock(62f, 3.4f, -72f, 28f, 6.8f, 10f, brickRed, district = DistrictId.RAILWAY)
        out += WorldBlock(62f, 7.2f, -72f, 29.2f, 1.0f, 11.2f, creamTrim, district = DistrictId.RAILWAY)
        out += WorldBlock(62f, 9.2f, -72f, 8f, 3.2f, 8f, brickRed, BlockShape.PYRAMID, district = DistrictId.RAILWAY)
        // Platform slab + canopy overhang
        out += WorldBlock(62f, 0.5f, -61f, 34f, 1.0f, 8f, 0xFF8C8C8C.toInt(), district = DistrictId.RAILWAY)
        out += WorldBlock(62f, 4.4f, -61f, 32f, 0.45f, 6.8f, creamTrim, district = DistrictId.RAILWAY)

        // Parallel steel railway tracks running east-west
        out += WorldBlock(62f, 0.1f, -54f, 64f, 0.2f, 0.4f, steelTrack, kind = ObstacleKind.DECOR, district = DistrictId.RAILWAY)
        out += WorldBlock(62f, 0.1f, -51.5f, 64f, 0.2f, 0.4f, steelTrack, kind = ObstacleKind.DECOR, district = DistrictId.RAILWAY)

        // Iconic Indian passenger train coaches (vault/climb onto roof!)
        listOf(42f, 56f, 70f).forEachIndexed { idx, tx ->
            val bodyColor = if (idx == 0) 0xFFD9641C.toInt() else coachBlue
            out += WorldBlock(tx, 1.65f, -52.8f, 11.8f, 3.3f, 3.2f, bodyColor, kind = ObstacleKind.CLIMBABLE, district = DistrictId.RAILWAY)
            out += WorldBlock(tx, 2.2f, -52.8f, 11.9f, 0.65f, 3.3f, coachCream, kind = ObstacleKind.DECOR, district = DistrictId.RAILWAY)
            out += WorldBlock(tx, 3.45f, -52.8f, 12.0f, 0.35f, 3.35f, roofGrey, kind = ObstacleKind.DECOR, district = DistrictId.RAILWAY)
        }

        // Pedestrian footbridge spanning tracks
        out += WorldBlock(78f, 3.2f, -62f, 2.2f, 6.4f, 2.2f, steelTrack, district = DistrictId.RAILWAY)
        out += WorldBlock(78f, 3.2f, -44f, 2.2f, 6.4f, 2.2f, steelTrack, district = DistrictId.RAILWAY)
        out += WorldBlock(78f, 6.4f, -53f, 3.0f, 0.8f, 20f, 0xFF3E4C5E.toInt(), district = DistrictId.RAILWAY)
    }

    // ------------------------------------------------------------------
    // 5. INDUSTRIAL DISTRICT (DEPOT)
    // ------------------------------------------------------------------
    private fun buildIndustrialDistrict(out: MutableList<WorldBlock>) {
        val metalGrey = 0xFF5A6577.toInt()
        val rustOrange = 0xFFC25828.toInt()
        val containerBlue = 0xFF2E6DA4.toInt()
        val containerTeal = 0xFF1F8A7B.toInt()
        val tankWhite = 0xFFD7DEE8.toInt()
        val hazardYellow = 0xFFFFC247.toInt()

        // Accessible open warehouse shell
        addAccessiblePavilion(out, -8f, -78f, 18f, 14f, 7.6f, metalGrey, rustOrange, DistrictId.INDUSTRIAL)

        // Towering cylindrical storage silos & smokestack
        out += WorldBlock(12f, 6.0f, -84f, 7.5f, 12f, 7.5f, tankWhite, BlockShape.CYLINDER, district = DistrictId.INDUSTRIAL)
        out += WorldBlock(21f, 5.0f, -84f, 6.5f, 10f, 6.5f, metalGrey, BlockShape.CYLINDER, district = DistrictId.INDUSTRIAL)
        out += WorldBlock(16f, 10.5f, -74f, 2.4f, 21f, 2.4f, rustOrange, BlockShape.CYLINDER, district = DistrictId.INDUSTRIAL)

        // Vaultable & climbable shipping container yard
        out += WorldBlock(8f, 1.35f, -64f, 7.2f, 2.7f, 2.8f, containerBlue, kind = ObstacleKind.CLIMBABLE, district = DistrictId.INDUSTRIAL)
        out += WorldBlock(-14f, 1.35f, -62f, 7.2f, 2.7f, 2.8f, rustOrange, kind = ObstacleKind.CLIMBABLE, district = DistrictId.INDUSTRIAL)
        out += WorldBlock(-4f, 1.35f, -60f, 6.4f, 2.7f, 2.8f, containerTeal, kind = ObstacleKind.VAULTABLE, district = DistrictId.INDUSTRIAL)
        // Crane tower silhouette
        out += WorldBlock(16f, 8f, -62f, 1.4f, 16f, 1.4f, hazardYellow, district = DistrictId.INDUSTRIAL)
        out += WorldBlock(8f, 15.8f, -62f, 18f, 1.2f, 1.6f, hazardYellow, district = DistrictId.INDUSTRIAL)
    }

    // ------------------------------------------------------------------
    // 6. FOREST & HILLS (ARAVALLI RIDGE)
    // ------------------------------------------------------------------
    private fun buildForestAndHills(out: MutableList<WorldBlock>) {
        val hillGrass = 0xFF3E7C41.toInt()
        val deepMoss = 0xFF2E5E36.toInt()
        val pine = 0xFF276E3A.toInt()
        val canopy = 0xFF47A149.toInt()
        val wood = 0xFF6B4C35.toInt()

        // Terraced green hillside mounds
        out += WorldBlock(0f, 1.6f, 82f, 44f, 3.2f, 28f, hillGrass, district = DistrictId.FOREST)
        out += WorldBlock(-8f, 3.8f, 86f, 26f, 2.8f, 18f, deepMoss, district = DistrictId.FOREST)
        out += WorldBlock(10f, 3.2f, 84f, 22f, 2.2f, 16f, hillGrass, district = DistrictId.FOREST)

        // Elevated wooden lookout watchtower atop ridge
        out += WorldBlock(-8f, 9.2f, 86f, 5.2f, 8.2f, 5.2f, wood, district = DistrictId.FOREST)
        out += WorldBlock(-8f, 14.5f, 86f, 7.2f, 2.8f, 7.2f, 0xFFB85432.toInt(), BlockShape.PYRAMID, district = DistrictId.FOREST)

        // Forest grove trees around the ridge
        val treeCoords = listOf(
            -20f to 62f, -14f to 70f, -24f to 76f, -16f to 84f,
            10f to 60f, 16f to 70f, 22f to 76f, 4f to 72f,
            -4f to 64f, 18f to 88f, -2f to 92f,
        )
        treeCoords.forEachIndexed { idx, (tx, tz) ->
            val yBoost = if (tz > 72f) 1.5f else 0f
            addTree(out, tx, tz, if (idx % 2 == 0) pine else canopy, wood, 1.0f + (idx % 3) * 0.22f, DistrictId.FOREST, yBase = yBoost)
        }
    }

    // ------------------------------------------------------------------
    // 7. MARKET & RESIDENTIAL (BAZAAR)
    // ------------------------------------------------------------------
    private fun buildMarketBazaar(out: MutableList<WorldBlock>) {
        val pinkCity = 0xFFE58C7E.toInt()
        val yellowOchre = 0xFFEAC15A.toInt()
        val cobaltBlue = 0xFF3E78C9.toInt()
        val canopyRed = 0xFFD93F4A.toInt()
        val canopyTeal = 0xFF00B89E.toInt()
        val canopySaffron = 0xFFFF7A18.toInt()

        // Multi-story colorful residential shops with rooftop tanks
        addHaveliBuilding(out, 46f, 64f, 10f, 9f, 9.2f, pinkCity, yellowOchre, DistrictId.MARKET)
        addHaveliBuilding(out, 32f, 66f, 9f, 8.5f, 7.6f, cobaltBlue, 0xFFF2E6D0.toInt(), DistrictId.MARKET)
        addHaveliBuilding(out, 52f, 48f, 9.5f, 9f, 8.0f, yellowOchre, pinkCity, DistrictId.MARKET)

        // Striped bazaar canopy stalls lining the promenade
        val stalls = listOf(
            Triple(28f, 42f, canopyRed),
            Triple(36f, 42f, canopyTeal),
            Triple(44f, 42f, canopySaffron),
            Triple(28f, 54f, canopySaffron),
            Triple(38f, 54f, canopyRed),
        )
        stalls.forEach { (sx, sz, col) ->
            // Counter (vaultable!)
            out += WorldBlock(sx, 0.55f, sz, 4.2f, 1.1f, 2.0f, 0xFF7D5A3B.toInt(), kind = ObstacleKind.VAULTABLE, district = DistrictId.MARKET)
            // Awning canopy
            out += WorldBlock(sx, 2.85f, sz, 4.6f, 0.35f, 2.8f, col, kind = ObstacleKind.DECOR, district = DistrictId.MARKET)
            // Corner poles
            out += WorldBlock(sx - 2.0f, 1.4f, sz - 1.0f, 0.22f, 2.8f, 0.22f, 0xFF3E352B.toInt(), kind = ObstacleKind.DECOR, district = DistrictId.MARKET)
            out += WorldBlock(sx + 2.0f, 1.4f, sz - 1.0f, 0.22f, 2.8f, 0.22f, 0xFF3E352B.toInt(), kind = ObstacleKind.DECOR, district = DistrictId.MARKET)
        }
    }

    // ------------------------------------------------------------------
    // Distant Scenic Mountain Silhouette framing the open world
    // ------------------------------------------------------------------
    private fun buildPerimeterLandmarks(out: MutableList<WorldBlock>) {
        val ridgeColor = 0xFF3A5268.toInt()
        val warmRidge = 0xFF4F5D6B.toInt()
        val peaks = listOf(
            Triple(-92f, -92f, 26f),
            Triple(-32f, -102f, 18f),
            Triple(36f, -102f, 22f),
            Triple(96f, -90f, 28f),
            Triple(102f, 54f, 24f),
            Triple(-98f, 92f, 30f),
            Triple(56f, 98f, 26f),
        )
        peaks.forEachIndexed { idx, (px, pz, h) ->
            out += WorldBlock(
                cx = px,
                cy = h * 0.5f,
                cz = pz,
                sx = 34f,
                sy = h,
                sz = 34f,
                color = if (idx % 2 == 0) ridgeColor else warmRidge,
                shape = BlockShape.PYRAMID,
                kind = ObstacleKind.DECOR,
                district = DistrictId.FOREST,
            )
        }
    }

    // --- Architectural Helpers ---

    private fun addTemple(
        out: MutableList<WorldBlock>,
        x: Float,
        z: Float,
        w: Float,
        d: Float,
        baseH: Float,
        stoneColor: Int,
        flagColor: Int,
        district: DistrictId,
    ) {
        out += WorldBlock(x, 0.7f, z, w + 2.4f, 1.4f, d + 2.4f, stoneColor, district = district)
        out += WorldBlock(x, 1.4f + baseH * 0.5f, z, w, baseH, d, stoneColor, district = district)
        // Stepped Shikhara spire
        out += WorldBlock(x, 1.4f + baseH + 3.6f, z, w * 0.85f, 7.2f, d * 0.85f, stoneColor, BlockShape.PYRAMID, district = district)
        out += WorldBlock(x, 1.4f + baseH + 7.5f, z, 1.2f, 1.6f, 1.2f, flagColor, BlockShape.PYRAMID, emissive = true, district = district)
    }

    private fun addHaveliBuilding(
        out: MutableList<WorldBlock>,
        x: Float,
        z: Float,
        w: Float,
        d: Float,
        h: Float,
        wallColor: Int,
        trimColor: Int,
        district: DistrictId,
    ) {
        out += WorldBlock(x, h * 0.5f, z, w, h, d, wallColor, district = district)
        // Balcony overhang mid-level
        out += WorldBlock(x, h * 0.55f, z + d * 0.5f + 0.6f, w * 0.82f, 0.45f, 1.4f, trimColor, district = district)
        out += WorldBlock(x, h * 0.55f + 0.7f, z + d * 0.5f + 1.2f, w * 0.82f, 0.9f, 0.25f, trimColor, kind = ObstacleKind.DECOR, district = district)
        // Rooftop parapet + water tank
        out += WorldBlock(x, h + 0.45f, z, w + 0.5f, 0.9f, d + 0.5f, trimColor, district = district)
        out += WorldBlock(x - w * 0.22f, h + 1.65f, z - d * 0.2f, 1.8f, 1.7f, 1.8f, 0xFF223044.toInt(), BlockShape.CYLINDER, district = district)
    }

    private fun addAccessiblePavilion(
        out: MutableList<WorldBlock>,
        x: Float,
        z: Float,
        w: Float,
        d: Float,
        h: Float,
        wallColor: Int,
        roofColor: Int,
        district: DistrictId,
    ) {
        val t = 0.7f
        // Back wall, left wall, right wall — front open so players can walk right inside!
        out += WorldBlock(x, h * 0.5f, z - d * 0.5f, w, h, t, wallColor, district = district)
        out += WorldBlock(x - w * 0.5f, h * 0.5f, z, t, h, d, wallColor, district = district)
        out += WorldBlock(x + w * 0.5f, h * 0.5f, z, t, h, d, wallColor, district = district)
        // Roof slab
        out += WorldBlock(x, h + 0.35f, z, w + 1.2f, 0.7f, d + 1.2f, roofColor, district = district)
        // Interior table / crate prop
        out += WorldBlock(x, 0.55f, z - 1.5f, 3.2f, 1.1f, 1.8f, 0xFF7D5A3B.toInt(), kind = ObstacleKind.VAULTABLE, district = district)
    }

    private fun addTree(
        out: MutableList<WorldBlock>,
        x: Float,
        z: Float,
        leafColor: Int,
        trunkColor: Int,
        scale: Float,
        district: DistrictId,
        yBase: Float = 0f,
    ) {
        out += WorldBlock(x, yBase + 1.9f * scale, z, 0.75f * scale, 3.8f * scale, 0.75f * scale, trunkColor, BlockShape.CYLINDER, district = district)
        out += WorldBlock(x, yBase + 4.3f * scale, z, 3.8f * scale, 2.6f * scale, 3.8f * scale, leafColor, BlockShape.CYLINDER, kind = ObstacleKind.DECOR, district = district)
        out += WorldBlock(x, yBase + 6.4f * scale, z, 2.6f * scale, 2.2f * scale, 2.6f * scale, leafColor, BlockShape.PYRAMID, kind = ObstacleKind.DECOR, district = district)
    }

    private fun addStreetLamp(out: MutableList<WorldBlock>, x: Float, z: Float, district: DistrictId) {
        out += WorldBlock(x, 2.6f, z, 0.3f, 5.2f, 0.3f, 0xFF283244.toInt(), BlockShape.CYLINDER, kind = ObstacleKind.DECOR, district = district)
        out += WorldBlock(x, 5.3f, z, 0.75f, 0.45f, 0.75f, 0xFFFFD066.toInt(), kind = ObstacleKind.DECOR, emissive = true, district = district)
    }
}
