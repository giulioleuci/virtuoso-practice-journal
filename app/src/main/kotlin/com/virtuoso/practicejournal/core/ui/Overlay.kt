package com.virtuoso.practicejournal.core.ui

import android.app.AlertDialog
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.core.view.WindowCompat
import com.virtuoso.practicejournal.data.LibraryException
import kotlinx.coroutines.delay

// ---------- Short messages ----------

/** A short message above the navigation, with an optional action. The last three show, over the topmost overlay. */
class Toast(val text: String, val ms: Long?, val action: String?, val onAction: () -> Unit)
private val toasts = mutableStateListOf<Toast>()
private val hosts = mutableStateListOf<Any>()
/** `ms` null keeps it until it is dismissed. */
fun toast(text: String, ms: Long? = 4000, action: String? = null, onAction: () -> Unit = {}) {
    toasts.removeAll { it.text == text }
    toasts += Toast(text, ms, action, onAction)
    if (toasts.size > 3) toasts.removeAt(0)
}
fun clearToasts() = toasts.clear()

@Composable
fun BoxScope.Toaster() {
    val self = remember { Any() }
    DisposableEffect(self) { hosts += self; onDispose { hosts -= self } }
    if (hosts.lastOrNull() !== self) return
    Column(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(16.dp, 0.dp, 16.dp, 88.dp), Arrangement.spacedBy(8.dp)) {
        toasts.toList().forEach { toast -> key(toast) {
            LaunchedEffect(toast) { toast.ms?.let { delay(it); toasts -= toast } }
            Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().raised().clip(R4.lg).background(C.background).border(1.dp, C.border, R4.lg).semantics { liveRegion = LiveRegionMode.Polite }.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Txt(toast.text, T.control.medium, Modifier.weight(1f).clickable { toasts -= toast })
                if (toast.action != null) Btn(toast.action, size = Size.sm) { toast.onAction(); toasts -= toast }
            }
        } }
    }
}

/** Runs a write; one that fails leaves everything as it was, says so and answers false. */
fun attempt(message: String? = null, write: () -> Unit): Boolean = try { write(); true } catch (e: Exception) { android.util.Log.w("Virtuoso", e); toast(message ?: t((e as? LibraryException)?.message ?: "errors.couldNotSave")); false }
/** Deletes at once and offers to take it back. */
fun <R> undoable(message: String, remove: () -> R, restore: (R) -> Unit) { attempt { val removed = remove(); toast(message, 6000, t("common.undo")) { attempt { restore(removed) } } } }
/** The write of a form that leaves the screen once saved: after a success it does nothing more, so a second tap cannot save twice. */
@Composable
fun rememberSave(): (write: () -> Unit) -> Boolean = remember { var done = false; { write -> !done && attempt(write = write).also { done = it } } }

/** Asks before `action`, in the platform's own dialog. */
fun Context.ask(message: String, action: () -> Unit) { AlertDialog.Builder(this).setTitle("Virtuoso").setMessage(message).setNegativeButton(t("common.cancel"), null).setPositiveButton("OK") { _, _ -> action() }.show() }

// ---------- Panels over the page ----------

/** A window over the page. `solid` fills the screen and closes only with the back button or its own controls; `outside` false keeps a tap beside the panel from closing it. */
@Composable
fun Overlay(onClose: () -> Unit, solid: Boolean = false, outside: Boolean = true, content: @Composable BoxScope.() -> Unit) = Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    LaunchedEffect(window) { window?.let { it.setDimAmount(0f); WindowCompat.getInsetsController(it, it.decorView).isAppearanceLightStatusBars = solid } }
    Box(Modifier.fillMaxSize().background(if (solid) C.background else C.foreground.alpha(0.6f)).then(if (solid) Modifier else Modifier.pointerInput(outside) { detectTapGestures { if (outside) onClose() } })) {
        Theme { content(); Toaster() }
    }
}
/** Swallows taps meant for the panel itself. */
private fun Modifier.panel(title: String?) = pointerInput(Unit) { detectTapGestures { } }.semantics { if (title != null) paneTitle = title }

@Composable
fun BoxScope.CloseButton(onClose: () -> Unit) = Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(44.dp).clip(R4.full).graphicsLayer { alpha = 0.7f }.press(t("common.close"), onClick = onClose), Alignment.Center) { Ic(Icons.Close) }

/** A dialog centred over the page. */
@Composable
fun CenterDialog(title: String, onClose: () -> Unit, description: String? = null, alert: Boolean = false, large: Boolean = false, footer: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit = {}) = Overlay(onClose, outside = !alert) {
    val gap = if (wide) 16.dp else 12.dp
    Box(Modifier.align(Alignment.Center).safeDrawingPadding().padding(8.dp, 16.dp).widthIn(max = 512.dp).fillMaxWidth().raised().clip(R4.lg).background(C.background).border(1.dp, C.border, R4.lg).panel(title)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(if (wide) 24.dp else 16.dp), Arrangement.spacedBy(gap)) {
            Column(if (alert) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().padding(horizontal = 32.dp), Arrangement.spacedBy(6.dp)) {
                Heading(title, (if (large) T.xl2 else T.lg).semibold.serif.center, Modifier.fillMaxWidth())
                if (description != null) Txt(description, T.sm.muted.center, Modifier.fillMaxWidth())
            }
            content()
            footer?.invoke()
        }
        if (!alert) CloseButton(onClose)
    }
}
/** The buttons of a dialog: side by side when there is room, else the main one on top. */
@Composable
fun DialogButtons(cancel: String, onCancel: () -> Unit, action: String, enabled: Boolean = true, look: Look = Look.primary, cancelEnabled: Boolean = true, onAction: () -> Unit) =
    if (wide) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End)) { Btn(cancel, look = Look.outline, enabled = cancelEnabled, onClick = onCancel); Btn(action, look = look, enabled = enabled, onClick = onAction) }
    else Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Btn(action, null, Modifier.fillMaxWidth(), look, enabled = enabled, onClick = onAction); Btn(cancel, null, Modifier.fillMaxWidth(), Look.outline, enabled = cancelEnabled, onClick = onCancel) }

/** Asks before an action, a delete unless told otherwise; one that fails says so and stays open to try again. */
@Composable
fun ConfirmDialog(title: String, description: String, onClose: () -> Unit, confirm: String = t("common.delete"), destructive: Boolean = true, content: @Composable ColumnScope.() -> Unit = {}, onConfirm: () -> Unit) {
    val save = rememberSave()
    CenterDialog(title, onClose, description, alert = true, footer = { DialogButtons(t("common.cancel"), onClose, confirm, look = if (destructive) Look.destructive else Look.primary) { if (save(onConfirm)) onClose() } }, content = content)
}

/** An editor or a list over the page: a drawer from the bottom edge on phones, a dialog on wide screens. */
@Composable
fun Sheet(title: String, onClose: () -> Unit, description: String? = null, footer: (@Composable ColumnScope.() -> Unit)? = null, tall: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    if (wide) return CenterDialog(title, onClose, description, large = true, footer = footer?.let { { Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), content = it) } }) { Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), content = content) }
    val slide = remember { Animatable(1f) }
    LaunchedEffect(Unit) { slide.animateTo(0f, tween(250)) }
    Overlay(onClose) {
        Box(
            Modifier.align(Alignment.BottomCenter).statusBarsPadding().padding(top = 16.dp).graphicsLayer { translationY = slide.value * size.height }.widthIn(max = 760.dp).fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)).background(C.background).ruleTop().panel(title).imePadding(),
        ) {
            Column(if (tall) Modifier.heightIn(min = LocalWindow.current.height * 0.85f) else Modifier) {
                Box(Modifier.align(Alignment.CenterHorizontally).padding(top = 16.dp).size(100.dp, 8.dp).background(C.muted, R4.full))
                Column(Modifier.padding(16.dp, 12.dp, 16.dp, 8.dp), Arrangement.spacedBy(6.dp)) { Heading(title, T.xl2.semibold.serif, Modifier.padding(end = 40.dp)); if (description != null) Txt(description, T.sm.muted) }
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).then(if (footer == null) Modifier.navigationBarsPadding() else Modifier).padding(16.dp, 0.dp, 16.dp, 16.dp), Arrangement.spacedBy(16.dp), content = content)
                if (footer != null) Column(Modifier.fillMaxWidth().ruleTop().navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(8.dp), content = footer)
            }
            CloseButton(onClose)
        }
    }
}

// ---------- Panels against a control ----------

enum class Align { start, center, end }
private class Beside(val align: Align, val up: Boolean, val gap: Int, val margin: Int, val top: Int, val bottom: Int, val placed: (Int) -> Unit) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val above = anchorBounds.top - top - gap - margin; val below = windowSize.height - bottom - anchorBounds.bottom - gap - margin
        val over = if (up) above >= popupContentSize.height || above > below else below < popupContentSize.height && above > below
        placed(if (over) above else below)
        val height = minOf(popupContentSize.height, if (over) above else below)
        val x = when (align) { Align.start -> anchorBounds.left; Align.end -> anchorBounds.right - popupContentSize.width; Align.center -> anchorBounds.center.x - popupContentSize.width / 2 }
        return IntOffset(x.coerceIn(margin, maxOf(margin, windowSize.width - popupContentSize.width - margin)), if (over) anchorBounds.top - gap - height else anchorBounds.bottom + gap)
    }
}
/** A panel placed against the box that holds it, kept on screen; it scrolls when there is little room. */
@Composable
fun Popover(onClose: () -> Unit, align: Align = Align.center, up: Boolean = false, width: Dp? = null, pad: Dp = 16.dp, minWidth: Dp = 128.dp, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val window = LocalWindow.current; val density = LocalDensity.current

    var room by remember { mutableStateOf(window.height * 0.7f) }
    val bars = WindowInsets.systemBars
    val place = with(density) { Beside(align, up, 4.dp.roundToPx(), 8.dp.roundToPx(), bars.getTop(density), bars.getBottom(density)) { px -> px.toDp().let { if (it != room && it > 0.dp) room = it } } }
    Popup(place, onClose, PopupProperties(focusable = true)) {
        Column(
            Modifier.raised().clip(R4.lg).background(C.popover).border(1.dp, C.border, R4.lg).semantics { if (title != null) paneTitle = title }.heightIn(max = room)
                .then(if (width != null) Modifier.width(minOf(width, window.width - 32.dp)) else Modifier.widthIn(minWidth, window.width - 16.dp).width(IntrinsicSize.Max))
                .verticalScroll(rememberScrollState()).padding(pad), content = content,
        )
    }
}
/** A line of a menu. `tick`: room for the mark of the `chosen` one. */
@Composable
fun MenuRow(onClick: () -> Unit, modifier: Modifier = Modifier, chosen: Boolean = false, tick: Boolean = false, role: Role = Role.Button, enabled: Boolean = true, content: @Composable RowScope.() -> Unit) = Row(
    modifier.fillMaxWidth().clip(R4.sm).background(if (chosen) C.accent else Color.Transparent).dimmed(!enabled).clickable(enabled, role = role, onClick = onClick).semantics { if (tick) selected = chosen }
        .heightIn(min = 44.dp).padding(8.dp, 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) { if (tick) Box(Modifier.size(16.dp)) { if (chosen) Ic(Icons.Check) }; content() }
@Composable
fun MenuItem(text: String, icon: Char? = null, danger: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) = MenuRow(onClick, enabled = enabled) {
    val style = T.of(14, 20, Fonts.control).copy(color = if (danger) C.destructive else C.foreground); icon?.let { Ic(it, color = style.color) }; Txt(text, style)
}
@Composable
fun MenuLabel(text: String) = Txt(text, T.xs.muted, Modifier.padding(PaddingValues(8.dp, 6.dp)))
@Composable
fun MenuRule() = Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).heightIn(1.dp, 1.dp).background(C.muted))

/** A button that opens a menu under itself; pressing a [MenuItem] closes it through `close`. */
@Composable
fun MenuButton(label: String, icon: Char = Icons.MoreVertical, modifier: Modifier = Modifier, look: Look = Look.ghost, align: Align = Align.end, menu: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) { IconBtn(icon, label, Modifier.expandable(open) { open = !open }, look) { open = true }; if (open) Popover({ open = false }, align, pad = 4.dp) { menu { open = false } } }
}
