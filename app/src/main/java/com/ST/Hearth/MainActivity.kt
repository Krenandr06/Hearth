package com.ST.Hearth

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.ST.Hearth.home.HomeScreen
import com.ST.Hearth.inputs.InputScreen
import com.ST.Hearth.live.LiveScreen
import com.ST.Hearth.remote.Screen
import com.ST.Hearth.settings.SettingsScreen
import com.ST.Hearth.ui.LocalMotion

class MainActivity : ComponentActivity() {
    private val controller: HearthController
        get() = (application as HearthApplication).controller

    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        controller.onResume()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        controller.requestHomeRole = { intent -> roleRequest.launch(intent) }
        setContent { HearthRoot(controller) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home pressed (or Hearth started again): show the resting home screen.
        if (Intent.CATEGORY_HOME in (intent.categories ?: emptySet())) controller.goHome()
    }

    override fun onResume() {
        super.onResume()
        controller.onResume()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean =
        controller.onKey(keyCode) || super.onKeyDown(keyCode, event)
}

@Composable
private fun HearthRoot(c: HearthController) {
    BackHandler(enabled = true) { c.back() }
    CompositionLocalProvider(LocalMotion provides c.motion) {
        when (val s = c.screen) {
            Screen.Home -> HomeScreen(c)
            is Screen.Input -> InputScreen(c, s)
            Screen.Live -> LiveScreen(c)
            Screen.Settings -> SettingsScreen(c)
        }
    }
}
