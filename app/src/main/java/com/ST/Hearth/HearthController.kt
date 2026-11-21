package com.ST.Hearth

import android.app.Application
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.ST.Hearth.data.AppEntry
import com.ST.Hearth.data.HearthState
import com.ST.Hearth.data.HearthStore
import com.ST.Hearth.data.Layout
import com.ST.Hearth.home.AppRepository
import com.ST.Hearth.home.AppVisual
import com.ST.Hearth.inputs.HdmiInput
import com.ST.Hearth.inputs.InputsRepository
import com.ST.Hearth.live.LiveMode
import com.ST.Hearth.live.LiveSource
import com.ST.Hearth.live.stepChannel
import com.ST.Hearth.remote.BackResult
import com.ST.Hearth.remote.KeyAction
import com.ST.Hearth.remote.Screen
import com.ST.Hearth.remote.backResult
import com.ST.Hearth.remote.mapKey
import com.ST.Hearth.settings.HearthSettings
import com.ST.Hearth.settings.Look
import com.ST.Hearth.settings.MotionLevel
import com.ST.Hearth.settings.withLook
import com.ST.Hearth.ui.HearthMotion
import com.ST.Hearth.ui.effectiveMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors

enum class Confirm { ResetAll }
enum class SettingsPage { Main, DefaultLauncher }

/** Number of tiles per home row; edit-mode vertical moves jump by this many places. */
const val COLUMNS = 5

/**
 * Holds all of Hearth's state in one place. Created once by the Application, so the (long-lived)
 * launcher process keeps the app list and layout warm.
 */
class HearthController(private val app: Application) {
    val appContext: Application get() = app

    private val store = HearthStore(File(app.filesDir, "hearth.json"))
    private val saver = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())

    var state by mutableStateOf(store.load()); private set
    var apps by mutableStateOf<List<AppEntry>>(emptyList()); private set
    var hdmi by mutableStateOf<List<HdmiInput>>(emptyList()); private set

    var screen by mutableStateOf<Screen>(Screen.Home)
    var editing by mutableStateOf<String?>(null); private set
    var menuOpen by mutableStateOf(false)
    var confirm by mutableStateOf<Confirm?>(null)
    var settingsPage by mutableStateOf(SettingsPage.Main)
    var lastFocus by mutableStateOf<String?>(null)
    var focusAccent by mutableStateOf(Color(0xFFFF8A4C))
    var message by mutableStateOf<String?>(null); private set
    var systemScale by mutableFloatStateOf(1f); private set
    /** Set by the Activity: launches the system's home-role prompt for a result (it must come from an Activity). */
    var requestHomeRole: ((android.content.Intent) -> Unit)? = null
    var resumeTick by mutableIntStateOf(0); private set
    /** Tiles per home row, set by the home screen from the available width. */
    var columns by mutableIntStateOf(COLUMNS)
    var railFocusRequest by mutableIntStateOf(0); private set

    var liveMode by mutableStateOf<LiveMode?>(null); private set
    var liveIndex by mutableIntStateOf(0); private set

    private val repo = AppRepository(app) { list ->
        apps = list
        if (list.isNotEmpty()) {
            val pruned = state.layout.pruned(list.map { it.pkg }.toSet())
            if (pruned != state.layout) update { it.copy(layout = pruned) }
        }
    }
    private val inputs = InputsRepository(app) { hdmi = it }
    private val live = LiveSource(app) { inputs.tunerInputIds() }

    val motion: HearthMotion
        get() = HearthMotion(effectiveMotion(state.settings.motion, systemScale))

    private val scaleObserver = object : ContentObserver(main) {
        override fun onChange(selfChange: Boolean) = readSystemScale()
    }

    fun start() {
        readSystemScale()
        app.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, scaleObserver,
        )
        repo.start()
        inputs.start()
    }

    private fun readSystemScale() {
        systemScale = Settings.Global.getFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    fun visibleApps(): List<AppEntry> = state.layout.display(apps)

    suspend fun visual(app: AppEntry): AppVisual? =
        repo.cached(app.pkg) ?: withContext(Dispatchers.Default) { repo.loadVisual(app) }

    fun cachedVisual(app: AppEntry): AppVisual? = repo.cached(app.pkg)

    // ---- state + persistence -------------------------------------------------------------

    private fun update(f: (HearthState) -> HearthState) {
        state = f(state)
        val snapshot = state
        saver.execute { store.save(snapshot) }
    }

    fun toast(text: String) {
        message = text
        main.removeCallbacksAndMessages(MESSAGE_TOKEN)
        main.postAtTime({ message = null }, MESSAGE_TOKEN, android.os.SystemClock.uptimeMillis() + 2500)
    }

    // ---- navigation ----------------------------------------------------------------------

    fun onResume() {
        resumeTick++
        readSystemScale()
        inputs.start()
        repo.refresh()
    }

    /** Home was pressed (or Hearth was started again): show the resting home screen. */
    fun goHome() {
        screen = Screen.Home
        editing = null
        menuOpen = false
        confirm = null
        settingsPage = SettingsPage.Main
    }

    fun back() {
        when (backResult(screen, editing != null, menuOpen, confirm != null, settingsPage != SettingsPage.Main)) {
            BackResult.CloseConfirm -> confirm = null
            BackResult.CloseMenu -> menuOpen = false
            BackResult.ExitEdit -> editing = null
            BackResult.SettingsMain -> settingsPage = SettingsPage.Main
            BackResult.GoHome -> goHome()
            BackResult.Ignore -> Unit
        }
    }

    fun onKey(keyCode: Int): Boolean {
        val action = mapKey(keyCode, screen, editing != null) ?: return false
        when (action) {
            KeyAction.OpenLive -> openLive()
            KeyAction.OpenGuide -> openGuide()
            KeyAction.FocusRail -> railFocusRequest++
            KeyAction.EnterEdit -> lastFocus?.takeIf { pkg -> apps.any { it.pkg == pkg } }?.let { enterEdit(it) }
            KeyAction.ChannelUp -> stepLive(1)
            KeyAction.ChannelDown -> stepLive(-1)
        }
        return true
    }

    // ---- apps and edit mode --------------------------------------------------------------

    fun launch(entry: AppEntry) {
        if (!repo.launch(entry)) {
            toast("Couldn't open ${entry.label}")
            if (!repo.isInstalled(entry.pkg)) repo.refresh()
        }
    }

    fun enterEdit(pkg: String) {
        editing = pkg
        menuOpen = false
    }

    fun moveEditing(dx: Int, dy: Int) {
        val pkg = editing ?: return
        update { it.copy(layout = it.layout.move(pkg, dx + dy * columns, apps)) }
    }

    fun togglePinnedEditing() {
        val pkg = editing ?: return
        update { it.copy(layout = it.layout.togglePinned(pkg, apps)) }
        menuOpen = false
    }

    fun hideEditing() {
        val pkg = editing ?: return
        update { it.copy(layout = it.layout.toggleHidden(pkg)) }
        editing = null
        menuOpen = false
    }

    fun setHidden(pkg: String, hidden: Boolean) {
        if ((pkg in state.layout.hidden) != hidden) update { it.copy(layout = it.layout.toggleHidden(pkg)) }
    }

    // ---- settings ------------------------------------------------------------------------

    fun setMotion(level: MotionLevel) = update { it.copy(settings = it.settings.copy(motion = level)) }
    fun setAccent(accent: Int) = update { it.copy(settings = it.settings.copy(accent = accent)) }
    fun applyLook(look: Look) = update { it.copy(settings = it.settings.withLook(look)) }
    fun revertSettings() = update { it.copy(settings = HearthSettings()) }
    fun revertLayout() = update { it.copy(layout = Layout()) }
    fun resetAll() = update { it.copy(settings = HearthSettings(), layout = Layout()) }
    fun showHiddenApps() = update { it.copy(layout = it.layout.copy(hidden = emptySet())) }

    // ---- HDMI ----------------------------------------------------------------------------

    fun openInput(input: HdmiInput) {
        screen = Screen.Input(input.id, input.label, input.connected)
    }

    // ---- live TV -------------------------------------------------------------------------

    fun openLive() {
        when (val mode = live.mode()) {
            is LiveMode.HandOff -> {
                if (runCatching { app.startActivity(mode.intent) }.isFailure) {
                    liveMode = LiveMode.NoChannels
                    screen = Screen.Live
                }
            }
            is LiveMode.InApp -> {
                liveMode = mode
                liveIndex = mode.channels.indexOfFirst { it.id == state.lastChannel }.coerceAtLeast(0)
                screen = Screen.Live
            }
            else -> {
                liveMode = mode
                screen = Screen.Live
            }
        }
    }

    fun openGuide() {
        val intent = live.handOffIntent()
        if (intent == null || runCatching { app.startActivity(intent) }.isFailure) toast("Live TV guide isn't available")
    }

    private fun stepLive(delta: Int) {
        val mode = liveMode as? LiveMode.InApp ?: return
        liveIndex = stepChannel(mode.channels.size, liveIndex, delta)
        mode.channels.getOrNull(liveIndex)?.let { c -> update { it.copy(lastChannel = c.id) } }
    }

    fun channelUri(c: com.ST.Hearth.live.LiveChannel) = live.channelUri(c)

    fun handOffLaunch(): Intent? = live.handOffIntent()

    private companion object {
        val MESSAGE_TOKEN = Any()
    }
}
