package com.virtuoso.practicejournal.feature.questions.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.HelpRequest
import com.virtuoso.practicejournal.core.domain.dayOf
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.ui.BackLink
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.CheckBox
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.CountBadge
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.FirstOf
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.ItemTab
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.SaveRow
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.Small
import com.virtuoso.practicejournal.core.ui.SubjectDot
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.TextLink
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.rememberLeave
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.semibold
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.spaced
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.unfold
import com.virtuoso.practicejournal.feature.questions.state.QuestionModels

val LocalQuestions = staticCompositionLocalOf<QuestionModels> { error("No questions") }

/** The section a question is about; nothing for a material without sections. */
@Composable
fun QuestionSection(itemId: Int?, value: Int?, onChange: (Int?) -> Unit) {
    val models = LocalQuestions.current; val sections by remember(itemId) { models.sections(itemId) }
    if (sections.isNotEmpty()) Labeled(t("help.section"), style = T.sm, gap = 4.dp) { Select(value, listOf(null to t("progress.allSegments")) + sections.map { it.id to it.label }, onChange, t("help.section")) }
}
/** The section's name, deleted ones included. */
@Composable
fun sectionName(question: HelpRequest): String? { val models = LocalQuestions.current; return remember(question.segmentId) { models.sectionName(question) }.value }
@Composable
private fun Caps(text: String) = Txt(text.uppercase(), T.xs.muted.spaced)

/** The teacher's answer in its own box, or the field to write it. */
@Composable
private fun Answer(question: HelpRequest, editing: Boolean, heading: String, onDone: () -> Unit, edit: (@Composable () -> Unit)? = null) {
    if (!editing && question.answer == null) return
    val models = LocalQuestions.current
    Column(Modifier.fillMaxWidth().background(C.accent.alpha(0.3f)).padding(16.dp, 12.dp), Arrangement.spacedBy(8.dp)) {
        if (editing) {
            var text by remember { mutableStateOf(question.answer.orEmpty()) }
            Input(text, { text = it }, t("recap.editAnswer"), placeholder = t("help.answerPlaceholder"), multiline = true, minHeight = 96.dp, autoFocus = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(t("common.cancel"), null, Modifier.weight(1f), Look.outline, onClick = onDone)
                Btn(t("recap.saveAnswer"), null, Modifier.weight(2f), enabled = text.isNotBlank()) { if (models.answer(question, text)) onDone() }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Ic(Icons.MessageSquareQuote, 14.dp, C.mutedForeground); Caps(heading) }
            Txt(question.answer.orEmpty(), T.of(14, 22.75)); edit?.invoke()
            question.answeredAt?.let { Txt(formatDate(dayOf(it), i18n.lang, DateStyle.medium), T.xs.num.muted) }
        }
    }
}

/** The questions on a material: a new one to write, begun with `words`, then the open and the answered ones. */
@Composable
fun ItemQuestions(itemId: Int, section: Int? = null, words: String = "") = Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    val models = LocalQuestions.current; var draft by remember { mutableStateOf(words) }; var about by remember { mutableStateOf(section) }
    var open by remember { mutableStateOf<Int?>(null) }; var answering by remember { mutableStateOf<Int?>(null) }; var deleting by remember { mutableStateOf<Int?>(null) }
    val questions by remember(itemId) { models.of(itemId) }
    Column(Modifier.fillMaxWidth().clip(R4.md).background(C.card).padding(16.dp), Arrangement.spacedBy(12.dp)) {
        Caps(t("help.newQuestion"))
        Input(draft, { draft = it }, t("help.newQuestion"), placeholder = t("help.questionPlaceholder"), multiline = true)
        QuestionSection(itemId, about) { about = it }
        Btn(t("help.newQuestion"), Icons.Plus, Modifier.fillMaxWidth(), enabled = draft.isNotBlank()) { if (models.ask(itemId, draft, about)) draft = "" }
    }
    if (questions.isEmpty()) return@Column EmptyState(t("help.noQuestions"))
    Column(Modifier.ruleTop()) {
        questions.forEach { q ->
            val shown = open == q.id
            Column(Modifier.fillMaxWidth().ruleBottom()) {
                Row(Modifier.fillMaxWidth().unfold(shown) { open = if (shown) null else q.id }.padding(12.dp), Arrangement.spacedBy(8.dp)) {
                    Asked(q, sectionName(q), if (shown) Int.MAX_VALUE else 2)
                    Ic(if (shown) Icons.ChevronUp else Icons.ChevronDown)
                }
                if (shown) {
                    val editing = answering == q.id
                    Answer(q, editing, t("recap.saveAnswer"), { answering = null })
                    Row(Modifier.fillMaxWidth().ruleTop(C.border.alpha(0.5f)).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!editing) AnswerAction(q) { answering = q.id }
                        RowAction(t("common.delete"), Icons.Close, false, Modifier.weight(1f)) { deleting = q.id }
                    }
                }
            }
        }
    }
    deleting?.let { id -> ConfirmDialog(t("help.deleteQuestion"), t("help.deleteQuestionDesc"), { deleting = null }) { models.delete(id) } }
}
/** A question, whether it is settled and the section it is about. */
@Composable
private fun RowScope.Asked(q: HelpRequest, section: String?, lines: Int = Int.MAX_VALUE) {
    Ic(if (q.resolved) Icons.CheckCircle else Icons.MessageCircleQuestion, color = if (q.resolved) C.mutedForeground else C.primary, modifier = Modifier.padding(top = 2.dp))
    Column(Modifier.weight(1f)) { section?.let { Txt(it, T.xs.serif.medium.muted) }; Txt(q.question, T.of(14, 19.25, Fonts.serif), lines = lines) }
}
/** One of the actions sharing the row under something. */
@Composable
fun RowAction(text: String, icon: Char, main: Boolean, modifier: Modifier, onClick: () -> Unit) = Row(modifier.heightIn(min = 44.dp).press(onClick = onClick), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
    Ic(icon, 14.dp, if (main) C.primary else C.mutedForeground); Txt(text, T.of(12, 16, Fonts.control).copy(color = if (main) C.primary else C.mutedForeground))
}
@Composable
private fun RowScope.AnswerAction(q: HelpRequest, onClick: () -> Unit) = RowAction(t(if (q.answer != null) "recap.editAnswer" else "recap.recordAnswer"), Icons.MessageSquareQuote, true, Modifier.weight(1f), onClick)

@Composable
fun QuestionsSheet(itemId: Int, title: String, section: Int? = null, words: String = "", onClose: () -> Unit) = Sheet(t("recap.title"), onClose, title, tall = true) { ItemQuestions(itemId, section, words) }

/** The teacher's recorded answers on a material, at hand during practice. */
@Composable
fun AnswersSheet(itemId: Int, title: String, onClose: () -> Unit) {
    var editing by remember { mutableStateOf<Int?>(null) }; val models = LocalQuestions.current; val answered by remember(itemId) { models.answers(itemId) }
    Sheet(t("teacherAnswers.title"), onClose, t("teacherAnswers.subtitle"), tall = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Ic(Icons.BookMarked, 14.dp, C.mutedForeground); Txt(title, T.xs.muted) }
        if (answered.isEmpty()) EmptyState(t("teacherAnswers.empty"))
        answered.forEach { q ->
            Column(Modifier.fillMaxWidth().clip(R4.md).background(C.card)) {
                Column(Modifier.padding(16.dp, 12.dp), Arrangement.spacedBy(4.dp)) { Caps(t("teacherAnswers.question")); sectionName(q)?.let { Txt(it, T.xs.medium.muted) }; Txt(q.question, T.of(14, 19.25)) }
                Answer(q, editing == q.id, t("teacherAnswers.answer"), { editing = null }) { Btn(t("recap.editAnswer"), look = Look.outline, size = Size.sm) { editing = q.id } }
            }
        }
    }
}

/** All the questions, or those of one subject, by subject and material: the open ones to ask at the lesson, and the answered ones. */
@Composable
fun QuestionsScreen(subjectId: Int?) = Page(narrow = true) {
    val nav = LocalNav.current; val models = LocalQuestions.current; val saved = rememberSaveable { mutableStateOf(false) }; val model = remember(subjectId) { models.recap(subjectId, saved) }; val answered = model.answered
    BackLink(t("common.back")) { nav.back(Screen.Lessons) }; PageHeader(t("recap.title"))
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Txt(t("recap.subtitle"), T.sm.muted)
        Tabs(answered, listOf(false to t("recap.openTab"), true to t("recap.answeredTab")), { model.answered = it }, Modifier.fillMaxWidth(), boxed = true)
        if (model.groups.isEmpty()) return@Column EmptyState(t(if (answered) "recap.noAnswers" else "recap.noOpenQuestions"))
        if (!answered) Btn(t("recap.resolveAll"), Icons.CheckCircle, Modifier.fillMaxWidth(), Look.outline, Size.sm) { model.resolveAll() }
        model.groups.forEach { (subject, asked) ->
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                Heading((subject?.name ?: t("diary.otherSubject")).uppercase(), T.xs.serif.muted.spaced, Modifier.padding(horizontal = 4.dp))
                asked.forEach { about -> key(about.questions.first().itemId) {
                    var open by rememberSaveable { mutableStateOf(false) }; val item = about.item; val questions = about.questions
                    Column(Modifier.fillMaxWidth().clip(R4.md).background(C.card)) {
                        Row(Modifier.fillMaxWidth().unfold(open) { open = !open }.heightIn(min = 48.dp).padding(14.dp, 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            SubjectDot(subject); Txt(item?.title ?: t("recap.generalQuestions"), T.of(16, 22, Fonts.serif), Modifier.weight(1f), 1)
                            Txt("${questions.size}", T.xs.num.muted, Modifier.background(C.accent.alpha(0.6f), R4.full).padding(8.dp, 2.dp)); Ic(if (open) Icons.ChevronUp else Icons.ChevronDown, color = C.mutedForeground)
                        }
                        if (open) Column(Modifier.padding(14.dp, 0.dp, 14.dp, 14.dp)) {
                            if (item != null) Row(Modifier.press { nav.go(Screen.Item(item.id, ItemTab.questions)) }.heightIn(min = 44.dp).padding(bottom = 12.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) { Txt(t("recap.openInLibrary"), T.xs.primary); Ic(Icons.ChevronRight, 12.dp, C.primary) }
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { questions.forEach { q ->
                                key(q.id) { QuestionCard(q, sectionName(q)) }
                            } }
                        }
                    }
                } }
            }
        }
    }
}
/** A question with its answer, or the ways to settle it. */
@Composable
private fun QuestionCard(q: HelpRequest, about: String?) = Column(Modifier.fillMaxWidth().clip(R4.lg).background(C.background.alpha(0.4f)).border(1.dp, C.border.alpha(0.5f), R4.lg)) {
    val models = LocalQuestions.current; var editing by remember { mutableStateOf(false) }
    Row(Modifier.padding(12.dp, 12.dp, 12.dp, 8.dp), Arrangement.spacedBy(8.dp)) { Asked(q, about) }
    Answer(q, editing, t("teacherAnswers.answer"), { editing = false })
    if (!editing) Row(Modifier.fillMaxWidth().ruleTop(C.border.alpha(0.5f))) {
        AnswerAction(q) { editing = true }
        if (!q.resolved) RowAction(t("recap.resolve"), Icons.CheckCircle, false, Modifier.weight(1f)) { models.resolve(q) }
    }
}
/** The open questions on a subject, to answer while the lesson goes on. Nothing without any. */
@Composable
fun QuestionsToAsk(subjectId: Int) {
    val models = LocalQuestions.current; val open by remember(subjectId) { models.open(subjectId) }
    if (open.isNotEmpty()) Column(Modifier.padding(bottom = 24.dp), Arrangement.spacedBy(12.dp)) {
        Heading("${t("lessonLive.questions")} (${open.size})", T.of(20, 27.5).serif.semibold)
        FirstOf(open, 3) { shown -> shown.forEach { q -> key(q.id) { val about by remember(q) { models.about(q) }; QuestionCard(q, about) } } }
    }
}
/** The open questions on a subject to go over before a lesson: a tick settles one. */
@Composable
fun QuestionList(subjectId: Int) = Column {
    val models = LocalQuestions.current; val open by remember(subjectId) { models.open(subjectId) }; var asking by remember { mutableStateOf(false) }
    if (open.isEmpty()) Txt(t("recap.noOpenQuestions"), T.sm.muted)
    open.forEach { q -> key(q.id) { val about by remember(q) { models.about(q) }
        CheckBox(false, { models.resolve(q) }, Modifier.fillMaxWidth(), label = t("lessons.resolveQuestion", "question" to q.question)) { Column { Txt(q.question, T.sm); about?.let { Txt(it, T.xs.muted) } } }
    } }
    TextLink(t("lessons.addQuestion"), Icons.Plus) { asking = true }
    if (asking) NewQuestionSheet(subjectId) { asking = false }
}
/** A question on a subject and, if one wants, on a material of it. */
@Composable
private fun NewQuestionSheet(subjectId: Int, onClose: () -> Unit) {
    val models = LocalQuestions.current; val materials by remember(subjectId) { models.materials(subjectId) }
    var question by remember { mutableStateOf("") }; var item by remember { mutableStateOf<Int?>(null) }; var section by remember { mutableStateOf<Int?>(null) }; val changed = question.isNotBlank(); val leave = rememberLeave(changed)
    Sheet(t("help.newQuestion"), { leave(onClose) }, asks = changed, footer = { SaveRow({ leave(onClose) }, t("common.add"), changed) { if (models.ask(item, question, section, subjectId = subjectId)) onClose() } }) {
        Input(question, { question = it }, t("help.newQuestion"), placeholder = t("help.questionPlaceholder"), multiline = true, autoFocus = true)
        if (materials.isNotEmpty()) Small(t("help.material")) { Select(item, listOf(null to t("help.noMaterial")) + materials.map { it.id to it.title }, { item = it; section = null }, t("help.material")) }
        QuestionSection(item, section) { section = it }
    }
}
/** Under a teacher: the open questions of its subject, and the summary to print for it. */
@Composable
fun LessonLinks(subjectId: Int) {
    val nav = LocalNav.current; val models = LocalQuestions.current; val asked by remember(subjectId) { models.waiting(subjectId) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        val link = @Composable { icon: Char, words: String, count: Int, onClick: () -> Unit ->
            Row(Modifier.press(onClick = onClick).heightIn(min = 44.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                Ic(icon, color = C.primary); Txt(words, T.of(13, 19.5).medium.primary); CountBadge(count)
            }
        }
        link(Icons.MessageCircleQuestion, t("lessons.questionsShort"), asked) { nav.go(Screen.Questions(subjectId)) }
        link(Icons.FileText, t("lessons.summaryShort"), 0) { nav.go(Screen.Print(subjectId)) }
    }
}

/** That the teacher has answered, and how many times: a tap reads the answers. */
@Composable
fun AnswersButton(count: Int, onClick: () -> Unit) = Row(
    Modifier.minimumInteractiveComponentSize().press("${t("teacherAnswers.openLabel")}: $count", onClick = onClick).heightIn(min = 28.dp).background(C.info, R4.md).padding(horizontal = 7.dp),
    Arrangement.spacedBy(3.dp), Alignment.CenterVertically,
) { Ic(Icons.MessageSquareQuote, 16.dp, C.background); Txt("$count", T.xs.num.semibold.copy(color = C.background), Modifier.clearAndSetSemantics { }) }
