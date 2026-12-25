package com.virtuoso.practicejournal.core.ui

import android.view.KeyEvent
import android.view.Window
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/**
 * A Bluetooth page-turner pedal is a keyboard: Page Down, right and down are `onStep`; Page Up, left, up and Space are `onToggle`.
 * The keys are taken from the window before anything drawn in it, so that no focus is needed, and left alone while something is written.
 */
@Composable
fun PedalKeys(onStep: () -> Unit, onToggle: () -> Unit) {
    if (LocalLeaving.current) return
    val view = LocalView.current; val activity = LocalActivity.current
    val step by rememberUpdatedState(onStep); val toggle by rememberUpdatedState(onToggle)
    DisposableEffect(view) {
        val window = (view.parent as? DialogWindowProvider)?.window ?: activity?.window
        val before = window?.callback
        val mine = before?.let { object : Window.Callback by before {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                val act = when (event.keyCode) {
                    KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN -> step
                    KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_SPACE -> toggle
                    else -> null
                }
                if (act == null || !event.hasNoModifiers() || view.onCheckIsTextEditor()) return before.dispatchKeyEvent(event)
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) act()
                return true
            }
        } }
        if (mine != null) window.callback = mine
        onDispose { if (mine != null && window.callback === mine) window.callback = before }
    }
}
