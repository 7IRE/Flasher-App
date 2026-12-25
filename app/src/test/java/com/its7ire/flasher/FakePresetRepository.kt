package com.its7ire.flasher

import com.its7ire.flasher.domain.PresetRepository
import com.its7ire.flasher.domain.SavedPreset

class FakePresetRepository(
    initial: List<SavedPreset> = emptyList()
) : PresetRepository {
    private val items = initial.toMutableList()

    override fun loadAll(): List<SavedPreset> = items.toList()

    override fun save(preset: SavedPreset): List<SavedPreset> {
        items.removeAll { it.id == preset.id }
        items.add(preset)
        return items.toList()
    }

    override fun delete(id: String): List<SavedPreset> {
        items.removeAll { it.id == id }
        return items.toList()
    }
}
