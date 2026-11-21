package com.ST.Hearth.remote

import android.view.KeyEvent

sealed interface Screen {
    data object Home : Screen
    data class Input(val id: String, val label: String, val connected: Boolean) : Screen
    data object Live : Screen
    data object Settings : Screen
}

enum class KeyAction { OpenLive, FocusRail, OpenGuide, EnterEdit, ChannelUp, ChannelDown }

/** Maps the stock remote's special keys to launcher actions for the current screen. */
fun mapKey(keyCode: Int, screen: Screen, editing: Boolean): KeyAction? = when (keyCode) {
    KeyEvent.KEYCODE_TV -> if (screen !is Screen.Live) KeyAction.OpenLive else null
    KeyEvent.KEYCODE_TV_INPUT -> if (screen is Screen.Home && !editing) KeyAction.FocusRail else null
    KeyEvent.KEYCODE_GUIDE -> KeyAction.OpenGuide
    KeyEvent.KEYCODE_MENU -> if (screen is Screen.Home && !editing) KeyAction.EnterEdit else null
    KeyEvent.KEYCODE_CHANNEL_UP -> if (screen is Screen.Live) KeyAction.ChannelUp else null
    KeyEvent.KEYCODE_CHANNEL_DOWN -> if (screen is Screen.Live) KeyAction.ChannelDown else null
    else -> null
}

enum class BackResult { CloseConfirm, CloseMenu, ExitEdit, SettingsMain, GoHome, Ignore }

/** Back undoes one level; on a resting Home screen it does nothing (Hearth never exits). */
fun backResult(
    screen: Screen,
    editing: Boolean,
    menuOpen: Boolean,
    confirmOpen: Boolean,
    settingsSubpage: Boolean,
): BackResult = when {
    confirmOpen -> BackResult.CloseConfirm
    menuOpen -> BackResult.CloseMenu
    editing -> BackResult.ExitEdit
    screen is Screen.Settings && settingsSubpage -> BackResult.SettingsMain
    screen !is Screen.Home -> BackResult.GoHome
    else -> BackResult.Ignore
}
