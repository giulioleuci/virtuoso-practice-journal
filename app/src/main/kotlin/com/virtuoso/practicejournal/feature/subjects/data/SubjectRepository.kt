package com.virtuoso.practicejournal.feature.subjects.data

import com.virtuoso.practicejournal.core.data.Db
import com.virtuoso.practicejournal.core.data.ProfileRepository
import com.virtuoso.practicejournal.core.data.Table
import com.virtuoso.practicejournal.core.domain.Clock
import com.virtuoso.practicejournal.core.domain.ColorKey
import com.virtuoso.practicejournal.core.domain.Profile
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.Technique
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.layersOf
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.problems
import com.virtuoso.practicejournal.core.domain.requireValid
import com.virtuoso.practicejournal.core.ui.now
import kotlinx.serialization.json.add

/** What is studied: the subjects and the techniques of each. */
class SubjectRepository(private val db: Db, private val subjects: Table<Subject>, private val techniques: Table<Technique>, private val profiles: ProfileRepository, private val clock: Clock) {
    fun active(): List<Subject> = subjects.active()
    /** Deleted ones too, for what still names them. */
    fun all(): List<Subject> = subjects.rows()
    operator fun get(id: Int?): Subject? = subjects[id]
    fun techniques(): List<Technique> = techniques.active()
    fun allTechniques(): List<Technique> = techniques.rows()
    fun techniquesOf(subjectId: Int?): List<Technique> = if (subjectId == null) emptyList() else techniques.active("{subjectId} = ?", subjectId)
    fun techniques(ids: List<Int>): List<Technique> = techniques[ids]
    /** The names of the ones not deleted, in the order asked. */
    fun techniqueNames(ids: List<Int>): List<String> = ids.mapNotNull { techniques[it]?.takeIf { x -> x.active }?.name }

    fun createSubject(name: String, type: SubjectType) = subjects.add(Subject(name = name, type = type, layers = type.aspects, createdAt = clock.now()))
    /** Soft deletes: materials, plans and history keep pointing at these rows, and backups validate those references. */
    fun removeSubject(id: Int) = db.transaction { val at = clock.now(); techniques.updateAll(techniques.ids("{subjectId} = ?", id)) { it.copy(deletedAt = at) }; subjects.update(id) { it.copy(deletedAt = at) } }
    fun rename(id: Int, name: String) { subjects.update(id) { it.copy(name = name) } }
    /** A colour of the app's, or one of the musician's own (`custom`) over it. */
    fun paint(id: Int, color: ColorKey?) { subjects.update(id) { it.copy(color = color, customColor = null) } }
    fun paint(id: Int, custom: String?) { subjects.update(id) { it.copy(customColor = custom) } }
    fun editLayers(id: Int, change: (List<String>) -> List<String>) { subjects.update(id) { it.copy(layers = change(layersOf(it)).distinct()) } }
    fun setPracticeModifiers(id: Int, names: List<String>) { val trimmed = names.map { it.trim() }; requireValid(problems { methods(trimmed, "practiceModifiers") }); check(subjects.update(id) { it.copy(practiceModifiers = trimmed) }) { "Missing subject" } }
    fun addTechnique(subjectId: Int, name: String) = techniques.add(Technique(subjectId = subjectId, name = name, createdAt = clock.now()))
    fun renameTechnique(id: Int, name: String) { techniques.update(id) { it.copy(name = name) } }
    /** Only its name goes: the library, which must let go of it first, calls this. */
    internal fun retireTechnique(id: Int) = techniques.update(id) { it.copy(deletedAt = clock.now()) }

    /** Ends the onboarding: the profile and its first subjects. */
    fun initialize(profile: Profile, first: List<Subject>) = db.transaction {
        val at = clock.now()
        subjects.addAll(first.map { it.copy(layers = layersOf(it), createdAt = at) }); profiles.start(profile.copy(createdAt = at))
    }
}
