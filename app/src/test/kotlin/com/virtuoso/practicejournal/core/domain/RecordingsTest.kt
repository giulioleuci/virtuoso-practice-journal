package com.virtuoso.practicejournal.core.domain

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.assertEquals
import org.junit.Test
import org.w3c.dom.Element

class RecordingsTest {
    @Test fun `a shared recording is named after what is there`() {
        assertEquals("Ballade - Primo tema - 2026-12-12.m4a", clipFile("Ballade", "Primo tema", "2026-12-12"))
        assertEquals("Ballade - 2026-12-12.m4a", clipFile("Ballade", null, "2026-12-12")); assertEquals("2026-12-12.m4a", clipFile(null, " / ", "2026-12-12"))
        assertEquals("Suite 1 Gigue - take 2 slow - 2026-12-12.m4a", clipFile("Suite 1: \"Gigue\"", "take 2\n<slow>?", "2026-12-12"))
        assertEquals("${"a".repeat(60)} - 2026-12-12.m4a", clipFile("a".repeat(90), null, "2026-12-12"))
    }
    @Test fun `no copy Android makes holds the recordings`() {
        fun rules(file: String) = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/xml/$file")).documentElement
        fun Element.children() = (0 until childNodes.length).mapNotNull { childNodes.item(it) as? Element }
        fun Element.check() = assertEquals(listOf(Triple("exclude", "file", "clips")), children().map { Triple(it.tagName, it.getAttribute("domain"), it.getAttribute("path")) }, tagName)
        rules("backup_rules.xml").check()
        rules("data_extraction_rules.xml").children().let { all -> assertEquals(listOf("cloud-backup", "device-transfer", "cross-platform-transfer"), all.map { it.tagName }); all.forEach { it.check() } }
    }
}
