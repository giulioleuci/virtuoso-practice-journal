package com.virtuoso.practicejournal.core.ui

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.toRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.virtuoso.practicejournal.R
import com.virtuoso.practicejournal.core.domain.ColorKey
import com.virtuoso.practicejournal.core.domain.Subject
import com.virtuoso.practicejournal.core.domain.SubjectType
import kotlinx.coroutines.launch

/** Virtuoso's "Practice Taccuino" colours (see DESIGN.md). */
object C {
    private fun hsl(h: Int, s: Int, l: Int) = Color.hsl(h.toFloat(), s / 100f, l / 100f)
    val background = hsl(40, 30, 96); val foreground = hsl(25, 25, 18); val card = hsl(38, 28, 94); val popover = hsl(38, 28, 97)
    val primary = hsl(16, 48, 36); val onPrimary = hsl(40, 50, 96); val secondary = hsl(36, 20, 89)
    val muted = hsl(38, 18, 90); val mutedForeground = hsl(28, 18, 33); val accent = hsl(36, 24, 87); val destructive = hsl(0, 60, 45)
    val success = hsl(146, 28, 30); val successSubtle = hsl(130, 20, 90); val warning = hsl(34, 70, 30); val warningSubtle = hsl(40, 65, 88)
    val info = hsl(207, 35, 34); val infoSubtle = hsl(205, 30, 91); val border = hsl(32, 20, 81); val input = hsl(32, 25, 78)

    /** The colours a subject, teacher or collection can take. */
    val key = mapOf(
        ColorKey.terracotta to hsl(16, 62, 38), ColorKey.sage to hsl(146, 28, 30), ColorKey.gold to hsl(38, 62, 32), ColorKey.blue to hsl(207, 35, 34), ColorKey.plum to hsl(320, 25, 42),
        ColorKey.coral to hsl(8, 70, 58), ColorKey.amber to hsl(28, 75, 50), ColorKey.teal to hsl(178, 45, 38), ColorKey.indigo to hsl(235, 40, 50), ColorKey.slate to hsl(215, 20, 45),
    )
    val sage = key.getValue(ColorKey.sage); val gold = key.getValue(ColorKey.gold)
}
/** The order colours are offered in for a subject. */
val COLOR_KEYS = listOf(ColorKey.terracotta, ColorKey.gold, ColorKey.coral, ColorKey.amber, ColorKey.sage, ColorKey.blue, ColorKey.plum, ColorKey.teal, ColorKey.indigo, ColorKey.slate)
/** `#RRGGBB` or `#RGB`; null for anything else. */
fun parseColor(hex: String?): Color? = hex?.removePrefix("#")?.let { if (it.length == 3) it.map { c -> "$c$c" }.joinToString("") else it }?.takeIf { it.length == 6 }?.toLongOrNull(16)?.let { Color(0xFF000000 or it) }
val Subject?.tint: Color get() = parseColor(this?.customColor) ?: C.key.getValue(this?.color ?: (this?.type ?: SubjectType.instrument).color)
fun Color.alpha(opacity: Float) = copy(alpha = opacity)

object Fonts {
    val sans = FontFamily(Font(R.font.atkinson_400), Font(R.font.atkinson_500, FontWeight.Medium), Font(R.font.atkinson_600, FontWeight.SemiBold), Font(R.font.atkinson_700, FontWeight.Bold))
    /** Buttons and fields: the same face, not size-matched to the serif. */
    val control = FontFamily(Font(R.font.atkinsonui_400), Font(R.font.atkinsonui_500, FontWeight.Medium), Font(R.font.atkinsonui_600, FontWeight.SemiBold), Font(R.font.atkinsonui_700, FontWeight.Bold))
    val serif = FontFamily(Font(R.font.cormorant_400), Font(R.font.cormorant_500, FontWeight.Medium), Font(R.font.cormorant_600, FontWeight.SemiBold), Font(R.font.cormorant_400_italic, style = FontStyle.Italic))
    val numeric = FontFamily(Font(R.font.manrope_400), Font(R.font.manrope_600, FontWeight.SemiBold))
    val icons = FontFamily(Font(R.font.icons_400), Font(R.font.icons_700, FontWeight.Bold))
}

/** Text sizes; the looks below are added to them: `T.xs.muted.medium`. */
object T {
    fun of(size: Number, line: Number, family: FontFamily = Fonts.sans, color: Color = Color.Unspecified) = TextStyle(
        color, size.toFloat().sp, fontFamily = family, lineHeight = line.toFloat().sp,
        platformStyle = PlatformTextStyle(includeFontPadding = false), lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    )
    val xs = of(12, 16); val sm = of(14, 20); val base = of(16, 24); val lg = of(18, 28); val xl = of(20, 28); val xl2 = of(24, 32); val xl3 = of(30, 36); val xl4 = of(36, 43); val xl5 = of(48, 48)
    /** Buttons and fields. */
    val control = of(13, 19.5, Fonts.control)
    val tiny = of(10, 10); val caption = of(11, 16)
}
val TextStyle.muted get() = copy(color = C.mutedForeground)
val TextStyle.primary get() = copy(color = C.primary)
val TextStyle.foreground get() = copy(color = C.foreground)
val TextStyle.destructive get() = copy(color = C.destructive)
val TextStyle.success get() = copy(color = C.success)
val TextStyle.warning get() = copy(color = C.warning)
val TextStyle.medium get() = copy(fontWeight = FontWeight.Medium)
val TextStyle.semibold get() = copy(fontWeight = FontWeight.SemiBold)
val TextStyle.italic get() = copy(fontStyle = FontStyle.Italic)
val TextStyle.center get() = copy(textAlign = TextAlign.Center)
/** Headings only. */
val TextStyle.serif get() = copy(fontFamily = Fonts.serif)
/** Every measured value: digits all as wide. */
val TextStyle.num get() = copy(fontFamily = Fonts.numeric, fontFeatureSettings = "tnum")
/** Small group labels, set in capitals by the caller. */
val TextStyle.spaced get() = copy(letterSpacing = 0.05.em)
fun TextStyle.size(size: TextUnit) = copy(fontSize = size)
/** The room for some text: larger when the phone's text is. */
val Dp.grown @Composable get() = this * LocalDensity.current.fontScale

object R4 { val sm = RoundedCornerShape(4.dp); val md = RoundedCornerShape(6.dp); val lg = RoundedCornerShape(10.dp); val full = CircleShape; val field = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp) }

fun Modifier.soft() = dropShadow(R4.lg, Shadow(6.dp, C.foreground.alpha(0.05f), offset = DpOffset(0.dp, 2.dp)))
fun Modifier.raised(shape: Shape = R4.lg) = dropShadow(shape, Shadow(20.dp, C.foreground.alpha(0.12f), spread = (-4).dp, offset = DpOffset(0.dp, 6.dp)))

/** The size of the app's window, also inside its dialogs. */
val LocalWindow = staticCompositionLocalOf { DpSize(412.dp, 915.dp) }
/** Tablets and landscape: the sidebar layout. */
val wide: Boolean @Composable get() = LocalWindow.current.width >= 700.dp
/** A phone on its side. */
val shortLandscape: Boolean @Composable get() = LocalWindow.current.let { it.width > it.height && it.height <= 500.dp }

/** The language the texts are in, for dividing their words: not always the phone's. */
val LocalLocales = staticCompositionLocalOf<LocaleList> { error("No theme") }

/** Pressed controls dim, everywhere. */
private object Dim : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = object : Modifier.Node(), DrawModifierNode {
        private var pressed by mutableStateOf(false)
        override fun onAttach() { coroutineScope.launch { interactionSource.interactions.collect { if (it is PressInteraction.Press) pressed = true else if (it is PressInteraction.Release || it is PressInteraction.Cancel) pressed = false } } }
        override fun ContentDrawScope.draw() {
            if (pressed) drawIntoCanvas { canvas -> canvas.withSaveLayer(size.toRect(), Paint().apply { alpha = 0.8f }) { drawContent() } } else drawContent()
        }
    }
    override fun hashCode() = 1
    override fun equals(other: Any?) = other === this
}

@Composable
fun Theme(content: @Composable () -> Unit) = CompositionLocalProvider(
    LocalLocales provides i18n.lang.locale.let { remember(it) { LocaleList(it) } },
    LocalWindow provides LocalWindowInfo.current.containerDpSize, LocalIndication provides Dim, LocalTextStyle provides T.base.foreground,
    LocalTextSelectionColors provides TextSelectionColors(C.primary, C.primary.alpha(0.3f)), content = content,
)
