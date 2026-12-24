package com.virtuoso.practicejournal.feature.metronome.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.domain.MetronomePreset
import com.virtuoso.practicejournal.core.domain.TunerPreset
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.MetronomeDesk
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.metronome.domain.exportPresets
import com.virtuoso.practicejournal.feature.metronome.domain.parsePresets
import java.util.UUID

/** The settings and the saved setups of the free metronome, and the pitches saved for the tuner. */
@Stable
class MetronomeModels(val desk: MetronomeDesk, private val profiles: ProfileRepository, private val feedback: Feedback, private val t: Texts) {
    val countIn by live { profiles.profile?.metronomeCountIn ?: 1 }
    val presets by live { profiles.profile?.metronomePresets.orEmpty() }
    private fun store(next: List<MetronomePreset>) = profiles.update { it.copy(metronomePresets = next) }
    private fun newId() = "${UUID.randomUUID()}"
    fun add(preset: MetronomePreset, name: String) { if (name.isNotBlank()) feedback.attempt { store(presets + preset.copy(id = newId(), name = name.trim())) } }
    /** Brings in the presets of a file. */
    fun import(text: String) { val read = parsePresets(text); feedback.attempt(done = t("presets.imported", "count" to read.size)) { store(presets + read) } }
    /** Hands the name and the content of their file to `share`. */
    fun export(share: (String, String) -> Unit) { feedback.attempt { share("metronome-presets.json", exportPresets(presets)) } }
    fun rename(preset: MetronomePreset, name: String) { if (name.isNotBlank()) feedback.attempt { store(presets.map { if (it.id == preset.id) it.copy(name = name.trim()) else it }) } }
    fun duplicate(preset: MetronomePreset) = feedback.attempt { store(presets.flatMap { if (it.id == preset.id) listOf(it, it.copy(id = newId(), name = "${it.name} 2".take(60))) else listOf(it) }) }
    fun delete(preset: MetronomePreset) { val before = presets; feedback.undoable(t("presets.deleted"), { store(before.filter { it.id != preset.id }) }) { store(before) } }

    val pitches by live { profiles.profile?.tunerPresets.orEmpty() }
    private fun storePitches(next: List<TunerPreset>) = profiles.update { it.copy(tunerPresets = next) }
    fun addPitch(name: String, hz: Int) = name.isNotBlank() && feedback.attempt { storePitches((pitches + TunerPreset(name.trim(), hz)).distinct()) }
    fun deletePitch(preset: TunerPreset) { val before = pitches; feedback.undoable(t("presets.deleted"), { storePitches(before - preset) }) { storePitches(before) } }
}
