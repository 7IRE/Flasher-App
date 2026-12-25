package com.its7ire.flasher.data.prefs

import android.content.Context
import androidx.core.content.edit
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
                    add(
                        SavedPreset(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            kind = kind,
                            strobeHz = obj.optDouble("strobeHz", 1.25).toFloat(),
                            strobeDuty = obj.optDouble("strobeDuty", 0.5).toFloat(),
                            morseMessage = obj.optString("morseMessage", "SOS"),
                            morseWpm = obj.optInt("morseWpm", 10),
                            rgbEffect = effect,
                            rgbColorArgb = obj.optInt("rgbColorArgb", 0xFF4DA3FF.toInt()),
                            rgbSecondaryColorArgb = obj.optInt("rgbSecondaryColorArgb", 0xFFFF6B6B.toInt()),
                            rgbKelvin = obj.optDouble("rgbKelvin", 4500.0).toFloat()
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
                    put("rgbEffect", p.rgbEffect.name)
                    put("rgbColorArgb", p.rgbColorArgb)
                    put("rgbSecondaryColorArgb", p.rgbSecondaryColorArgb)
                    put("rgbKelvin", p.rgbKelvin.toDouble())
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
            rgbKelvin = 3_200f
        )
    )

    companion object {
        private const val PREFS_NAME = "flasher_presets"
        private const val KEY_PRESETS = "saved_presets_json"
    }
}
