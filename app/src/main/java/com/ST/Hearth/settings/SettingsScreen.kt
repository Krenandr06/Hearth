package com.ST.Hearth.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import android.content.Intent
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import com.ST.Hearth.ui.HearthSurface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.unit.dp
import com.ST.Hearth.Confirm
import com.ST.Hearth.HearthController
import com.ST.Hearth.SettingsPage
import com.ST.Hearth.ui.HearthActionRow
import com.ST.Hearth.ui.HearthBackground
import com.ST.Hearth.ui.HearthOverlay
import com.ST.Hearth.ui.HearthText
import com.ST.Hearth.ui.RequestFocusOnce
import com.ST.Hearth.ui.SafeMargin
import com.ST.Hearth.ui.theme.Accents
import com.ST.Hearth.ui.theme.HearthType
import com.ST.Hearth.ui.theme.TextSecondary

@Composable
fun SettingsScreen(c: HearthController) {
    val s = c.state.settings
    val accent = if (s.accent == SPECTRUM) c.focusAccent else Accents[s.accent].color
    Box(Modifier.fillMaxSize()) {
        HearthBackground(accent = accent, spectrum = s.accent == SPECTRUM)
        Column(
            Modifier
                .fillMaxSize()
                .focusProperties { canFocus = c.confirm == null },
        ) {
            when (c.settingsPage) {
                SettingsPage.Main -> MainPage(c, accent)
                SettingsPage.DefaultLauncher -> LauncherPage(c, accent)
            }
        }
        c.confirm?.let { ConfirmDialog(c, it, accent) }
    }
}

@Composable
private fun MainPage(c: HearthController, accent: androidx.compose.ui.graphics.Color) {
    val s = c.state.settings
    val first = remember { FocusRequester() }
    val look = s.activeLook()
    val launcherOk = remember(c.resumeTick) { DefaultLauncher.isDefaultHome(c.appContext) }
    val hiddenCount = c.state.layout.hidden.count { h -> c.apps.any { it.pkg == h } }
    val blurbs = mapOf("Hearth" to "Full motion, colors that follow you", "Calm" to "Gentle motion, warm ember glow", "Minimal" to "No motion, quiet and still")
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = SafeMargin + 40.dp, vertical = SafeMargin),
        verticalArrangement = Arrangement.spacedBy(36.dp),
    ) {
        HearthText("Settings", style = HearthType.hero)
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            HearthText("Look", style = HearthType.label, color = TextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Looks.forEachIndexed { i, l ->
                    val on = look == l
                    HearthSurface(
                        Modifier.weight(1f).height(150.dp),
                        accent = accent,
                        shape = RoundedCornerShape(24.dp),
                        selected = on,
                        focusRequester = if (i == 0) first else null,
                        onClick = { c.applyLook(l) },
                    ) {
                        Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center) {
                            HearthText(l.name + if (on) "  \u2713" else "", style = HearthType.title)
                            Spacer(Modifier.height(8.dp))
                            HearthText(blurbs[l.name].orEmpty(), style = HearthType.label, color = TextSecondary, maxLines = 2)
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            HearthActionRow("Make Hearth my home screen", accent, detail = if (launcherOk) "On" else "Off") {
                c.settingsPage = SettingsPage.DefaultLauncher
            }
            if (hiddenCount > 0) {
                HearthActionRow("Show hidden apps", accent, detail = "$hiddenCount hidden") { c.showHiddenApps() }
            }
            HearthActionRow("Reset Hearth", accent, detail = "Look and layout") { c.confirm = Confirm.ResetAll }
        }
        Spacer(Modifier.height(24.dp))
    }
    RequestFocusOnce(first, c.settingsPage)
}

@Composable
private fun LauncherPage(c: HearthController, accent: androidx.compose.ui.graphics.Color) {
    val first = remember { FocusRequester() }
    val isDefault = remember(c.resumeTick) { DefaultLauncher.isDefaultHome(c.appContext) }
    val systemPage = remember { DefaultLauncher.systemSettingsIntent(c.appContext) }
    val roleIntent = remember { DefaultLauncher.requestRoleIntent(c.appContext) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = SafeMargin + 40.dp, vertical = SafeMargin), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HearthText("Default launcher", style = HearthType.hero)
        if (isDefault) {
            HearthText("Hearth is your default launcher. Nothing to do.", style = HearthType.body)
        } else {
            HearthText("Hearth is not your default launcher yet.", style = HearthType.body)
            if (roleIntent != null) {
                HearthText("Your TV can switch the home screen for you.", style = HearthType.label, color = TextSecondary)
                HearthActionRow("Make Hearth my home screen", accent, focusRequester = first) {
                    runCatching { c.requestHomeRole!!.invoke(roleIntent) }
                        .onFailure { c.toast("Your TV didn't offer the switch") }
                }
            } else if (systemPage != null) {
                HearthText("This TV has a home app setting. Choose Hearth there.", style = HearthType.label, color = TextSecondary)
                HearthActionRow("Open home app settings", accent, focusRequester = first) {
                    runCatching { c.appContext.startActivity(systemPage) }.onFailure { c.toast("Couldn't open settings") }
                }
            } else {
                HearthText(
                    "This TV has no home app setting. Hearth can't change it by itself; do these steps once from a computer:",
                    style = HearthType.label, color = TextSecondary, maxLines = 3,
                )
                DefaultLauncher.steps.forEachIndexed { i, step ->
                    HearthText("${i + 1}.  $step", style = HearthType.label, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        HearthActionRow("Back to settings", accent, focusRequester = if ((systemPage != null || roleIntent != null) && !isDefault) null else first) {
            c.settingsPage = SettingsPage.Main
        }
    }
    RequestFocusOnce(first, c.resumeTick)
}

@Composable
private fun ConfirmDialog(c: HearthController, what: Confirm, accent: androidx.compose.ui.graphics.Color) {
    val cancel = remember { FocusRequester() }
    HearthOverlay("Reset Hearth?", body = "The look goes back to Hearth, and all apps are shown, unpinned and in default order.") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            HearthActionRow("Cancel", accent, focusRequester = cancel) { c.confirm = null }
            HearthActionRow("Reset", accent) { c.resetAll(); c.confirm = null }
        }
    }
    RequestFocusOnce(cancel, what)
}
