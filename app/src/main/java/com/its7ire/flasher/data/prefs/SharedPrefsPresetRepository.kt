package com.its7ire.flasher.data.prefs

import android.content.Context
import androidx.core.content.edit
import com.its7ire.flasher.domain.CustomPattern
import com.its7ire.flasher.domain.MicSyncPalette
import com.its7ire.flasher.domain.OutputTarget
import com.its7ire.flasher.domain.PresetKind
import com.its7ire.flasher.domain.PresetRepository
import com.its7ire.flasher.domain.SavedPreset
import com.its7ire.flasher.domain.ScreenRgbEffect
import org.json.JSONArray
import org.json.JSONObject

/**
 * Zero-dependency SharedPreferences + org.json persistence for user-saved lighting presets.
 */
class SharedPrefsPresetRepository(context: Context) : PresetRepository {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun loadAll(): List<SavedPreset> {
        val raw = prefs.getString(KEY_PRESETS, null) ?: return defaultPresets()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val kind = runCatching { PresetKind.valueOf(obj.getString("kind")) }
                        .getOrDefault(PresetKind.STROBE)
                    val effect = runCatching { ScreenRgbEffect.valueOf(obj.optString("rgbEffect", "SOLID")) }
                        .getOrDefault(ScreenRgbEffect.SOLID)
                    val morseTarget = runCatching {
                        OutputTarget.valueOf(obj.optString("morseTarget", OutputTarget.TORCH.name))
                    }.getOrDefault(OutputTarget.TORCH)
                    val micTarget = runCatching {
                        OutputTarget.valueOf(obj.optString("micTarget", OutputTarget.BOTH.name))
                    }.getOrDefault(OutputTarget.BOTH)
                    val micPalette = runCatching {
                        MicSyncPalette.valueOf(obj.optString("micPalette", MicSyncPalette.NEON.name))
                    }.getOrDefault(MicSyncPalette.NEON)

                    // Infer useKelvin=true for legacy saved "Warm 3200K" default preset if field absent.
                    val hasUseKelvin = obj.has("rgbUseKelvin")
                    val kelvin = obj.optDouble("rgbKelvin", 4500.0).toFloat()
                    val useKelvin = if (hasUseKelvin) {
                        obj.optBoolean("rgbUseKelvin", false)
                    } else {
                        obj.getString("id") == "preset_warm_fill"
                    }

                    add(
                        SavedPreset(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            kind = kind,
                            strobeHz = obj.optDouble("strobeHz", 1.25).toFloat(),
                            strobeDuty = obj.optDouble("strobeDuty", 0.5).toFloat(),
                            morseMessage = obj.optString("morseMessage", "SOS"),
                            morseWpm = obj.optInt("morseWpm", 10),
                            morseTarget = morseTarget,
                            rgbEffect = effect,
                            rgbUseKelvin = useKelvin,
                            rgbColorArgb = obj.optInt("rgbColorArgb", 0xFF4DA3FF.toInt()),
                            rgbSecondaryColorArgb = obj.optInt("rgbSecondaryColorArgb", 0xFFFF6B6B.toInt()),
                            rgbKelvin = kelvin,
                            rgbTint = obj.optDouble("rgbTint", 0.0).toFloat(),
                            rgbSplitPosition = obj.optDouble("rgbSplitPosition", 0.5).toFloat(),
                            rgbSplitVertical = obj.optBoolean("rgbSplitVertical", false),
                            rgbBrightness = obj.optDouble("rgbBrightness", 1.0).toFloat(),
                            micTarget = micTarget,
                            micSensitivity = obj.optDouble("micSensitivity", 0.6).toFloat(),
                            micThreshold = obj.optDouble("micThreshold", 0.25).toFloat(),
                            micSmoothing = obj.optDouble("micSmoothing", 0.35).toFloat(),
                            micPalette = micPalette,
                            customSteps = CustomPattern.decode(obj.optString("customSteps", "")),
                            customLoop = obj.optBoolean("customLoop", true)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            defaultPresets()
        }
    }

    override fun save(preset: SavedPreset): List<SavedPreset> {
        val updated = loadAll().filterNot { it.id == preset.id } + preset
        persist(updated)
        return updated
    }

    override fun rename(id: String, newName: String): List<SavedPreset> {
        val trimmed = newName.trim().take(32)
        if (trimmed.isEmpty()) return loadAll()
        val updated = loadAll().map { preset ->
            if (preset.id == id) preset.copy(name = trimmed) else preset
        }
        persist(updated)
        return updated
    }

    override fun delete(id: String): List<SavedPreset> {
        val updated = loadAll().filterNot { it.id == id }
        persist(updated)
        return updated
    }

    private fun persist(presets: List<SavedPreset>) {
        val array = JSONArray()
        for (p in presets) {
            array.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("kind", p.kind.name)
                    put("strobeHz", p.strobeHz.toDouble())
                    put("strobeDuty", p.strobeDuty.toDouble())
                    put("morseMessage", p.morseMessage)
                    put("morseWpm", p.morseWpm)
                    put("morseTarget", p.morseTarget.name)
                    put("rgbEffect", p.rgbEffect.name)
                    put("rgbUseKelvin", p.rgbUseKelvin)
                    put("rgbColorArgb", p.rgbColorArgb)
                    put("rgbSecondaryColorArgb", p.rgbSecondaryColorArgb)
                    put("rgbKelvin", p.rgbKelvin.toDouble())
                    put("rgbTint", p.rgbTint.toDouble())
                    put("rgbSplitPosition", p.rgbSplitPosition.toDouble())
                    put("rgbSplitVertical", p.rgbSplitVertical)
                    put("rgbBrightness", p.rgbBrightness.toDouble())
                    put("micTarget", p.micTarget.name)
                    put("micSensitivity", p.micSensitivity.toDouble())
                    put("micThreshold", p.micThreshold.toDouble())
                    put("micSmoothing", p.micSmoothing.toDouble())
                    put("micPalette", p.micPalette.name)
                    put("customSteps", CustomPattern.encode(p.customSteps))
                    put("customLoop", p.customLoop)
                }
            )
        }
        prefs.edit { putString(KEY_PRESETS, array.toString()) }
    }

    private fun defaultPresets(): List<SavedPreset> = listOf(
        SavedPreset(
            id = "preset_bike",
            name = "Bike 3Hz",
            kind = PresetKind.STROBE,
            strobeHz = 3.0f
        ),
        SavedPreset(
            id = "preset_sos",
            name = "SOS",
            kind = PresetKind.MORSE,
            morseMessage = "SOS",
            morseWpm = 10
        ),
        SavedPreset(
            id = "preset_warm_fill",
            name = "Warm 3200K",
            kind = PresetKind.SCREEN_RGB,
            rgbEffect = ScreenRgbEffect.SOLID,
            rgbUseKelvin = true,
            rgbKelvin = 3_200f
        )
    )

    companion object {
        private const val PREFS_NAME = "flasher_presets"
        private const val KEY_PRESETS = "saved_presets_json"
    }
}
