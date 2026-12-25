package com.virtuoso.practicejournal.ui

import com.virtuoso.practicejournal.core.ui.Dark
import com.virtuoso.practicejournal.core.ui.Light
import com.virtuoso.practicejournal.core.ui.contrast
import com.virtuoso.practicejournal.core.ui.parseColor
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.Test

class PaletteTest {
    @Test fun `every text can be read on every paper`() {
        val weak = listOf(Light, Dark).flatMap { p ->
            val papers = mapOf("background" to p.background, "card" to p.card, "popover" to p.popover, "muted" to p.muted, "secondary" to p.secondary, "accent" to p.accent)
            val inks = mapOf("foreground" to p.foreground, "mutedForeground" to p.mutedForeground, "primary" to p.primary, "destructive" to p.destructive, "success" to p.success, "warning" to p.warning, "info" to p.info)
            val pairs = inks.flatMap { (ink, a) -> papers.map { (paper, b) -> Triple("$ink on $paper", a, b) } } + listOf(
                Triple("onPrimary on primary", p.onPrimary, p.primary), Triple("onPrimary on destructive", p.onPrimary, p.destructive),
                Triple("success on its fill", p.success, p.successSubtle), Triple("warning on its fill", p.warning, p.warningSubtle), Triple("info on its fill", p.info, p.infoSubtle),
            ) + if (p.dark) p.key.flatMap { (key, a) -> listOf(p.background, p.card, p.popover).map { Triple("$key", a, it) } } else emptyList()
            pairs.filter { (_, a, b) -> contrast(a, b) < 4.5f }.map { (name, a, b) -> "${if (p.dark) "dark" else "light"}: $name ${contrast(a, b)}" }
        }
        assertEquals(emptyList(), weak)
    }
    @Test fun `a colour typed by hand is seen on dark paper, and left alone on light`() {
        val night = parseColor("#101040")!!; assertTrue(contrast(Dark.legible(night), Dark.background) >= 3); assertEquals(night, Light.legible(night)); assertEquals(Dark.primary, Dark.legible(Dark.primary))
    }
}
