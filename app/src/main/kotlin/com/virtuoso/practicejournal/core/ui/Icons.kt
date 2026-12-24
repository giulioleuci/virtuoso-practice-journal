package com.virtuoso.practicejournal.core.ui

import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.virtuoso.practicejournal.core.domain.SubjectType

/** One glyph of [Icons], in the colour of the text around it unless given; silent for a screen reader without a `label`. It does not grow with the text size. */
@Composable
fun Ic(glyph: Char, size: Dp = 16.dp, color: Color = Color.Unspecified, filled: Boolean = false, label: String? = null, modifier: Modifier = Modifier) {
    val side = with(LocalDensity.current) { size.toSp() }
    BasicText(
        "$glyph", modifier.clearAndSetSemantics { if (label != null) contentDescription = label },
        TextStyle(color.takeOrElse { LocalTextStyle.current.color }.takeOrElse { C.foreground }, side, if (filled) FontWeight.Bold else FontWeight.Normal, fontFamily = Fonts.icons, lineHeight = side, platformStyle = PlatformTextStyle(includeFontPadding = false)),
        softWrap = false,
    )
}

/** Glyphs of the icon font built by `scripts/build-icons.py`: Material Symbols, plus a metronome. */
object Icons {
    const val Metronome = '\uF8F0'
    const val AlertCircle = '\uE000'
    const val ArrowDown = '\uE5DB'
    const val ArrowRight = '\uE5C8'
    const val ArrowRightCircle = '\uEAAA'
    const val ArrowUp = '\uE5D8'
    const val ArrowUpDown = '\uE0C3'
    const val AudioLines = '\uE1B8'
    const val BarChart = '\uE26B'
    const val Bookmark = '\uE866'
    const val BookmarkCheck = '\uF457'
    const val BookMarked = '\uF53E'
    const val BookOpen = '\uEA19'
    const val BookPlus = '\uEA20'
    const val CalendarClock = '\uF540'
    const val CalendarDays = '\uEBCC'
    const val CalendarOff = '\uE615'
    const val Check = '\uE5CA'
    const val CheckCircle = '\uE86C'
    const val CheckSquare = '\uE834'
    const val ChevronDown = '\uE313'
    const val ChevronLeft = '\uE408'
    const val ChevronRight = '\uE409'
    const val ChevronUp = '\uE316'
    const val CircleDashed = '\uEF4A'
    const val CircleDotDashed = '\uE39E'
    const val CircleSlash = '\uE033'
    const val ClipboardList = '\uE85D'
    const val Clock = '\uE192'
    const val Copy = '\uE14D'
    const val Backspace = '\uE14A'
    const val Download = '\uE171'
    const val EyeOff = '\uE8F5'
    const val FileDown = '\uF17F'
    const val FileSpreadsheet = '\uE6CF'
    const val FileText = '\uE873'
    const val Flag = '\uE153'
    const val FolderOpen = '\uE2C8'
    const val GraduationCap = '\uE80C'
    const val Heart = '\uE87D'
    const val History = '\uE28E'
    const val Info = '\uE88E'
    const val Layers = '\uE53B'
    const val LineChart = '\uE6E1'
    const val Link = '\uE157'
    const val ListChecks = '\uE6B1'
    const val ListPlus = '\uE03B'
    const val Spinner = '\uE9D0'
    const val MessageCircleQuestion = '\uE94C'
    const val MessageSquareQuote = '\uF18B'
    const val Mic = '\uE029'
    const val MicOff = '\uE02B'
    const val Minus = '\uE15B'
    const val MoreHorizontal = '\uE5D3'
    const val MoreVertical = '\uE5D4'
    const val Music = '\uE3A1'
    const val NotebookPen = '\uE745'
    const val NotebookText = '\uEF42'
    const val Pause = '\uE034'
    const val Pencil = '\uE150'
    const val Piano = '\uE521'
    const val Play = '\uE037'
    const val Plus = '\uE145'
    const val Printer = '\uE555'
    const val RefreshCw = '\uE5D5'
    const val RotateCcw = '\uE042'
    const val Search = '\uE8B6'
    const val SearchX = '\uEA76'
    const val Settings = '\uE8B8'
    const val Shapes = '\uE574'
    const val SlidersHorizontal = '\uE429'
    const val Square = '\uE047'
    const val Star = '\uE838'
    const val Target = '\uE719'
    const val TimerOff = '\uE426'
    const val Trash = '\uE872'
    const val TrendingUp = '\uE8E5'
    const val Unlink = '\uE16F'
    const val Upload = '\uE2C6'
    const val Volume = '\uE050'
    const val VolumeX = '\uE04F'
    const val Close = '\uE14C'
}
val SubjectType.icon get() = if (this == SubjectType.instrument) Icons.Piano else Icons.BookOpen
