package com.virtuoso.practicejournal.feature.library

import com.virtuoso.practicejournal.Bench
import com.virtuoso.practicejournal.core.domain.CollectionKind
import com.virtuoso.practicejournal.core.domain.I18n
import com.virtuoso.practicejournal.core.domain.Lang
import com.virtuoso.practicejournal.core.domain.LibraryItem
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.domain.MAJOR_CIRCLE
import com.virtuoso.practicejournal.core.domain.MINOR_CIRCLE
import com.virtuoso.practicejournal.core.domain.NoteVal
import com.virtuoso.practicejournal.core.domain.Pitch
import com.virtuoso.practicejournal.core.domain.TechniqueFamily
import com.virtuoso.practicejournal.core.domain.TechniqueSpec
import com.virtuoso.practicejournal.core.domain.keyInfo
import com.virtuoso.practicejournal.core.domain.keyName
import com.virtuoso.practicejournal.core.domain.techniqueTitle
import com.virtuoso.practicejournal.en
import com.virtuoso.practicejournal.feature.library.domain.nextNumber
import com.virtuoso.practicejournal.fixture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LibraryTest {
    private val t = I18n.of(Lang.en)
    private val app = Bench().apply { graph.backup.import(fixture()) }
    private val graph = app.graph

    @Test fun `every key has its names and its signatures`() {
        fun names(minor: Boolean) = (if (minor) MINOR_CIRCLE else MAJOR_CIRCLE).joinToString(" ") { key -> val info = keyInfo(key, minor)!!; "${keyName(key, minor, t)}:${info.signature}${info.twin?.let { "/$it" }.orEmpty()}" }
        assertEquals("C:0 G:1 D:2 A:3 E:4 B:5 F♯/G♭:6/-6 D♭/C♯:-5/7 A♭:-4 E♭:-3 B♭:-2 F:-1", names(false)); assertEquals("A:0 E:1 B:2 F♯:3 C♯:4 G♯/A♭:5/-7 D♯/E♭:6/-6 B♭/A♯:-5/7 F:-4 C:-3 G:-2 D:-1", names(true))
        assertEquals("D♭/C♯", keyName(keyInfo(Pitch.Fs, false)!!.five, false, t))
        assertEquals("F♯/G♭ major scale", techniqueTitle(TechniqueSpec(TechniqueFamily.scale, Pitch.Fs, "major"), t)); assertEquals("Perfect cadence in B♭/A♯ minor", techniqueTitle(TechniqueSpec(TechniqueFamily.cadence, Pitch.Bb, "perfect", minor = true), t))
    }
    @Test fun `each type becomes a material with a section for each key`() {
        val form = graph.libraryModels.itemForm(0, LibraryKind.technique)!!; form.inEveryKey(true); assertEquals(listOf("major"), form.types)
        form.pickTypes(listOf("harmonicMinor", "major")); form.setTechnique(form.draft.technique!!.copy(modifiers = listOf("hands separately"))); form.draft = form.draft.copy(targetBpm = 100, noteVal = NoteVal.quarter, composer = "Hanon"); assertTrue(form.errors.toString(), form.errors.isEmpty()); val before = app.journal.library.count()
        assertTrue(form.save()); assertEquals(before + 2, app.journal.library.count()); val (major, minor) = app.journal.library.rows().takeLast(2); assertEquals("Major scale in all keys, hands separately", major.title); assertEquals("Harmonic minor scale in all keys, hands separately", minor.title)
        assertNull(major.technique); assertEquals(100, minor.targetBpm); assertEquals("Hanon", minor.composer); assertEquals("C G D A E B F♯/G♭ D♭/C♯ A♭ E♭ B♭ F", graph.library.sectionsOf(major.id).joinToString(" ") { it.label }); assertEquals("A", graph.library.sectionsOf(minor.id).first().label)
        val cadences = graph.libraryModels.itemForm(0, LibraryKind.technique)!!; cadences.setTechnique(TechniqueSpec(TechniqueFamily.cadence, Pitch.C, "perfect", minor = true)); cadences.inEveryKey(true); cadences.chromatic = true
        val (item, sections) = cadences.every.single(); assertEquals("Perfect cadence in all minor keys", item.title); assertEquals("C C♯ D D♯/E♭ E F F♯ G G♯/A♭ A B♭/A♯ B", sections.joinToString(" ") { it.label })
        // A piece is in one key, whatever was chosen before.
        cadences.draft = cadences.draft.copy(kind = LibraryKind.piece); assertFalse(cadences.everyKey)
    }
    @Test fun `a title made before the second names is still the app's own`() {
        val id = app.journal.library.add(LibraryItem(subjectId = graph.subjects.active()[0].id, title = "F♯ major scale", kind = LibraryKind.technique, technique = TechniqueSpec(TechniqueFamily.scale, Pitch.Fs, "major"), createdAt = 0))
        val form = graph.libraryModels.itemForm(id, LibraryKind.technique)!!; assertFalse(form.changed); form.setTechnique(form.draft.technique!!.copy(tonic = Pitch.Db)); assertEquals("D♭/C♯ major scale", form.draft.title)
        form.draft = form.draft.copy(title = "My scale"); form.setTechnique(form.draft.technique!!.copy(tonic = Pitch.C)); assertEquals("My scale", form.draft.title)
    }

    @Test fun `numbers go up`() = assertEquals(listOf("13", "no. 13", "no. 10", "IV", "100", ""), listOf("12", "no. 12", "no. 09", "IV", "99", "").map(::nextNumber))
    @Test fun `the index of a book is copied one study after the other`() {
        val book = graph.library.saveCollection(com.virtuoso.practicejournal.core.domain.Collection(kind = CollectionKind.manual, name = "Études", composer = "Chopin")); val model = graph.libraryModels.collection(book)
        val first = model.newMaterial("Study in C"); assertEquals("Chopin", first.item.draft.composer); first.item.draft = first.item.draft.copy(kind = LibraryKind.study); first.reference = "no. 1"; first.page = 6; assertTrue(first.valid && first.save())
        val second = model.newMaterial("", first); assertEquals(LibraryKind.study, second.item.draft.kind); assertEquals("no. 2", second.reference); assertEquals(6, second.page); assertFalse(second.valid); second.item.draft = second.item.draft.copy(title = "Study in A minor"); assertTrue(second.save())
        assertEquals(listOf("Study in C" to "no. 1", "Study in A minor" to "no. 2"), model.inside.map { it.item.title to it.link.reference })
        // One already in the library only takes its place; one already here keeps what is not said again.
        val there = graph.library.active().first { it.title.startsWith("Ballade No. 1") }; val third = model.newMaterial("", second); assertTrue(third.use(there.id)); assertEquals("no. 3", model.inside.last().link.reference); val count = model.inside.size
        third.reference = null; third.page = 9; assertTrue(third.use(there.id)); assertEquals(count, model.inside.size); assertEquals("no. 3" to 9, model.inside.last().link.let { it.reference to it.pageStart })
    }
    @Test fun `a section not saved yet keeps its identity when it moves`() {
        val form = graph.libraryModels.itemForm(0, LibraryKind.piece)!!; form.draft = form.draft.copy(title = "New"); listOf("a", "b", "c").forEach { form.sectionName = it; form.addSection() }
        val a = form.sections[0].id; assertEquals(3, form.sections.map { it.id }.toSet().size); form.moveSection(0, 1); form.moveSection(1, 2); assertEquals(a, form.sections[2].id)
        assertTrue(form.save()); assertEquals(listOf("b", "c", "a"), graph.library.sectionsOf(form.savedId).map { it.label })
    }
}
