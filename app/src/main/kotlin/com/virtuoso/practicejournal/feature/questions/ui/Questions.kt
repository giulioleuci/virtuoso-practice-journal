package com.virtuoso.practicejournal.feature.questions.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.DateStyle
import com.virtuoso.practicejournal.core.domain.HelpRequest
import com.virtuoso.practicejournal.core.domain.Row
import com.virtuoso.practicejournal.core.domain.active
import com.virtuoso.practicejournal.core.domain.dayOf
import com.virtuoso.practicejournal.core.domain.formatDate
import com.virtuoso.practicejournal.core.domain.key
import com.virtuoso.practicejournal.core.domain.label
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.C
import com.virtuoso.practicejournal.core.ui.ConfirmDialog
import com.virtuoso.practicejournal.core.ui.EmptyState
import com.virtuoso.practicejournal.core.ui.Fonts
import com.virtuoso.practicejournal.core.ui.Heading
import com.virtuoso.practicejournal.core.ui.Ic
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.Input
import com.virtuoso.practicejournal.core.ui.ItemTab
import com.virtuoso.practicejournal.core.ui.Labeled
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Look
import com.virtuoso.practicejournal.core.ui.R4
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.Select
import com.virtuoso.practicejournal.core.ui.Sheet
import com.virtuoso.practicejournal.core.ui.Size
import com.virtuoso.practicejournal.core.ui.SubjectDot
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Tabs
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.alpha
import com.virtuoso.practicejournal.core.ui.attempt
import com.virtuoso.practicejournal.core.ui.expandable
import com.virtuoso.practicejournal.core.ui.i18n
import com.virtuoso.practicejournal.core.ui.label
import com.virtuoso.practicejournal.core.ui.live
import com.virtuoso.practicejournal.core.ui.medium
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.num
import com.virtuoso.practicejournal.core.ui.press
import com.virtuoso.practicejournal.core.ui.primary
import com.virtuoso.practicejournal.core.ui.ruleBottom
import com.virtuoso.practicejournal.core.ui.ruleTop
import com.virtuoso.practicejournal.core.ui.serif
import com.virtuoso.practicejournal.core.ui.size
import com.virtuoso.practicejournal.core.ui.spaced
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.core.ui.toast
import com.virtuoso.practicejournal.data.askQuestion
import com.virtuoso.practicejournal.data.of
import com.virtuoso.practicejournal.data.resolveQuestions
import com.virtuoso.practicejournal.data.saveAnswer
import com.virtuoso.practicejournal.data.sectionsOf
import com.virtuoso.practicejournal.db
import com.virtuoso.practicejournal.feature.questions.domain.questionsOn

/** The section a question is about; nothing for a material without sections. */
@Composable
fun QuestionSection(itemId: Int?, value: Int?, onChange: (Int?) -> Unit) {
    val sections = live(itemId) { itemId?.let { sectionsOf(it) }.orEmpty() }
    if (sections.isNotEmpty()) Labeled(t("help.section"), style = T.sm, gap = 4.dp) { Select(value, listOf(null to t("progress.allSegments")) + sections.map { it.id to it.label }, onChange, t("help.section")) }
}
/** The section's name, deleted ones included. */
@Composable
fun sectionName(question: HelpRequest): String? = live(question.segmentId) { question.segmentId?.let { segments[it]?.label } }
@Composable
private fun Caps(text: String) = Txt(text.uppercase(), T.xs.muted.spaced)

/** The teacher's answer in its own box, or the field to write it. */
@Composable
private fun Answer(question: HelpRequest, editing: Boolean, heading: String, onDone: () -> Unit, edit: (@Composable () -> Unit)? = null) {
    if (!editing && question.answer == null) return
    Column(Modifier.fillMaxWidth().background(C.accent.alpha(0.3f)).padding(16.dp, 12.dp), Arrangement.spacedBy(8.dp)) {
        if (editing) {
            var text by remember { mutableStateOf(question.answer.orEmpty()) }
            Input(text, { text = it }, t("recap.editAnswer"), placeholder = t("help.answerPlaceholder"), multiline = true, minHeight = 96.dp, autoFocus = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn(t("common.cancel"), null, Modifier.weight(1f), Look.outline, onClick = onDone)
                Btn(t("recap.saveAnswer"), null, Modifier.weight(2f), enabled = text.isNotBlank()) { if (attempt { db.saveAnswer(question.id, text) }) { toast(t("toast.answerSaved")); onDone() } }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Ic(Icons.MessageSquareQuote, 14.dp, C.mutedForeground); Caps(heading) }
            Txt(question.answer.orEmpty(), T.of(14, 22.75)); edit?.invoke()
            question.answeredAt?.let { Txt(formatDate(dayOf(it), i18n.lang, DateStyle.medium), T.xs.num.muted) }
        }
    }
}

/** The questions on a material: a new one to write, then the open and the answered ones. */
@Composable
fun ItemQuestions(itemId: Int, section: Int? = null) = Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    var draft by remember { mutableStateOf("") }; var about by remember { mutableStateOf(section) }
    var open by remember { mutableStateOf<Int?>(null) }; var answering by remember { mutableStateOf<Int?>(null) }; var deleting by remember { mutableStateOf<Int?>(null) }
    val questions = live(itemId) { helpRequests.rows("{itemId} = ?", itemId) }.sortedWith(compareBy<HelpRequest> { it.resolved }.thenByDescending { it.createdAt })
    Column(Modifier.fillMaxWidth().clip(R4.md).background(C.card).padding(16.dp), Arrangement.spacedBy(12.dp)) {
        Caps(t("help.newQuestion"))
        Input(draft, { draft = it }, t("help.newQuestion"), placeholder = t("help.questionPlaceholder"), multiline = true)
        QuestionSection(itemId, about) { about = it }
        Btn(t("help.newQuestion"), Icons.Plus, Modifier.fillMaxWidth(), enabled = draft.isNotBlank()) { if (attempt { db.askQuestion(itemId, draft, about) }) { draft = ""; toast(t("help.questionSaved")) } }
    }
    if (questions.isEmpty()) return@Column EmptyState(t("help.noQuestions"))
    Column(Modifier.ruleTop()) {
        questions.forEach { q ->
            val shown = open == q.id
            Column(Modifier.fillMaxWidth().ruleBottom()) {
                Row(Modifier.fillMaxWidth().press { open = if (shown) null else q.id }.expandable(shown) { open = if (shown) null else q.id }.padding(12.dp), Arrangement.spacedBy(8.dp)) {
                    Ic(if (q.resolved) Icons.CheckCircle else Icons.MessageCircleQuestion, color = if (q.resolved) C.mutedForeground else C.primary, modifier = Modifier.padding(top = 2.dp))
                    Column(Modifier.weight(1f)) { sectionName(q)?.let { Txt(it, T.xs.serif.medium.muted) }; Txt(q.question, T.of(14, 19.25, Fonts.serif), lines = if (shown) Int.MAX_VALUE else 2) }
                    Ic(if (shown) Icons.ChevronUp else Icons.ChevronDown)
                }
                if (shown) {
                    val editing = answering == q.id
                    Answer(q, editing, t("recap.saveAnswer"), { answering = null })
                    Row(Modifier.fillMaxWidth().ruleTop(C.border.alpha(0.5f)).heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (!editing) RowAction(t(if (q.answer != null) "recap.editAnswer" else "recap.recordAnswer"), Icons.MessageSquareQuote, true, Modifier.weight(1f)) { answering = q.id }
                        RowAction(t("common.delete"), Icons.Close, false, Modifier.weight(1f)) { deleting = q.id }
                    }
                }
            }
        }
    }
    deleting?.let { id -> ConfirmDialog(t("help.deleteQuestion"), t("help.deleteQuestionDesc"), { deleting = null }) { db.helpRequests.delete(id) } }
}
/** One of the actions sharing the row under something. */
@Composable
fun RowAction(text: String, icon: Char, main: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) = Row(modifier.heightIn(min = 44.dp).press(onClick = onClick), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
    Ic(icon, 14.dp, if (main) C.primary else C.mutedForeground); Txt(text, T.of(12, 16, Fonts.control).copy(color = if (main) C.primary else C.mutedForeground))
}

@Composable
fun QuestionsSheet(itemId: Int, title: String, section: Int? = null, onClose: () -> Unit) = Sheet(t("recap.title"), onClose, title, tall = true) { ItemQuestions(itemId, section) }

/** The teacher's recorded answers on a material, at hand during practice. */
@Composable
fun AnswersSheet(itemId: Int, title: String? = null, onClose: () -> Unit) {
    var editing by remember { mutableStateOf<Int?>(null) }
    val answered = live(itemId) { helpRequests.rows("{itemId} = ?", itemId) }.filter { !it.answer.isNullOrEmpty() }.sortedByDescending { it.answeredAt ?: 0 }
    Sheet(t("teacherAnswers.title"), onClose, t("teacherAnswers.subtitle"), tall = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { Ic(Icons.BookMarked, 14.dp, C.mutedForeground); Txt(title ?: live(itemId) { library[itemId]?.title }.orEmpty(), T.xs.muted) }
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
fun RecapSheet(subjectId: Int?, onClose: () -> Unit) {
    val nav = LocalNav.current; var answered by remember { mutableStateOf(false) }; var editing by remember { mutableStateOf<Int?>(null) }
    val items = live { library.active() }; val subjects = live { subjects.rows() }; val all = live { helpRequests.rows() }.let { if (subjectId == null) it else questionsOn(subjectId, it, items) }
    val shown = all.filter { it.resolved == answered }.sortedByDescending { it.createdAt }
    Sheet(t("recap.title"), onClose, t("recap.subtitle"), tall = true) {
        Tabs(answered, listOf(false to t("recap.openTab"), true to t("recap.answeredTab")), { answered = it }, Modifier.fillMaxWidth(), boxed = true)
        if (shown.isEmpty()) return@Sheet EmptyState(t(if (answered) "recap.noAnswers" else "recap.noOpenQuestions"))
        if (!answered) Btn(t("recap.resolveAll"), Icons.CheckCircle, Modifier.fillMaxWidth(), Look.outline, Size.sm) { if (attempt { db.resolveQuestions(shown.map { it.id }) }) toast(t("toast.allMarkedResolved")) }
        shown.groupBy { q -> items.find { it.id == q.itemId }?.let { item -> subjects.find { it.id == item.subjectId } } }.forEach { (subject, asked) ->
            Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                Heading((subject?.name ?: t("diary.otherSubject")).uppercase(), T.xs.serif.muted.spaced, Modifier.padding(horizontal = 4.dp))
                asked.groupBy { it.itemId }.forEach { (itemId, questions) -> key(itemId) {
                    var open by remember { mutableStateOf(false) }; val item = items.find { it.id == itemId }
                    Column(Modifier.fillMaxWidth().clip(R4.md).background(C.card)) {
                        Row(Modifier.fillMaxWidth().press { open = !open }.expandable(open) { open = !open }.heightIn(min = 48.dp).padding(14.dp, 12.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                            SubjectDot(subject); Txt(item?.title ?: t("recap.generalQuestions"), T.of(16, 22, Fonts.serif), Modifier.weight(1f), 1)
                            Txt("${questions.size}", T.xs.num.muted, Modifier.background(C.accent.alpha(0.6f), R4.full).padding(8.dp, 2.dp)); Ic(if (open) Icons.ChevronUp else Icons.ChevronDown, color = C.mutedForeground)
                        }
                        if (open) Column(Modifier.padding(14.dp, 0.dp, 14.dp, 14.dp)) {
                            if (item != null) Row(Modifier.press { onClose(); nav.go(Screen.Item(item.id, ItemTab.questions)) }.heightIn(min = 44.dp).padding(bottom = 12.dp), Arrangement.spacedBy(2.dp), Alignment.CenterVertically) { Txt(t("recap.openInLibrary"), T.xs.primary); Ic(Icons.ChevronRight, 12.dp, C.primary) }
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { questions.forEach { q ->
                                Column(Modifier.fillMaxWidth().clip(R4.lg).background(C.background.alpha(0.4f)).border(1.dp, C.border.alpha(0.5f), R4.lg)) {
                                    Row(Modifier.padding(12.dp, 12.dp, 12.dp, 8.dp), Arrangement.spacedBy(8.dp)) {
                                        Ic(if (q.resolved) Icons.CheckCircle else Icons.MessageCircleQuestion, color = if (q.resolved) C.mutedForeground else C.primary, modifier = Modifier.padding(top = 2.dp))
                                        Column(Modifier.weight(1f)) { sectionName(q)?.let { Txt(it, T.xs.medium.muted) }; Txt(q.question, T.sm) }
                                    }
                                    Answer(q, editing == q.id, t("teacherAnswers.answer"), { editing = null })
                                    if (editing != q.id) Row(Modifier.fillMaxWidth().ruleTop(C.border.alpha(0.5f))) {
                                        RowAction(t(if (q.answer != null) "recap.editAnswer" else "recap.recordAnswer"), Icons.MessageSquareQuote, true, Modifier.weight(1f)) { editing = q.id }
                                        if (!q.resolved) RowAction(t("recap.resolve"), Icons.CheckCircle, false, Modifier.weight(1f)) { if (attempt { db.resolveQuestions(listOf(q.id)) }) toast(t("toast.markedResolved")) }
                                    }
                                }
                            } }
                        }
                    }
                } }
            }
        }
    }
}
/** Under a lesson: the open questions of its subject, and the summary to print for it. */
@Composable
fun LessonLinks(subjectId: Int) {
    val nav = LocalNav.current; var open by remember { mutableStateOf(false) }; val asked = live(subjectId) { questionsOn(subjectId, helpRequests.rows(), library.active()) }.count { !it.resolved }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        val link = @Composable { icon: Char, words: String, count: Int, onClick: () -> Unit ->
            Row(Modifier.press(onClick = onClick).heightIn(min = 44.dp), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                Ic(icon, color = C.primary); Txt(words, T.of(13, 19.5).medium.primary); if (count > 0) Txt("$count", T.xs.num.copy(color = C.onPrimary), Modifier.background(C.primary, R4.full).padding(6.dp, 2.dp))
            }
        }
        link(Icons.MessageCircleQuestion, t("lessons.questionsShort"), asked) { open = true }
        link(Icons.FileText, t("lessons.summaryShort"), 0) { nav.go(Screen.Print(subjectId)) }
    }
    if (open) RecapSheet(subjectId) { open = false }
}
