package com.ST.Hearth

import android.app.Activity
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.RecyclerView
import com.ST.Hearth.apps.AppSource
import com.ST.Hearth.inputs.InputSource
import com.ST.Hearth.model.AppEntry
import com.ST.Hearth.model.Arranged
import com.ST.Hearth.model.Direction
import com.ST.Hearth.model.FocusPolicy
import com.ST.Hearth.model.HomeLayout
import com.ST.Hearth.model.KeyValue
import com.ST.Hearth.model.LayoutStore
import com.ST.Hearth.model.MovePacing
import com.ST.Hearth.model.SavedLayout
import com.ST.Hearth.model.Section
import com.ST.Hearth.model.Slot
import com.ST.Hearth.settings.SettingsPanel
import com.ST.Hearth.ui.BannerLoader
import com.ST.Hearth.ui.HomeAdapter
import com.ST.Hearth.ui.SceneView
import com.ST.Hearth.ui.HomeLayoutManager
import com.ST.Hearth.inputs.HdmiInput
import com.ST.Hearth.live.LiveItem
import com.ST.Hearth.live.LiveSource
import com.ST.Hearth.ui.CardItem
import com.ST.Hearth.ui.SideColumn
import com.ST.Hearth.ui.Item
import com.ST.Hearth.ui.Motion
import com.ST.Hearth.ui.Press

class MainActivity : Activity() {

    private lateinit var source: AppSource
    private lateinit var store: LayoutStore
    private lateinit var loader: BannerLoader
    private lateinit var adapter: HomeAdapter
    private lateinit var layoutManager: HomeLayoutManager
    private lateinit var list: RecyclerView
    private lateinit var shelf: View
    private lateinit var corner: View
    private lateinit var gear: View
    private lateinit var rail: SideColumn
    private lateinit var liveColumn: SideColumn
    private lateinit var live: LiveSource
    private var hdmi: List<HdmiInput> = emptyList()
    private var liveItems: List<LiveItem> = emptyList()
    private lateinit var inputs: InputSource
    private lateinit var scenes: Array<SceneView>
    private var sceneFront = 0
    private var scenePkg: String? = null
    private lateinit var menu: View
    private lateinit var settings: SettingsPanel
    private lateinit var hint: TextView
    private lateinit var dim: View
    private val goDim = Runnable {
        dim.animate().alpha(DIM_ALPHA).setDuration(DIM_FADE_MS).setInterpolator(Motion.EASE).start()
    }

    private var watcher: AutoCloseable? = null
    private val main = Handler(Looper.getMainLooper())

    private var installed: List<AppEntry> = emptyList()
    private var arranged = Arranged(emptyList(), emptyList(), emptyList())
    private var policy = FocusPolicy(0, 0)

    /** Tile focused before the viewer went to the rail or the gear, and the rail entry used last. */
    private var lastContent: Slot? = null
    private var lastRail = 0
    private var lastLive = 0

    /** What should have focus, by identity (package, rail entry or gear) so it survives reorders. */
    private var focusKey: FocusKey = FocusKey.First
    private var movingPkg: String? = null
    private var moveOrigin: SavedLayout? = null
    private var pendingFocus: Slot? = null
    private var menuPkg: String? = null
    private var appsDirty = false
    private var loadedOnce = false
    /** The saved layout the screen was last built from; the settings page changing it triggers a rebuild. */
    private var lastSaved: SavedLayout? = null
    private var isResumedNow = false
    /** Set when Select starts an app or input; turns into [returningFromApp] when Home comes back. */
    private var leftForApp = false
    private var returningFromApp = false

    // Select: tap launches, hold opens the menu.
    private var selectDown = false
    private var selectHeld = false
    private var pressed: View? = null
    private val holdSelect = Runnable {
        selectHeld = true
        pressed?.let { Press.release(it) }
        pressed = null
        openMenuForFocused()
    }
    private var lastRepeatMove = 0L
    private var lastMoveStep = 0L


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        source = AppSource(this)
        store = LayoutStore(PrefsKeyValue(getSharedPreferences("layout", Context.MODE_PRIVATE)))

        val res = resources
        val shelfHeight = res.getDimensionPixelSize(R.dimen.shelf_height)
        // Banners are decoded for the widest layout (no inputs column), so they stay sharp in both.
        val contentWidth = res.displayMetrics.widthPixels - 2 * res.getDimensionPixelSize(R.dimen.safe_h)
        val tileW = contentWidth / COLUMNS - 2 * res.getDimensionPixelSize(R.dimen.tile_gap)
        loader = BannerLoader(this, tileW, tileW * 9 / 16, (40 * res.displayMetrics.density).toInt())

        list = findViewById(R.id.list)
        shelf = findViewById(R.id.shelf)
        corner = findViewById(R.id.corner)
        gear = findViewById(R.id.gear)
        gear.setOnFocusChangeListener { _, has -> if (has) { focusKey = FocusKey.Gear; settleSides() } }
        rail = SideColumn(findViewById(R.id.rail), R.id.railList, mirror = false) { i ->
            lastRail = i
            focusKey = FocusKey.Rail(i)
            revealSide(0, findViewById(R.id.rail), rail.focusedView())
        }
        liveColumn = SideColumn(findViewById(R.id.live), R.id.liveList, mirror = true) { i ->
            lastLive = i
            focusKey = FocusKey.Live(i)
            revealSide(1, findViewById(R.id.live), liveColumn.focusedView())
        }
        inputs = InputSource(this) { found ->
            hdmi = found
            val connected = getString(R.string.input_connected)
            rail.submit(found.map { CardItem(it.id, it.name, it.device, it.connected,
                listOfNotNull(it.name, it.device, connected.takeIf { _ -> it.connected }).joinToString(", ")) })
            updateSidePadding()
            rebuildPolicy()
        }
        live = LiveSource(this) { items ->
            liveItems = items
            liveColumn.submit(items.map { CardItem(it.key, it.title, it.subtitle) })
            updateSidePadding()
            rebuildPolicy()
        }
        scenes = arrayOf(findViewById(R.id.sceneA), findViewById(R.id.sceneB))
        menu = findViewById(R.id.menu)
        settings = SettingsPanel(this, store, onLayoutChanged = { reload(queryApps = false) }, onClosed = ::onSettingsClosed)
        hint = findViewById(R.id.hint)
        dim = findViewById(R.id.dim)

        adapter = HomeAdapter(loader, shelfHeight, res.getDimensionPixelSize(R.dimen.section_gap), ::onItemFocused)
        layoutManager = HomeLayoutManager(this, COLUMNS, adapter, ::isTopRowPosition, shelfHeight, ::onLayoutCompleted)
        list.layoutManager = layoutManager
        list.adapter = adapter
        // Slide neighbours aside while a tile is moved, hidden or added. No cross-fade on content changes, and no
        // move animation while the page itself is jumping (first fill uses notifyDataSetChanged, which skips it).
        list.itemAnimator = DefaultItemAnimator().apply {
            supportsChangeAnimations = false
            moveDuration = 260
            addDuration = 200
            removeDuration = 160
        }
        list.setItemViewCacheSize(COLUMNS * 2)
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = updateShelfParallax()
        })

        findViewById<View>(R.id.menuMove).setOnClickListener { menuPkg?.let(::startMove); closeMenu() }
        findViewById<View>(R.id.menuTop).setOnClickListener { menuPkg?.let(::toggleTop); closeMenu() }
        findViewById<View>(R.id.menuInfo).setOnClickListener { menuPkg?.let(::appInfo); closeMenu() }
        findViewById<View>(R.id.menuHide).setOnClickListener { menuPkg?.let(::hide); closeMenu() }
        menu.setOnClickListener { closeMenu() }

        watcher = source.watch {
            // While Home is hidden, just note it; the next return rebuilds once instead of on every change.
            if (isResumedNow) reload(queryApps = true) else appsDirty = true
        }
    }

    override fun onStart() {
        super.onStart()
        inputs.start()
        live.refresh() // picks up channels and the order of recently opened ones
    }

    override fun onStop() {
        inputs.stop()
        super.onStop()
    }

    override fun onRestart() {
        super.onRestart()
        returningFromApp = leftForApp
        leftForApp = false
    }

    override fun onResume() {
        super.onResume()
        isResumedNow = true
        hideHint()
        wake()
        // Only rebuild when something changed (the package watcher or the settings page). Re-querying apps and
        // rebinding every tile on each return from an app made the return animation stutter.
        val saved = store.load()
        if (appsDirty || saved != lastSaved || !loadedOnce) {
            appsDirty = false
            loadedOnce = true
            reload(queryApps = true)
        }
        if (returningFromApp) {
            returningFromApp = false
            settleIn()
        }
    }

    // ---- transitions to and from apps (Apple TV style) ----

    /**
     * Back from an app or input: Home settles into place (a gentle zoom down from slightly larger, fading up),
     * and the tile you left from eases back down to its focused size, as if the app shrank back into it.
     */
    private fun settleIn() {
        val parts = listOf(list, findViewById(R.id.rail), findViewById(R.id.live), corner)
        val root = shelf
        for (v in parts) {
            v.animate().cancel()
            v.pivotX = root.width / 2f - v.left
            v.pivotY = root.height * 0.45f - v.top
            v.alpha = 0f
            v.scaleX = SETTLE_SCALE
            v.scaleY = SETTLE_SCALE
            v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(SETTLE_MS).setInterpolator(Motion.EASE).withLayer().start()
        }
        root.scaleX = 1.03f
        root.scaleY = 1.03f
        root.animate().scaleX(1f).scaleY(1f).setDuration(SETTLE_MS + 80).setInterpolator(Motion.EASE).start()
        // After the reload's rebind, start the focused tile a little large and let it settle.
        list.post {
            val frame = list.focusedChild?.findViewById<View>(R.id.frame)
            val card = rail.focusedView() ?: liveColumn.focusedView()
            for (v in listOfNotNull(frame, card)) {
                val target = if (v === card) SideColumn.FOCUS_SCALE else HomeAdapter.FOCUS_SCALE
                v.scaleX = target * POP
                v.scaleY = target * POP
                v.animate().scaleX(target).scaleY(target).setDuration(SETTLE_MS + 120).setInterpolator(Motion.EASE).withLayer().start()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        isResumedNow = false
        main.removeCallbacks(goDim)
        cancelSelect()
    }

    override fun onDestroy() {
        watcher?.close()
        loader.shutdown()
        live.shutdown()
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home pressed while Hearth (or its settings page) was already showing: back to the top.
        // Same test as AOSP Launcher3: we had window focus and weren't just brought to the front.
        val broughtToFront = intent.flags and Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT != 0
        val alreadyOnHome = hasWindowFocus() && !broughtToFront
        if (intent.hasCategory(Intent.CATEGORY_HOME) && alreadyOnHome) goToTop()
    }

    @Deprecated("Deprecated in Java")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        @Suppress("DEPRECATION")
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW && level != ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            loader.trim()
        }
    }

    // ---- data ----

    private fun reload(queryApps: Boolean) {
        if (queryApps) installed = source.load()
        val saved = store.load()
        lastSaved = saved
        arranged = HomeLayout.arrange(installed, saved)
        // Freeze the first-run (or just-reset) layout, so apps installed later go to the end of the grid.
        if (!saved.initialized && installed.isNotEmpty()) {
            val snapshot = HomeLayout.snapshot(arranged)
            store.save(snapshot)
            lastSaved = snapshot
        }
        rebuildPolicy()
        if (movingPkg != null && HomeLayout.sectionOf(arranged, movingPkg!!) == null) endMove()
        if (menuPkg != null && HomeLayout.sectionOf(arranged, menuPkg!!) == null) closeMenu()
        adapter.movingPkg = movingPkg
        adapter.submit(arranged)
        if (!menu.isShown && !settings.isOpen) focus(slotFor(focusKey))
    }

    private fun rebuildPolicy() {
        policy = FocusPolicy(arranged.top.size, arranged.grid.size, rail.size, COLUMNS, liveColumn.size)
    }

    private fun apply(layout: SavedLayout) {
        store.save(layout)
        reload(queryApps = false)
    }

    private fun slotFor(key: FocusKey): Slot = when (key) {
        FocusKey.First -> policy.first()
        FocusKey.Gear -> Slot(Section.GEAR, 0)
        is FocusKey.Rail -> policy.clamp(Slot(Section.RAIL, key.index))
        is FocusKey.Live -> policy.clamp(Slot(Section.LIVE, key.index))
        is FocusKey.App -> {
            val t = arranged.top.indexOfFirst { it.pkg == key.pkg }
            val g = arranged.grid.indexOfFirst { it.pkg == key.pkg }
            when {
                t >= 0 -> Slot(Section.TOP, t)
                g >= 0 -> Slot(Section.GRID, g)
                else -> policy.clamp(key.lastSlot)
            }
        }
    }

    private fun isTopRowPosition(position: Int): Boolean = when (val item = adapter.items.getOrNull(position)) {
        Item.Shelf -> true
        is Item.App -> item.slot.section == Section.TOP
        else -> false
    }

    // ---- focus ----

    private fun onItemFocused(item: Item, view: View) {
        focusKey = when (item) {
            is Item.App -> FocusKey.App(item.app.pkg, item.slot).also { lastContent = item.slot }
            else -> focusKey
        }
        if (item is Item.App) {
            settleSides()
            showScene(item.app)
            driftToward(view)
        }
    }

    private fun focusedSlot(): Slot? {
        if (gear.isFocused) return Slot(Section.GEAR, 0)
        rail.focusedIndex().takeIf { it >= 0 }?.let { return Slot(Section.RAIL, it) }
        liveColumn.focusedIndex().takeIf { it >= 0 }?.let { return Slot(Section.LIVE, it) }
        val child = list.focusedChild ?: return null
        val pos = list.getChildAdapterPosition(child)
        return when (val item = adapter.items.getOrNull(pos)) {
            is Item.App -> item.slot
            else -> null
        }
    }

    private fun focus(slot: Slot) {
        when (slot.section) {
            Section.GEAR -> { pendingFocus = null; gear.requestFocus(); return }
            Section.RAIL -> { pendingFocus = null; rail.focus(slot.index); return }
            Section.LIVE -> { pendingFocus = null; liveColumn.focus(slot.index); return }
            else -> Unit
        }
        val pos = adapter.positionOf(slot)
        if (pos < 0) return
        val holder = if (list.hasPendingAdapterUpdates()) null else list.findViewHolderForAdapterPosition(pos)
        if (holder != null) {
            pendingFocus = null
            holder.itemView.requestFocus()
        } else {
            // Views for the new data don't exist until the next layout pass: focus once it completes.
            pendingFocus = slot
            list.scrollToPosition(pos)
            list.requestLayout()
        }
    }

    private fun onLayoutCompleted() {
        val slot = pendingFocus ?: return
        if (menu.isShown || settings.isOpen) return
        val pos = adapter.positionOf(slot)
        val view = list.findViewHolderForAdapterPosition(pos)?.itemView ?: return
        pendingFocus = null
        list.post { view.requestFocus() } // not from inside layout
    }

    private fun goToTop() {
        cancelSelect()
        settings.close(animate = false)
        closeMenu()
        endMove()
        focusKey = FocusKey.First
        focus(policy.first())
        list.smoothScrollToPosition(0)
    }

    // ---- keys ----

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        wake()
        val code = event.keyCode
        if (code == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_UP) when {
                settings.isOpen -> settings.close()
                menu.isShown -> closeMenu()
                movingPkg != null -> cancelMove()
            }
            return true // never leave Home with Back
        }
        if (settings.isOpen) {
            if (code == KeyEvent.KEYCODE_MENU) return true
            return super.dispatchKeyEvent(event) // normal focus movement and Select inside the panel
        }
        if (menu.isShown) return super.dispatchKeyEvent(event)

        if (code == KeyEvent.KEYCODE_MENU) {
            if (event.action == KeyEvent.ACTION_UP && movingPkg == null) openMenuForFocused()
            return true
        }
        if (isSelect(code)) return handleSelect(event)

        val dir = direction(code) ?: return super.dispatchKeyEvent(event)
        if (event.action != KeyEvent.ACTION_DOWN) return true
        cancelSelect()
        if (event.repeatCount > 0) {
            // Holding a direction: don't outrun the scroll, so focus stops where the key was released.
            val now = SystemClock.uptimeMillis()
            if (list.scrollState != RecyclerView.SCROLL_STATE_IDLE && now - lastRepeatMove < REPEAT_GAP_MS) return true
            lastRepeatMove = now
        }
        val moving = movingPkg
        if (moving != null) {
            // One step per press. Remotes (Sony IR especially) send key repeats even for a short press, and those
            // used to run the tile to the end of its row; a held key now steps at a steady, readable pace.
            val now = SystemClock.uptimeMillis()
            if (!MovePacing.shouldStep(event.repeatCount, event.eventTime - event.downTime, now - lastMoveStep)) return true
            lastMoveStep = now
            moveBy(moving, dir)
            return true
        }
        val from = focusedSlot() ?: run { focus(slotFor(focusKey)); return true }
        val to = policy.next(from, dir, lastContent, lastRail, lastLive)
        if (to != from) focus(to)
        return true
    }

    private fun handleSelect(event: KeyEvent): Boolean {
        when (event.action) {
            KeyEvent.ACTION_DOWN -> if (event.repeatCount == 0) {
                selectDown = true
                selectHeld = false
                pressed = pressTarget()?.also { Press.pressIn(it) }
                if (movingPkg == null) main.postDelayed(holdSelect, HOLD_MS)
            } else if (event.isLongPress && selectDown && !selectHeld && movingPkg == null) {
                // Some remotes flag the long press themselves; don't wait for our own timer.
                main.removeCallbacks(holdSelect)
                holdSelect.run()
            }
            KeyEvent.ACTION_UP -> {
                val wasHeld = selectHeld
                val wasDown = selectDown
                pressed?.let { Press.release(it) }
                pressed = null
                cancelSelect()
                when {
                    movingPkg != null -> endMove()
                    wasDown && !wasHeld -> activateFocused()
                }
            }
        }
        return true
    }

    /** What Select presses in: the focused tile's artwork, side card, or the gear. */
    private fun pressTarget(): View? = when {
        gear.isFocused -> gear
        rail.focusedView() != null -> rail.focusedView()
        liveColumn.focusedView() != null -> liveColumn.focusedView()
        else -> list.focusedChild?.findViewById(R.id.frame)
    }

    /** Any key brings the screen back up and restarts the idle countdown. */
    private fun wake() {
        main.removeCallbacks(goDim)
        if (dim.alpha > 0f) dim.animate().alpha(0f).setDuration(DIM_WAKE_MS).setInterpolator(Motion.EASE).start()
        main.postDelayed(goDim, IDLE_MS)
    }

    private fun showHint(text: String) {
        hint.text = text
        hint.visibility = View.VISIBLE
    }

    private fun hideHint() {
        if (movingPkg == null) hint.visibility = View.GONE
    }

    private fun cancelSelect() {
        main.removeCallbacks(holdSelect)
        selectDown = false
        selectHeld = false
    }

    private fun activateFocused() {
        if (gear.isFocused) {
            openSettings()
            return
        }
        liveItems.getOrNull(liveColumn.focusedIndex())?.let { item ->
            leftForApp = true
            showHint(getString(R.string.switching_to, item.title))
            if (!live.open(item, liveColumn.focusedView())) {
                hideHint()
                leftForApp = false
                Toast.makeText(this, getString(R.string.live_failed, item.title), Toast.LENGTH_SHORT).show()
            }
            return
        }
        hdmi.getOrNull(rail.focusedIndex())?.let { input ->
            leftForApp = true
            showHint(getString(R.string.switching_to, input.name))
            if (!inputs.switchTo(input, rail.focusedView())) {
                hideHint()
                leftForApp = false
                val msg = if (input.fake) R.string.input_fake else R.string.input_failed
                Toast.makeText(this, getString(msg, input.name), Toast.LENGTH_SHORT).show()
            }
            return
        }
        val child = list.focusedChild ?: return
        when (val item = adapter.items.getOrNull(list.getChildAdapterPosition(child))) {
            is Item.App -> {
                val frame = child.findViewById<View>(R.id.frame)
                leftForApp = true
                if (!source.launch(item.app, frame)) {
                    leftForApp = false
                    Toast.makeText(this, getString(R.string.launch_failed, item.app.label), Toast.LENGTH_SHORT).show()
                    reload(queryApps = true)
                }
            }
            else -> Unit
        }
    }

    // ---- settings (an overlay in this window, so opening and closing it is as smooth as the menu) ----

    private fun openSettings() {
        setHomeFocusable(false)
        settings.open(arranged.hidden.map { it.pkg to it.label })
    }

    private fun onSettingsClosed() {
        setHomeFocusable(true)
        focusKey = FocusKey.Gear
        focus(Slot(Section.GEAR, 0))
    }

    /** While an overlay is open, keep focus inside it: tiles, input cards and the gear can't take it. */
    private fun setHomeFocusable(focusable: Boolean) {
        val mode = if (focusable) ViewGroup.FOCUS_AFTER_DESCENDANTS else ViewGroup.FOCUS_BLOCK_DESCENDANTS
        list.descendantFocusability = mode
        rail.setFocusable(focusable)
        liveColumn.setFocusable(focusable)
        gear.isFocusable = focusable
    }

    // ---- menu & editing ----

    private fun openMenuForFocused() {
        val child = list.focusedChild ?: return
        val item = adapter.items.getOrNull(list.getChildAdapterPosition(child)) as? Item.App ?: return
        val pkg = item.app.pkg
        menuPkg = pkg
        findViewById<TextView>(R.id.menuTitle).text = item.app.label
        val top = findViewById<TextView>(R.id.menuTop)
        val inTop = item.slot.section == Section.TOP
        top.setText(if (inTop) R.string.menu_remove_top else R.string.menu_add_top)
        top.visibility = if (inTop || HomeLayout.canAddToTop(arranged, pkg)) View.VISIBLE else View.GONE
        list.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        menu.alpha = 0f
        menu.visibility = View.VISIBLE
        menu.animate().alpha(1f).setDuration(Motion.MENU_MS).setInterpolator(Motion.EASE).start()
        findViewById<View>(R.id.menuMove).requestFocus()
    }

    private fun closeMenu() {
        if (menu.visibility != View.VISIBLE) return
        menu.visibility = View.GONE
        menuPkg = null
        list.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        focus(slotFor(focusKey))
    }

    private fun toggleTop(pkg: String) {
        val inTop = HomeLayout.sectionOf(arranged, pkg) == Section.TOP
        apply(if (inTop) HomeLayout.removeFromTop(arranged, pkg) else HomeLayout.addToTop(arranged, pkg))
    }

    private fun appInfo(pkg: String) {
        val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:$pkg"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { startActivity(intent) } catch (_: Exception) {
            Toast.makeText(this, getString(R.string.info_failed), Toast.LENGTH_SHORT).show()
        }
    }

    private fun hide(pkg: String) {
        val slot = (focusKey as? FocusKey.App)?.lastSlot
        focusKey = FocusKey.App("", slot) // keep focus near where the hidden app was
        apply(HomeLayout.hide(arranged, pkg))
    }

    private fun startMove(pkg: String) {
        moveOrigin = HomeLayout.snapshot(arranged)
        movingPkg = pkg
        adapter.movingPkg = pkg
        holderFor(pkg)?.setMoving(true)
        hint.text = getString(R.string.moving_hint, installed.firstOrNull { it.pkg == pkg }?.label ?: "")
        hint.visibility = View.VISIBLE
    }

    /** Back while moving: put the tile back where it started (the layout before Move began). */
    private fun cancelMove() {
        val origin = moveOrigin
        endMove()
        if (origin != null) apply(origin)
    }

    private fun endMove() {
        moveOrigin = null
        val pkg = movingPkg ?: return
        movingPkg = null
        adapter.movingPkg = null
        holderFor(pkg)?.setMoving(false)
        hint.visibility = View.GONE
    }

    private fun moveBy(pkg: String, dir: Direction) {
        val section = HomeLayout.sectionOf(arranged, pkg) ?: return
        val delta = when (dir) {
            Direction.LEFT -> -1
            Direction.RIGHT -> 1
            Direction.UP -> if (section == Section.GRID) -COLUMNS else 0
            Direction.DOWN -> if (section == Section.GRID) COLUMNS else 0
        }
        if (delta == 0) return
        focusKey = FocusKey.App(pkg, null)
        apply(HomeLayout.move(arranged, pkg, delta))
    }

    private fun holderFor(pkg: String): HomeAdapter.TileHolder? =
        list.findViewHolderForAdapterPosition(adapter.positionOf(pkg)) as? HomeAdapter.TileHolder

    // ---- shelf ----

    /**
     * The focused app's banner as the whole background (SceneView): sharp at the top, dissolving into its own
     * blur behind the rows. Cross-fades between apps.
     */
    private fun showScene(app: AppEntry) {
        if (scenePkg == app.pkg) return
        scenePkg = app.pkg
        // Wait until focus rests: flicking across a row shouldn't decode a scene for every tile passed.
        main.removeCallbacks(pendingScene)
        pendingScene = Runnable { loadScene(app) }
        main.postDelayed(pendingScene, SCENE_SETTLE_MS)
    }

    private var pendingScene = Runnable {}

    private fun loadScene(app: AppEntry) {
        if (scenePkg != app.pkg) return
        loader.loadScene(app) { scene ->
            if (scenePkg != app.pkg) return@loadScene
            val geometry = sceneGeometry() ?: run { scenePkg = null; list.post { showScene(app) }; return@loadScene }
            val next = scenes[1 - sceneFront]
            val prev = scenes[sceneFront]
            next.show(scene, geometry)
            next.animate().cancel()
            prev.animate().cancel()
            next.animate().alpha(1f).setDuration(Motion.BACKDROP_MS).setInterpolator(Motion.EASE).start()
            prev.animate().alpha(0f).setDuration(Motion.BACKDROP_MS).setInterpolator(Motion.EASE).start()
            sceneFront = 1 - sceneFront
        }
    }

    /** The band the logo is centred in (top of screen to the favourites row) and what it must keep clear of. */
    private fun sceneGeometry(): SceneView.Geometry? {
        val view = scenes[0]
        val screenW = shelf.width
        if (view.width == 0 || screenW == 0 || corner.width == 0) return null
        val res = resources
        val pad = 16 * res.displayMetrics.density
        // The scene view overhangs the screen (overscan), so convert screen positions into its coordinates.
        val ox = -view.left.toFloat()
        val oy = -view.top.toFloat()
        return SceneView.Geometry(
            contentL = list.paddingStart + ox,
            contentR = screenW - list.paddingEnd + ox, // symmetric padding, so the logo sits on the screen's centre
            bandTop = res.getDimensionPixelSize(R.dimen.scene_top_gap) + oy,
            bandBottom = list.paddingTop + res.getDimensionPixelSize(R.dimen.shelf_height) -
                res.getDimensionPixelSize(R.dimen.scene_bottom_gap) + oy,
            avoid = floatArrayOf(corner.left - pad + ox, corner.top - pad + oy, corner.right + pad + ox, corner.bottom + pad + oy),
        )
    }

    /**
     * Apps stay centred: when either side column has cards, both sides get the same padding (a column on one
     * side is balanced by space on the other); with no columns the apps use the full width.
     */
    private fun updateSidePadding() {
        val res = resources
        val side = res.getDimensionPixelSize(if (hdmi.isEmpty() && liveItems.isEmpty()) R.dimen.safe_h else R.dimen.content_side)
        if (list.paddingStart != side || list.paddingEnd != side) {
            list.setPaddingRelative(side, list.paddingTop, side, list.paddingBottom)
            relayoutScenes()
        }
    }

    private fun relayoutScenes() {
        val g = sceneGeometry() ?: return
        scenes.forEach { if (it.current != null) it.relayout(g) }
    }

    /** A few pixels of drift toward the focused tile: the background feels like it has depth. */
    private fun driftToward(view: View) {
        val screenW = shelf.width
        if (screenW == 0) return
        val loc = IntArray(2)
        view.getLocationInWindow(loc)
        val centre = loc[0] + view.width / 2f
        val x = ((centre / screenW) - 0.5f) * 2f * resources.getDimension(R.dimen.scene_drift)
        scenes.forEach { it.animate().translationX(x).setDuration(DRIFT_MS).setInterpolator(Motion.EASE).start() }
    }

    // ---- side columns: they scroll with the page; the lower cards sit below the screen until you move down to them ----

    private var pageLift = 0f
    private val sideShift = floatArrayOf(0f, 0f)
    private val sideAnim = arrayOfNulls<android.animation.ValueAnimator>(2)

    private fun applySides() {
        findViewById<View>(R.id.rail).translationY = pageLift + sideShift[0]
        findViewById<View>(R.id.live).translationY = pageLift + sideShift[1]
    }

    private fun setSideShift(which: Int, target: Float) {
        if (sideShift[which] == target && sideAnim[which] == null) return
        sideAnim[which]?.cancel()
        sideAnim[which] = android.animation.ValueAnimator.ofFloat(sideShift[which], target).apply {
            duration = Motion.SCROLL_MS.toLong()
            interpolator = Motion.EASE
            addUpdateListener { sideShift[which] = it.animatedValue as Float; applySides() }
            addListener(object : android.animation.AnimatorListenerAdapter() {
                override fun onAnimationEnd(a: android.animation.Animator) { if (sideAnim[which] === a) sideAnim[which] = null }
            })
            start()
        }
    }

    /** Slides a column up just far enough that the focused card clears the bottom of the screen. */
    private fun revealSide(which: Int, host: View, card: View?) {
        card ?: return
        if (shelf.height == 0) return
        val loc = IntArray(2)
        card.getLocationInWindow(loc)
        // Where the card would sit with no shift of its own: undo the shift and the focus scale around its centre.
        val natural = loc[1] + card.height * (1f + card.scaleY) / 2f - sideShift[which]
        val limit = shelf.height - resources.getDimension(R.dimen.safe_v) * 1.4f
        setSideShift(which, minOf(0f, limit - natural))
    }

    private fun settleSides() {
        setSideShift(0, 0f)
        setSideShift(1, 0f)
    }

    private fun updateShelfParallax() {
        val first = list.findViewHolderForAdapterPosition(0)?.itemView
        val shelfHeight = resources.getDimensionPixelSize(R.dimen.shelf_height)
        val progress = if (first == null) 1f else ((list.paddingTop - first.top).toFloat() / shelfHeight).coerceIn(0f, 1f)
        // The background scrolls with the page, so its sharp top leaves with the shelf and only the blurred colour
        // stays behind the grid; it also dims a little. The layer overhangs the screen, so no edge ever shows.
        val lift = if (first == null) -shelfHeight.toFloat() else (first.top - list.paddingTop).toFloat()
        scenes.forEach { it.translationY = lift }
        pageLift = lift
        applySides()
        shelf.alpha = 1f - 0.4f * progress
        // Clock and gear belong to the shelf: they fade out before grid rows can scroll under them.
        corner.alpha = (1f - 2.5f * progress).coerceAtLeast(0f)
    }

    private fun isSelect(code: Int) = code == KeyEvent.KEYCODE_DPAD_CENTER || code == KeyEvent.KEYCODE_ENTER ||
        code == KeyEvent.KEYCODE_NUMPAD_ENTER || code == KeyEvent.KEYCODE_BUTTON_A

    private fun direction(code: Int): Direction? = when (code) {
        KeyEvent.KEYCODE_DPAD_LEFT -> Direction.LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> Direction.RIGHT
        KeyEvent.KEYCODE_DPAD_UP -> Direction.UP
        KeyEvent.KEYCODE_DPAD_DOWN -> Direction.DOWN
        else -> null
    }

    private sealed class FocusKey {
        object First : FocusKey()
        object Gear : FocusKey()
        data class Rail(val index: Int) : FocusKey()
        data class Live(val index: Int) : FocusKey()
        data class App(val pkg: String, val lastSlot: Slot?) : FocusKey()
    }

    private class PrefsKeyValue(private val prefs: android.content.SharedPreferences) : KeyValue {
        override fun get(key: String): String? = prefs.getString(key, null)
        override fun put(values: Map<String, String?>) {
            val e = prefs.edit()
            values.forEach { (k, v) -> if (v == null) e.remove(k) else e.putString(k, v) }
            e.apply()
        }
    }

    companion object {
        const val COLUMNS = 5
        private const val HOLD_MS = 550L
        private const val DRIFT_MS = 600L
        private const val POP = 1.08f
        private const val POP_MS = 150L
        private const val SETTLE_SCALE = 1.06f
        private const val SETTLE_MS = 420L
        private const val SCENE_SETTLE_MS = 120L
        private const val REPEAT_GAP_MS = 90L
        private const val IDLE_MS = 5 * 60_000L
        private const val DIM_ALPHA = 0.65f
        private const val DIM_FADE_MS = 4000L
        private const val DIM_WAKE_MS = 250L
    }
}
