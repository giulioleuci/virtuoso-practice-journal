package com.virtuoso.practicejournal.feature.subjects.state

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.virtuoso.practicejournal.core.domain.ColorKey
import com.virtuoso.practicejournal.core.domain.SubjectType
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.layersOf
import com.virtuoso.practicejournal.core.domain.methods
import com.virtuoso.practicejournal.core.domain.nameTaken
import com.virtuoso.practicejournal.core.state.Feedback
import com.virtuoso.practicejournal.core.state.Texts
import com.virtuoso.practicejournal.core.state.live
import com.virtuoso.practicejournal.feature.library.data.LibraryRepository
import com.virtuoso.practicejournal.feature.subjects.data.SubjectRepository

/** The subjects studied, for the screens that set them up. */
@Stable
class SubjectModels(private val subjects: SubjectRepository, private val library: LibraryRepository, private val feedback: Feedback, private val t: Texts) {
    val active by live { subjects.active() }
    /** How many techniques each subject has. */
    val techniques by live { subjects.techniques().groupingBy { it.subjectId }.eachCount() }

    fun taken(name: String) = nameTaken(active.map { it.id to it.name }, name)
    /** Returns the id of the new subject; null when it could not be saved. */
    fun create(name: String, type: SubjectType): Int? { var id: Int? = null; feedback.attempt { id = subjects.createSubject(name, type) }; return id }
    fun subject(id: Int) = SubjectModel(id, subjects, library, feedback, t)
}

private val HEX = Regex("#[0-9a-f]{6}")
private fun <E> List<E>.with(i: Int, value: E) = toMutableList().also { it[i] = value }

/** One subject with its aspects, techniques, study methods and look. What writes answers whether it was saved. */
@Stable
class SubjectModel(private val id: Int, private val subjects: SubjectRepository, private val library: LibraryRepository, private val feedback: Feedback, private val t: Texts) {
    /** Null when there is none, or no longer. */
    val subject by live { subjects[id]?.takeIf { it.active } }
    val layers by live { subject?.let(::layersOf).orEmpty() }
    val techniques by live { subjects.techniquesOf(id) }
    val methods by live { subject?.practiceModifiers.orEmpty() }

    fun taken(name: String) = nameTaken(subjects.active().map { it.id to it.name }, name, id)
    fun rename(name: String) = feedback.attempt { subjects.rename(id, name) }
    fun remove() = feedback.attempt(done = t("toast.subjectDeleted")) { subjects.removeSubject(id) }

    fun addLayer(name: String) = feedback.attempt { subjects.editLayers(id) { it + name } }
    fun renameLayer(i: Int, name: String) = feedback.attempt { subjects.editLayers(id) { it.with(i, name) } }
    fun removeLayer(i: Int) = layers[i].let { layer -> feedback.attempt { subjects.editLayers(id) { it - layer } } }

    fun addTechnique(name: String) = nameTaken(techniques.map { it.id to it.name }, name) || feedback.attempt { subjects.addTechnique(id, name) }
    fun renameTechnique(i: Int, name: String) = feedback.attempt { subjects.renameTechnique(techniques[i].id, name) }
    fun removeTechnique(i: Int) = feedback.attempt { library.removeTechnique(techniques[i].id) }

    fun addMethod(name: String) = feedback.attempt { subjects.setPracticeModifiers(id, methods + name) }
    fun renameMethod(i: Int, name: String) = feedback.attempt { subjects.setPracticeModifiers(id, methods.with(i, name)) }
    fun removeMethod(i: Int) = feedback.attempt { subjects.setPracticeModifiers(id, methods - methods[i]) }

    fun paint(color: ColorKey?) = feedback.attempt { subjects.paint(id, color) }
    /** `hex` as typed: what is not a colour is left alone; null goes back to the one of the app. */
    fun paintCustom(hex: String?) { val color = hex?.trim()?.lowercase(); if (color != subject?.customColor && (color == null || HEX.matches(color))) feedback.attempt { subjects.paint(id, custom = color) } }
}
