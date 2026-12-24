package com.virtuoso.practicejournal.feature.metronome.domain

import com.virtuoso.practicejournal.core.domain.MetronomePreset
import com.virtuoso.practicejournal.core.domain.json
import com.virtuoso.practicejournal.core.domain.preset
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import java.util.UUID
import kotlinx.serialization.Serializable

@Serializable private data class PresetFile(val kind: String, val version: Int, val presets: List<MetronomePreset>)
private const val PRESETS_KIND = "virtuoso-metronome-presets"
fun exportPresets(presets: List<MetronomePreset>): String = json.encodeToString(PresetFile(PRESETS_KIND, 1, presets))
/** Presets from a file, with fresh ids; throws when it is not a preset file. */
fun parsePresets(text: String): List<MetronomePreset> = json.decodeFromString<PresetFile>(text).also { file ->
    require(file.kind == PRESETS_KIND && file.version == 1 && file.presets.size <= 100) { "Not a preset file" }
    requireValid(problems { each("presets", file.presets) { preset(it) } })
}.presets.map { it.copy(id = "${UUID.randomUUID()}") }
