package com.virtuoso.practicejournal.feature.maestro.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.LibraryKind
import com.virtuoso.practicejournal.core.ui.Btn
import com.virtuoso.practicejournal.core.ui.Icons
import com.virtuoso.practicejournal.core.ui.LocalNav
import com.virtuoso.practicejournal.core.ui.Missing
import com.virtuoso.practicejournal.core.ui.Page
import com.virtuoso.practicejournal.core.ui.PageHeader
import com.virtuoso.practicejournal.core.ui.Screen
import com.virtuoso.practicejournal.core.ui.T
import com.virtuoso.practicejournal.core.ui.Txt
import com.virtuoso.practicejournal.core.ui.muted
import com.virtuoso.practicejournal.core.ui.t
import com.virtuoso.practicejournal.feature.maestro.state.AdviceModel
import com.virtuoso.practicejournal.feature.maestro.state.ReviewModel
import com.virtuoso.practicejournal.feature.planning.ui.RowButton

/** All that Maestro AI can be asked for, in one place. */
@Composable
fun MaestroHomeScreen() = Page(narrow = true) {
    val nav = LocalNav.current; val models = LocalMaestro.current; if (!models.shown) return@Page Missing(t("maestro.off"), t("nav.settings"), Screen.Settings())
    var choosing by remember { mutableStateOf(false) }; var advising by remember { mutableStateOf<AdviceModel?>(null) }; var reading by remember { mutableStateOf<ReviewModel?>(null) }
    Column(Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
        PageHeader(models.name)
        Txt(models.standing, T.sm.muted, Modifier.padding(bottom = 16.dp))
        if (!models.stand.usable) Btn(t("maestro.connect", "name" to models.name), Icons.Sparkles, Modifier.padding(bottom = 16.dp)) { nav.go(Screen.Maestro) }
        else {
            val row = models.row
            if (row?.review != null) RowButton(row.text, icon = Icons.Sparkles) { reading = review(models, row.review) }
            else if (!row?.text.isNullOrEmpty()) RowButton(t("maestro.today"), row.text.takeIf { it != t("maestro.today") }, icon = Icons.Sparkles) { advising = models.advice() }
            RowButton(t("maestro.question"), about = t("maestro.question.hint"), icon = Icons.MessageCircleQuestion) { nav.go(Screen.FromText(question = true)) }
            RowButton(t("maestro.text.title"), about = t("maestro.text.hint"), icon = Icons.ArrowRight) { nav.go(Screen.FromText()) }
            RowButton(t("maestro.score"), about = t("maestro.score.home"), icon = Icons.Music) { nav.go(Screen.EditItem(kind = LibraryKind.piece)) }
            RowButton(t("maestro.review.title"), about = t("maestro.review.days", "count" to models.recent.days), icon = Icons.BarChart) { choosing = true }
            if (models.about.isEmpty()) RowButton(t("maestro.about"), about = t("maestro.aboutHint"), icon = Icons.Pencil) { nav.go(Screen.Maestro) }
            if (models.teaches) RowButton(t("maestro.homeHomework"), icon = Icons.ClipboardList) { nav.go(Screen.Homework) }
        }
        if (models.pasts.isNotEmpty()) RowButton(t("maestro.past"), about = t("maestro.past.hint"), icon = Icons.History) { nav.go(Screen.MaestroPasts) }
        RowButton(t("maestro.settings", "name" to models.name), icon = Icons.Settings) { nav.go(Screen.Maestro) }
    }
    advising?.let { AdviceSheet(it, { advising = null }) { task -> nav.open(Screen.Today(practice = task)) } }
    reading?.let { ReviewSheet(it) { reading = null } }
    if (choosing) ReviewSheet(remember(models.recent) { models.review(models.recent) }, { RecentChoices(models) }) { choosing = false }
}
