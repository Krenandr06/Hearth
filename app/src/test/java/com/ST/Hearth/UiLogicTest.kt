package com.ST.Hearth

import android.media.tv.TvInputManager
import android.view.KeyEvent
import androidx.compose.ui.graphics.Color
import com.ST.Hearth.inputs.isActiveState
import com.ST.Hearth.live.stepChannel
import com.ST.Hearth.remote.BackResult
import com.ST.Hearth.remote.KeyAction
import com.ST.Hearth.remote.Screen
import com.ST.Hearth.remote.backResult
import com.ST.Hearth.remote.mapKey
import com.ST.Hearth.settings.HearthSettings
import com.ST.Hearth.settings.Looks
import com.ST.Hearth.settings.MotionLevel
import com.ST.Hearth.settings.SPECTRUM
import com.ST.Hearth.settings.activeLook
import com.ST.Hearth.settings.withLook
import com.ST.Hearth.ui.HearthMotion
import com.ST.Hearth.ui.dominantAccent
import com.ST.Hearth.ui.effectiveMotion
import com.ST.Hearth.ui.theme.BackgroundCeiling
import com.ST.Hearth.ui.theme.TextPrimary
import com.ST.Hearth.ui.theme.TextSecondary
import com.ST.Hearth.ui.theme.contrastRatio
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiLogicTest {
    @Test fun motionIsZeroWhenSystemScaleIsZero() {
        assertEquals(0, HearthMotion(effectiveMotion(MotionLevel.Full, 0f)).ms(300))
    }

    @Test fun motionIsZeroWhenOff() {
        assertEquals(0, HearthMotion(effectiveMotion(MotionLevel.Off, 1f)).ms(300))
    }

    @Test fun reducedIsShorterThanFull() {
        assertTrue(HearthMotion(MotionLevel.Reduced).ms(300) < HearthMotion(MotionLevel.Full).ms(300))
        assertTrue(HearthMotion(MotionLevel.Reduced).drift < HearthMotion(MotionLevel.Full).drift)
    }

    @Test fun systemScaleOverridesFull() {
        assertEquals(MotionLevel.Off, effectiveMotion(MotionLevel.Full, 0f))
        assertEquals(MotionLevel.Reduced, effectiveMotion(MotionLevel.Reduced, 1f))
    }

    @Test fun accentIsStableForKnownPixels() {
        val orange = IntArray(64) { 0xFFFF8000.toInt() }
        val a = dominantAccent(orange)
        assertEquals(a, dominantAccent(orange))
        assertTrue(a.red > a.green && a.green > a.blue)
    }

    @Test fun accentFallsBackForTransparentArt() {
        val fallback = Color(0xFF123456)
        assertEquals(fallback, dominantAccent(IntArray(64), fallback))
    }

    @Test fun textStaysLegibleOnBrightestBackground() {
        assertTrue(contrastRatio(TextPrimary, BackgroundCeiling) >= 4.5f)
        assertTrue(contrastRatio(TextSecondary, BackgroundCeiling) >= 4.5f)
    }

    @Test fun lookMatching() {
        val s = HearthSettings().withLook(Looks[1])
        assertEquals(Looks[1], s.activeLook())
        assertNull(s.copy(motion = MotionLevel.Full).activeLook())
        assertEquals(Looks[0], HearthSettings().activeLook())
        assertEquals(SPECTRUM, HearthSettings().accent)
    }

    @Test fun keysMapPerScreen() {
        assertEquals(KeyAction.OpenLive, mapKey(KeyEvent.KEYCODE_TV, Screen.Home, false))
        assertNull(mapKey(KeyEvent.KEYCODE_TV, Screen.Live, false))
        assertEquals(KeyAction.FocusRail, mapKey(KeyEvent.KEYCODE_TV_INPUT, Screen.Home, false))
        assertEquals(KeyAction.EnterEdit, mapKey(KeyEvent.KEYCODE_MENU, Screen.Home, false))
        assertNull(mapKey(KeyEvent.KEYCODE_MENU, Screen.Home, true))
        assertEquals(KeyAction.OpenGuide, mapKey(KeyEvent.KEYCODE_GUIDE, Screen.Home, false))
        assertEquals(KeyAction.ChannelUp, mapKey(KeyEvent.KEYCODE_CHANNEL_UP, Screen.Live, false))
        assertNull(mapKey(KeyEvent.KEYCODE_CHANNEL_UP, Screen.Home, false))
    }

    @Test fun backUndoesOneLevel() {
        assertEquals(BackResult.CloseConfirm, backResult(Screen.Settings, false, false, true, true))
        assertEquals(BackResult.CloseMenu, backResult(Screen.Home, true, true, false, false))
        assertEquals(BackResult.ExitEdit, backResult(Screen.Home, true, false, false, false))
        assertEquals(BackResult.SettingsMain, backResult(Screen.Settings, false, false, false, true))
        assertEquals(BackResult.GoHome, backResult(Screen.Settings, false, false, false, false))
        assertEquals(BackResult.GoHome, backResult(Screen.Live, false, false, false, false))
        assertEquals(BackResult.GoHome, backResult(Screen.Input("x", "HDMI 1", true), false, false, false, false))
        assertEquals(BackResult.Ignore, backResult(Screen.Home, false, false, false, false))
    }

    @Test fun hdmiStates() {
        assertTrue(isActiveState(TvInputManager.INPUT_STATE_CONNECTED))
        assertTrue(isActiveState(TvInputManager.INPUT_STATE_CONNECTED_STANDBY))
        assertTrue(!isActiveState(TvInputManager.INPUT_STATE_DISCONNECTED))
    }

    @Test fun channelStepWraps() {
        assertEquals(1, stepChannel(3, 0, 1))
        assertEquals(2, stepChannel(3, 0, -1))
        assertEquals(0, stepChannel(3, 2, 1))
        assertEquals(-1, stepChannel(0, 0, 1))
    }
}
