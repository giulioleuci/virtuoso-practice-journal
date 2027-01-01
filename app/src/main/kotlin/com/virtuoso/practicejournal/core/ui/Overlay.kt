package com.virtuoso.practicejournal.core.ui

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
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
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
import com.virtuoso.practicejournal.core.domain.matchesSearch
import com.virtuoso.practicejournal.core.domain.text
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------- Short messages ----------

/** Everything that would show the messages now, the topmost last: only that one does. */
val LocalToasters = staticCompositionLocalOf<MutableList<Any>> { error("No toasters") }

/** The messages, over the topmost overlay. */
@Composable
fun BoxScope.Toaster() {
    val self = remember { Any() }; val hosts = LocalToasters.current; val feedback = LocalFeedback.current; val reader = LocalAccessibilityManager.current
    DisposableEffect(self) { hosts += self; onDispose { hosts -= self } }
    if (hosts.lastOrNull() !== self) return
    Column(Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(16.dp, 0.dp, 16.dp, if (feedback.lifted) 160.dp else 88.dp), Arrangement.spacedBy(8.dp)) {
        feedback.toasts.toList().forEach { toast -> key(toast) {
            // Whoever needs more time to read or to reach the button has it, as set in the phone.
            LaunchedEffect(toast) { toast.ms?.let { delay(reader?.calculateRecommendedTimeoutMillis(it, containsText = true, containsControls = toast.action != null) ?: it); feedback.dismiss(toast) } }
            Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().floating(C.background, C.border).semantics { liveRegion = LiveRegionMode.Polite }.padding(16.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable { feedback.dismiss(toast) }) {
                    toast.over?.let { Txt(it, T.xs.muted) }
                    Txt(toast.text, T.control.medium)
                }
                if (toast.action != null) Btn(toast.action, size = Size.sm) { toast.onAction(); feedback.dismiss(toast) }
            }
        } }
    }
}

// ---------- Panels over the page ----------

private val dialogWindow @Composable get() = (LocalView.current.parent as? DialogWindowProvider)?.window

/** A window over the page. `solid` fills the screen and closes only with the back button or its own controls; `outside` false keeps a tap beside the panel from closing it. It goes at once with the page it belongs to. */
@Composable
fun Overlay(onClose: () -> Unit, solid: Boolean = false, outside: Boolean = true, content: @Composable BoxScope.() -> Unit) = if (LocalLeaving.current) Unit else Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
    val window = dialogWindow
    val dark = C.dark
    LaunchedEffect(window, dark) { window?.let { it.setDimAmount(0f); WindowCompat.getInsetsController(it, it.decorView).apply { isAppearanceLightStatusBars = solid && !dark; if (solid) isAppearanceLightNavigationBars = !dark } } }
    Box(Modifier.fillMaxSize().background(if (solid) C.background else C.scrim).then(if (solid) Modifier else Modifier.pointerInput(outside) { detectTapGestures { if (outside) onClose() } })) {
        Theme { content(); if (solid) StatusGuard(); Glow(Modifier.matchParentSize()); Toaster() }
    }
}
/** Swallows taps meant for the panel itself. */
private fun Modifier.panel(title: String?) = pointerInput(Unit) { detectTapGestures { } }.semantics { if (title != null) paneTitle = title }

@Composable
fun BoxScope.CloseButton(onClose: () -> Unit) = Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(44.dp).clip(R4.full).graphicsLayer { alpha = 0.7f }.press(t("common.close"), round = true, onClick = onClose), Alignment.Center) { Ic(Icons.Close) }

/** A dialog centred over the page. */
@Composable
fun CenterDialog(title: String, onClose: () -> Unit, description: String? = null, alert: Boolean = false, large: Boolean = false, scrolls: Boolean = true, footer: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) = Overlay(onClose, outside = !alert) {
    val gap = if (wide) 16.dp else 12.dp
    Box(Modifier.align(Alignment.Center).safeDrawingPadding().padding(8.dp, 16.dp).widthIn(max = 512.dp).fillMaxWidth().floating(C.background, C.border).panel(title)) {
        Column((if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(if (wide) 24.dp else 16.dp), Arrangement.spacedBy(gap)) {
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
fun DialogButtons(cancel: String, onCancel: () -> Unit, action: String, look: Look, onAction: () -> Unit) =
    if (wide) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.End)) { Btn(cancel, look = Look.outline, onClick = onCancel); Btn(action, look = look, onClick = onAction) }
    else Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) { Btn(action, null, Modifier.fillMaxWidth(), look, onClick = onAction); Btn(cancel, null, Modifier.fillMaxWidth(), Look.outline, onClick = onCancel) }

/** Asks before an action, a delete unless told otherwise. `onConfirm` answers whether it was done: if not, the dialog stays open to try again. */
@Composable
fun ConfirmDialog(title: String, description: String, onClose: () -> Unit, confirm: String = t("common.delete"), destructive: Boolean = true, content: @Composable ColumnScope.() -> Unit = {}, cancel: String = t("common.cancel"), onConfirm: () -> Boolean) {
    var done by remember { mutableStateOf(false) } // a second tap does nothing more
    CenterDialog(title, onClose, description, alert = true, footer = { DialogButtons(cancel, onClose, confirm, if (destructive) Look.destructive else Look.primary) { if (!done && onConfirm()) { done = true; onClose() } } }, content = content)
}

/** Every way out of a form but saving it goes through what this returns: at once while nothing has `changed`, else after asking. */
@Composable
fun rememberLeave(changed: Boolean, why: String = t("form.discardDesc")): (leave: () -> Unit) -> Unit {
    var leaving by remember { mutableStateOf<(() -> Unit)?>(null) }
    leaving?.let { go -> ConfirmDialog(t("form.discardTitle"), why, { leaving = null }, t("form.discard"), cancel = t("form.keep")) { go(); true } }
    return { go -> if (changed) leaving = go else go() }
}

/**
 * An editor or a list over the page: a drawer from the bottom edge on phones, a dialog on wide screens. `scrolls` false: its content holds a lazy list, which scrolls by itself and ends with [drawerEnd].
 * With `asks`, `onClose` may still say no: the drawer stays where it is, also when dragged, until it is gone from the page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Sheet(title: String, onClose: () -> Unit, description: String? = null, footer: (@Composable ColumnScope.() -> Unit)? = null, tall: Boolean = false, scrolls: Boolean = true, asks: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    if (wide) return CenterDialog(title, onClose, description, large = true, scrolls = scrolls, footer = footer?.let { { Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), content = it) } }) { Column((if (scrolls) Modifier else Modifier.weight(1f, false)).fillMaxWidth(), Arrangement.spacedBy(16.dp), content = content) }
    if (LocalLeaving.current) return
    val close by rememberUpdatedState(onClose); val asking by rememberUpdatedState(asks); val scope = rememberCoroutineScope()
    val state = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded), remember { { to -> (to != SheetValue.Hidden || !asking).also { if (!it) close() } } })
    ModalBottomSheet(
        { close() }, Modifier.statusBarsPadding().padding(top = 16.dp).semantics { paneTitle = title }, state, 760.dp, shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp), containerColor = C.background, contentColor = C.foreground, tonalElevation = 0.dp, scrimColor = C.scrim,
        dragHandle = { Box(Modifier.padding(top = 16.dp).size(100.dp, 8.dp).background(C.muted, R4.full)) }, contentWindowInsets = { WindowInsets.ime }, properties = ModalBottomSheetProperties(isAppearanceLightStatusBars = false, isAppearanceLightNavigationBars = !C.dark),
    ) {
        // Over another dialog Android would dim it once more.
        val window = dialogWindow; LaunchedEffect(window) { window?.setDimAmount(0f) }
        Theme { Box {
            Column {
                Column(Modifier.padding(16.dp, 12.dp, 16.dp, 8.dp), Arrangement.spacedBy(6.dp)) { Heading(title, T.xl2.semibold.serif, Modifier.padding(end = 40.dp)); if (description != null) Txt(description, T.sm.muted) }
                Column(Modifier.weight(1f, fill = tall).then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier).then(if (footer == null && scrolls) Modifier.navigationBarsPadding() else Modifier).padding(16.dp, 0.dp, 16.dp, if (scrolls) 16.dp else 0.dp), Arrangement.spacedBy(16.dp), content = content)
                if (footer != null) Column(Modifier.fillMaxWidth().ruleTop().navigationBarsPadding().padding(16.dp), Arrangement.spacedBy(8.dp), content = footer)
            }
            CloseButton { if (asks) onClose() else scope.launch { state.hide() }.invokeOnCompletion { close() } }
            Glow(Modifier.matchParentSize(), 10.dp, 24.dp) // from the top of the handle
            Toaster()
        } }
    }
}

/** The room under the last row of a list in a [Sheet]; `bare`, with no buttons below, the list goes on behind the phone's bar. */
@Composable
fun drawerEnd(bare: Boolean = true) = PaddingValues(bottom = if (wide) 0.dp else 16.dp + if (bare) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp)

/** Choices too many for a menu, searched by their words. `above`: what stands over the ones found. */
@Composable
fun <V> ChoiceSheet(title: String, options: List<Pair<V, String>>, onClose: () -> Unit, footer: (@Composable ColumnScope.() -> Unit)? = null, above: @Composable (found: List<V>) -> Unit = {}, row: @Composable (V, String) -> Unit) = Sheet(title, onClose, footer = footer, tall = true, scrolls = false) {
    var search by remember { mutableStateOf("") }; val found = options.filter { matchesSearch(search, it.second) }
    Input(search, { search = it }, t("common.search"), placeholder = t("common.search"), search = true)
    if (found.isEmpty()) Txt(t("common.noResults"), T.sm.muted) else above(found.map { it.first })
    LazyColumn(Modifier.fillMaxWidth(), rememberListState(search), drawerEnd(footer == null)) { items(found) { (option, words) -> row(option, words) } }
}
/** More than these are not listed in a menu. */
const val MENU_ROOM = 12

// ---------- Panels against a control ----------

enum class Align { start, end }
private class Beside(val align: Align, val up: Boolean, val gap: Int, val margin: Int, val top: Int, val bottom: Int, val placed: (Int) -> Unit) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val above = anchorBounds.top - top - gap - margin; val below = windowSize.height - bottom - anchorBounds.bottom - gap - margin
        val over = if (up) above >= popupContentSize.height || above > below else below < popupContentSize.height && above > below
        placed(if (over) above else below)
        val height = minOf(popupContentSize.height, if (over) above else below)
        val x = when (align) { Align.start -> anchorBounds.left; Align.end -> anchorBounds.right - popupContentSize.width }
        return IntOffset(x.coerceIn(margin, maxOf(margin, windowSize.width - popupContentSize.width - margin)), if (over) anchorBounds.top - gap - height else anchorBounds.bottom + gap)
    }
}
/** A panel placed against the box that holds it, kept on screen; it scrolls when there is little room. */
@Composable
fun Popover(onClose: () -> Unit, align: Align, up: Boolean = false, width: Dp? = null, pad: Dp = 16.dp, minWidth: Dp = 128.dp, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val window = LocalWindow.current; val density = LocalDensity.current
    var room by remember { mutableStateOf(window.height * 0.7f) }
    val bars = WindowInsets.systemBars
    val place = with(density) { Beside(align, up, 4.dp.roundToPx(), 8.dp.roundToPx(), bars.getTop(density), bars.getBottom(density)) { px -> px.toDp().let { if (it != room && it > 0.dp) room = it } } }
    Popup(place, onClose, PopupProperties(focusable = true)) {
        Column(
            Modifier.floating(C.popover, C.border).semantics { if (title != null) paneTitle = title }.heightIn(max = room)
                .then(if (width != null) Modifier.width(minOf(width, window.width - 32.dp)) else Modifier.widthIn(minWidth, window.width - 16.dp).width(IntrinsicSize.Max))
                .verticalScroll(rememberScrollState()).padding(pad), content = content,
        )
    }
}
/** A line of a menu. `tick`: room for the mark of the `chosen` one. */
@Composable
fun MenuRow(onClick: () -> Unit, modifier: Modifier = Modifier, chosen: Boolean = false, tick: Boolean = false, role: Role = Role.Button, content: @Composable RowScope.() -> Unit) = Row(
    modifier.fillMaxWidth().clip(R4.sm).background(if (chosen) C.accent else Color.Transparent).clickable(role = role, onClick = onClick).semantics { if (tick) selected = chosen }
        .heightIn(min = 48.dp).padding(8.dp, 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
) { if (tick) Box(Modifier.size(16.dp)) { if (chosen) Ic(Icons.Check) }; content() }
@Composable
fun MenuItem(text: String, icon: Char? = null, danger: Boolean = false, onClick: () -> Unit) = MenuRow(onClick) {
    val style = T.of(14, 20, Fonts.control).copy(color = if (danger) C.destructive else C.foreground); icon?.let { Ic(it, color = style.color) }; Txt(text, style)
}
@Composable
fun MenuLabel(text: String) = Txt(text, T.xs.muted, Modifier.padding(8.dp, 6.dp))
@Composable
fun MenuRule() = Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).heightIn(1.dp, 1.dp).background(C.muted))

/** A button that opens a menu under itself; pressing a [MenuItem] closes it through `close`. */
@Composable
fun MenuButton(label: String, icon: Char = Icons.MoreVertical, menu: @Composable ColumnScope.(close: () -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box { IconBtn(icon, label, Modifier.expandable(open) { open = !open }) { open = true }; if (open) Popover({ open = false }, Align.end, pad = 4.dp) { menu { open = false } } }
}
