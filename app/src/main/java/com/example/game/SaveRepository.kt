package com.example.game

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Atomic local persistence manager backed by both SharedPreferences and a JSON backup snapshot
 * in app-private storage (`filesDir/bharat_save_v1.json`). Zero external dependencies required.
 */
class SaveRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val backupFile: File
        get() = File(context.filesDir, BACKUP_FILE_NAME)

    fun load(): SaveData {
        val raw = prefs.getString(KEY_SAVE_JSON, null)
            ?: runCatching { if (backupFile.exists()) backupFile.readText() else null }.getOrNull()
        if (raw.isNullOrBlank()) return SaveData()
        return runCatching { decodeJson(raw) }.getOrElse { SaveData() }
    }

    fun save(data: SaveData): SaveData {
        val stamped = data.copy(lastSavedTimestampMs = System.currentTimeMillis())
        val json = encodeJson(stamped)
        prefs.edit().putString(KEY_SAVE_JSON, json).commit()
        runCatching {
            val tmp = File(context.filesDir, "$BACKUP_FILE_NAME.tmp")
            tmp.writeText(json)
            if (backupFile.exists()) backupFile.delete()
            tmp.renameTo(backupFile)
        }
        return stamped
    }

    fun reset(): SaveData {
        prefs.edit().remove(KEY_SAVE_JSON).commit()
        runCatching { if (backupFile.exists()) backupFile.delete() }
        return SaveData()
    }

    fun encodeJson(data: SaveData): String {
        val root = JSONObject()
        root.put("version", SAVE_VERSION)
        root.put("lastSavedTimestampMs", data.lastSavedTimestampMs)

        root.put("graphics", JSONObject().apply {
            put("preset", data.graphics.preset.name)
            put("resolutionScale", data.graphics.resolutionScale.toDouble())
            put("fpsLimit", data.graphics.fpsLimit)
            put("shadowQuality", data.graphics.shadowQuality)
            put("textureQuality", data.graphics.textureQuality)
            put("effectsQuality", data.graphics.effectsQuality)
            put("viewDistance", data.graphics.viewDistance.toDouble())
            put("dynamicResolution", data.graphics.dynamicResolution)
        })

        root.put("audio", JSONObject().apply {
            put("masterVolume", data.audio.masterVolume.toDouble())
            put("sfxVolume", data.audio.sfxVolume.toDouble())
            put("ambientVolume", data.audio.ambientVolume.toDouble())
            put("muted", data.audio.muted)
        })

        root.put("controls", JSONObject().apply {
            put("layoutPreset", data.controls.layoutPreset.name)
            put("cameraSensitivity", data.controls.cameraSensitivity.toDouble())
            put("invertY", data.controls.invertY)
            put("joystickScale", data.controls.joystickScale.toDouble())
            val offsets = JSONObject()
            data.controls.buttonOffsets.forEach { (id, off) ->
                offsets.put(id.name, JSONObject().apply {
                    put("x", off.offsetXDp.toDouble())
                    put("y", off.offsetYDp.toDouble())
                    put("scale", off.scale.toDouble())
                })
            }
            put("buttonOffsets", offsets)
        })

        root.put("customization", JSONObject().apply {
            put("callsign", data.customization.callsign)
            put("outfit", data.customization.outfit.name)
            put("accentColor", data.customization.accentColor.name)
            put("headgear", data.customization.headgear.name)
            put("favoriteEmote", data.customization.favoriteEmote.name)
        })

        root.put("training", JSONObject().apply {
            if (data.training.personalBestSeconds != null) {
                put("personalBestSeconds", data.training.personalBestSeconds.toDouble())
            }
            put("totalRunsCompleted", data.training.totalRunsCompleted)
            put("totalCheckpointsCleared", data.training.totalCheckpointsCleared)
            put("bestSprintSpeed", data.training.bestSprintSpeed.toDouble())
            put("distanceExploredMeters", data.training.distanceExploredMeters.toDouble())
            val visited = JSONArray()
            data.training.visitedDistricts.forEach { visited.put(it.name) }
            put("visitedDistricts", visited)
        })

        root.put("world", JSONObject().apply {
            put("timeOfDayHours", data.world.timeOfDayHours.toDouble())
            put("weatherMode", data.world.weatherMode.name)
            put("showTutorialTips", data.world.showTutorialTips)
            put("showFpsCounter", data.world.showFpsCounter)
            put("crowdDensity", data.world.crowdDensity)
        })

        return root.toString()
    }

    fun decodeJson(raw: String): SaveData {
        val root = JSONObject(raw)

        val g = root.optJSONObject("graphics")
        val graphics = if (g != null) {
            val preset = safeEnum(g.optString("preset"), GraphicsPreset.MEDIUM)
            GraphicsSettings(
                preset = preset,
                resolutionScale = g.optDouble("resolutionScale", preset.resolutionScale.toDouble()).toFloat().coerceIn(0.5f, 1.0f),
                fpsLimit = g.optInt("fpsLimit", preset.fpsLimit).coerceIn(30, 120),
                shadowQuality = g.optInt("shadowQuality", preset.shadowQuality).coerceIn(0, 3),
                textureQuality = g.optInt("textureQuality", preset.textureQuality).coerceIn(0, 3),
                effectsQuality = g.optInt("effectsQuality", preset.effectsQuality).coerceIn(0, 3),
                viewDistance = g.optDouble("viewDistance", preset.viewDistance.toDouble()).toFloat().coerceIn(60f, 260f),
                dynamicResolution = g.optBoolean("dynamicResolution", preset.dynamicResolution),
            )
        } else GraphicsSettings()

        val a = root.optJSONObject("audio")
        val audio = if (a != null) {
            AudioSettings(
                masterVolume = a.optDouble("masterVolume", 0.8).toFloat().coerceIn(0f, 1f),
                sfxVolume = a.optDouble("sfxVolume", 0.85).toFloat().coerceIn(0f, 1f),
                ambientVolume = a.optDouble("ambientVolume", 0.55).toFloat().coerceIn(0f, 1f),
                muted = a.optBoolean("muted", false),
            )
        } else AudioSettings()

        val c = root.optJSONObject("controls")
        val controls = if (c != null) {
            val map = mutableMapOf<ControlButtonId, ControlOffset>()
            val offsets = c.optJSONObject("buttonOffsets")
            if (offsets != null) {
                ControlButtonId.entries.forEach { id ->
                    val o = offsets.optJSONObject(id.name)
                    if (o != null) {
                        map[id] = ControlOffset(
                            offsetXDp = o.optDouble("x", 0.0).toFloat().coerceIn(-120f, 120f),
                            offsetYDp = o.optDouble("y", 0.0).toFloat().coerceIn(-120f, 120f),
                            scale = o.optDouble("scale", 1.0).toFloat().coerceIn(0.75f, 1.45f),
                        )
                    }
                }
            }
            ControlSettings(
                layoutPreset = safeEnum(c.optString("layoutPreset"), LayoutPreset.PHONE),
                cameraSensitivity = c.optDouble("cameraSensitivity", 1.0).toFloat().coerceIn(0.3f, 2.5f),
                invertY = c.optBoolean("invertY", false),
                joystickScale = c.optDouble("joystickScale", 1.0).toFloat().coerceIn(0.8f, 1.35f),
                buttonOffsets = map,
            )
        } else ControlSettings()

        val cu = root.optJSONObject("customization")
        val customization = if (cu != null) {
            CustomizationData(
                callsign = cu.optString("callsign", "YATRI-01").take(16).ifBlank { "YATRI-01" },
                outfit = safeEnum(cu.optString("outfit"), OutfitId.BANARAS_STRIDER),
                accentColor = safeEnum(cu.optString("accentColor"), AccentColorId.SAFFRON),
                headgear = safeEnum(cu.optString("headgear"), HeadgearId.VISOR),
                favoriteEmote = safeEnum(cu.optString("favoriteEmote"), EmoteType.NAMASTE),
            )
        } else CustomizationData()

        val t = root.optJSONObject("training")
        val training = if (t != null) {
            val visitedSet = mutableSetOf<DistrictId>()
            val arr = t.optJSONArray("visitedDistricts")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    safeEnumOrNull<DistrictId>(arr.optString(i))?.let { visitedSet.add(it) }
                }
            }
            if (visitedSet.isEmpty()) visitedSet.add(DistrictId.TRAINING)
            val pb = if (t.has("personalBestSeconds") && !t.isNull("personalBestSeconds")) {
                t.optDouble("personalBestSeconds").toFloat().takeIf { it > 0f }
            } else null
            TrainingProgress(
                personalBestSeconds = pb,
                totalRunsCompleted = t.optInt("totalRunsCompleted", 0).coerceAtLeast(0),
                totalCheckpointsCleared = t.optInt("totalCheckpointsCleared", 0).coerceAtLeast(0),
                bestSprintSpeed = t.optDouble("bestSprintSpeed", 0.0).toFloat().coerceAtLeast(0f),
                distanceExploredMeters = t.optDouble("distanceExploredMeters", 0.0).toFloat().coerceAtLeast(0f),
                visitedDistricts = visitedSet,
            )
        } else TrainingProgress()

        val w = root.optJSONObject("world")
        val world = if (w != null) {
            WorldPreferences(
                timeOfDayHours = w.optDouble("timeOfDayHours", 16.8).toFloat().coerceIn(0f, 24f),
                weatherMode = safeEnum(w.optString("weatherMode"), WeatherMode.CLEAR),
                showTutorialTips = w.optBoolean("showTutorialTips", true),
                showFpsCounter = w.optBoolean("showFpsCounter", true),
                crowdDensity = w.optInt("crowdDensity", 2).coerceIn(0, 3),
            )
        } else WorldPreferences()

        return SaveData(
            graphics = graphics,
            audio = audio,
            controls = controls,
            customization = customization,
            training = training,
            world = world,
            lastSavedTimestampMs = root.optLong("lastSavedTimestampMs", 0L),
        )
    }

    private inline fun <reified T : Enum<T>> safeEnum(name: String, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback

    private inline fun <reified T : Enum<T>> safeEnumOrNull(name: String): T? =
        enumValues<T>().firstOrNull { it.name == name }

    companion object {
        private const val PREFS_NAME = "bharat_royale_save"
        private const val KEY_SAVE_JSON = "save_json_v1"
        private const val BACKUP_FILE_NAME = "bharat_save_v1.json"
        private const val SAVE_VERSION = 1
    }
}
