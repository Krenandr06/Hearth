package com.ST.Hearth

import android.app.Activity
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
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
import com.ST.Hearth.ui.BannerLoader
import com.ST.Hearth.ui.Hero
import com.ST.Hearth.ui.HomeAdapter
import com.ST.Hearth.ui.LogoFit
import com.ST.Hearth.ui.HomeLayoutManager
import com.ST.Hearth.ui.InputRail
import com.ST.Hearth.ui.Item
import com.ST.Hearth.ui.Motion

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
    private lateinit var rail: InputRail
    private lateinit var inputs: InputSource
    private lateinit var backdrops: Array<ImageView>
    private lateinit var heroArea: View
    private lateinit var heroes: Array<ImageView>
    private var heroFront = 0
    private var heroPkg: String? = null
    private lateinit var menu: View
    private lateinit var hint: TextView

    private var watcher: AutoCloseable? = null
    private val main = Handler(Looper.getMainLooper())

    private var installed: List<AppEntry> = emptyList()
    private var arranged = Arranged(emptyList(), emptyList(), emptyList())
    private var policy = FocusPolicy(0, 0)

    /** Tile focused before the viewer went to the rail or the gear, and the rail entry used last. */
    private var lastContent: Slot? = null
    private var lastRail = 0

    /** What should have focus, by identity (package, rail entry or gear) so it survives reorders. */
    private var focusKey: FocusKey = FocusKey.First
    private var movingPkg: String? = null
    private var pendingFocus: Slot? = null
    private var menuPkg: String? = null
    private var settingsOpen = false

    // Select: tap launches, hold opens the menu.
    private var selectDown = false
    private var selectHeld = false
    private val holdSelect = Runnable {
        selectHeld = true
        openMenuForFocused()
    }
    private var lastRepeatMove = 0L
    private var lastMoveStep = 0L

    private var backdropFront = 0
    private var backdropKey: Any? = null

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
        gear.setOnFocusChangeListener { _, has -> if (has) focusKey = FocusKey.Gear }
        rail = InputRail(
            findViewById(R.id.rail),
            onFocused = { i ->
                lastRail = i
                focusKey = FocusKey.Rail(i)
            },
        )
        inputs = InputSource(this) { found ->
            rail.submit(found)
            // The inputs column only takes room when there are inputs; otherwise the grid uses the full width.
            val start = res.getDimensionPixelSize(if (found.isEmpty()) R.dimen.safe_h else R.dimen.content_start)
            if (list.paddingStart != start) {
                list.setPaddingRelative(start, list.paddingTop, list.paddingEnd, list.paddingBottom)
                heroes.forEach { hv -> (hv.tag as? Hero)?.let { placeHero(hv, it) } }
            }
            rebuildPolicy()
        }
        backdrops = arrayOf(findViewById(R.id.backdropA), findViewById(R.id.backdropB))
        heroArea = findViewById(R.id.heroArea)
        heroes = arrayOf(findViewById(R.id.heroA), findViewById(R.id.heroB))
        menu = findViewById(R.id.menu)
        hint = findViewById(R.id.hint)

        adapter = HomeAdapter(loader, shelfHeight, res.getDimensionPixelSize(R.dimen.section_gap), ::onItemFocused)
        layoutManager = HomeLayoutManager(this, COLUMNS, adapter, ::isTopRowPosition, shelfHeight, ::onLayoutCompleted)
        list.layoutManager = layoutManager
        list.adapter = adapter
        list.itemAnimator = null
        list.setItemViewCacheSize(COLUMNS * 2)
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = updateShelfParallax()
        })

        findViewById<View>(R.id.menuMove).setOnClickListener { menuPkg?.let(::startMove); closeMenu() }
        findViewById<View>(R.id.menuTop).setOnClickListener { menuPkg?.let(::toggleTop); closeMenu() }
        findViewById<View>(R.id.menuHide).setOnClickListener { menuPkg?.let(::hide); closeMenu() }
        menu.setOnClickListener { closeMenu() }

        watcher = source.watch { reload(queryApps = true) }
    }

    override fun onStart() {
        super.onStart()
        inputs.start()
    }

    override fun onStop() {
        inputs.stop()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        settingsOpen = false
        reload(queryApps = true)
    }

    override fun onPause() {
        super.onPause()
        cancelSelect()
    }

    override fun onDestroy() {
        watcher?.close()
        loader.shutdown()
        main.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Home pressed while Hearth (or its settings page) was already showing: back to the top.
        // Same test as AOSP Launcher3: we had window focus and weren't just brought to the front.
        val broughtToFront = intent.flags and Intent.FLAG_ACTIVITY_BROUGHT_TO_FRONT != 0
        val alreadyOnHome = hasWindowFocus() && !broughtToFront
        if (intent.hasCategory(Intent.CATEGORY_HOME) && (alreadyOnHome || settingsOpen)) goToTop()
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
        arranged = HomeLayout.arrange(installed, saved)
        // Freeze the first-run (or just-reset) layout, so apps installed later go to the end of the grid.
        if (!saved.initialized && installed.isNotEmpty()) store.save(HomeLayout.snapshot(arranged))
        rebuildPolicy()
        if (movingPkg != null && HomeLayout.sectionOf(arranged, movingPkg!!) == null) endMove()
        if (menuPkg != null && HomeLayout.sectionOf(arranged, menuPkg!!) == null) closeMenu()
        adapter.movingPkg = movingPkg
        adapter.submit(arranged)
        if (!menu.isShown) focus(slotFor(focusKey))
    }

    private fun rebuildPolicy() {
        policy = FocusPolicy(arranged.top.size, arranged.grid.size, rail.size, COLUMNS)
    }

    private fun apply(layout: SavedLayout) {
        store.save(layout)
        reload(queryApps = false)
    }

    private fun slotFor(key: FocusKey): Slot = when (key) {
        FocusKey.First -> policy.first()
        FocusKey.Gear -> Slot(Section.GEAR, 0)
        is FocusKey.Rail -> policy.clamp(Slot(Section.RAIL, key.index))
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
        showBackdrop(item)
    }

    private fun focusedSlot(): Slot? {
        if (gear.isFocused) return Slot(Section.GEAR, 0)
        rail.focusedIndex().takeIf { it >= 0 }?.let { return Slot(Section.RAIL, it) }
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
        if (menu.isShown) return
        val pos = adapter.positionOf(slot)
        val view = list.findViewHolderForAdapterPosition(pos)?.itemView ?: return
        pendingFocus = null
        list.post { view.requestFocus() } // not from inside layout
    }

    private fun goToTop() {
        cancelSelect()
        closeMenu()
        endMove()
        focusKey = FocusKey.First
        focus(policy.first())
        list.smoothScrollToPosition(0)
    }

    // ---- keys ----

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val code = event.keyCode
        if (code == KeyEvent.KEYCODE_BACK) {
            if (event.action == KeyEvent.ACTION_UP) when {
                menu.isShown -> closeMenu()
                movingPkg != null -> endMove()
            }
            return true // never leave Home with Back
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
        val to = policy.next(from, dir, lastContent, lastRail)
        if (to != from) focus(to)
        return true
    }

    private fun handleSelect(event: KeyEvent): Boolean {
        when (event.action) {
            KeyEvent.ACTION_DOWN -> if (event.repeatCount == 0) {
                selectDown = true
                selectHeld = false
                if (movingPkg == null) main.postDelayed(holdSelect, HOLD_MS)
            } else if (event.isLongPress && selectDown && !selectHeld && movingPkg == null) {
                // Some remotes flag the long press themselves; don't wait for our own timer.
                main.removeCallbacks(holdSelect)
                holdSelect.run()
            }
            KeyEvent.ACTION_UP -> {
                val wasHeld = selectHeld
                val wasDown = selectDown
                cancelSelect()
                when {
                    movingPkg != null -> endMove()
                    wasDown && !wasHeld -> activateFocused()
                }
            }
        }
        return true
    }

    private fun cancelSelect() {
        main.removeCallbacks(holdSelect)
        selectDown = false
        selectHeld = false
    }

    private fun activateFocused() {
        if (gear.isFocused) {
            settingsOpen = true
            startActivity(Intent(this, SettingsActivity::class.java))
            return
        }
        rail.input(rail.focusedIndex())?.let { input ->
            if (!inputs.switchTo(input)) {
                val msg = if (input.fake) R.string.input_fake else R.string.input_failed
                Toast.makeText(this, getString(msg, input.name), Toast.LENGTH_SHORT).show()
            }
            return
        }
        val child = list.focusedChild ?: return
        when (val item = adapter.items.getOrNull(list.getChildAdapterPosition(child))) {
            is Item.App -> {
                val frame = child.findViewById<View>(R.id.frame)
                if (!source.launch(item.app, frame)) {
                    Toast.makeText(this, getString(R.string.launch_failed, item.app.label), Toast.LENGTH_SHORT).show()
                    reload(queryApps = true)
                }
            }
            else -> Unit
        }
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

    private fun hide(pkg: String) {
        val slot = (focusKey as? FocusKey.App)?.lastSlot
        focusKey = FocusKey.App("", slot) // keep focus near where the hidden app was
        apply(HomeLayout.hide(arranged, pkg))
    }

    private fun startMove(pkg: String) {
        movingPkg = pkg
        adapter.movingPkg = pkg
        holderFor(pkg)?.setMoving(true)
        hint.text = getString(R.string.moving_hint, installed.firstOrNull { it.pkg == pkg }?.label ?: "")
        hint.visibility = View.VISIBLE
    }

    private fun endMove() {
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

    /** The focused app's logo as background art, cross-faded; trimmed and edge-faded on first focus. */
    private fun showHero(app: AppEntry) {
        if (heroPkg == app.pkg) return
        heroPkg = app.pkg
        loader.loadHero(app) { hero ->
            if (heroPkg != app.pkg) return@loadHero
            val next = heroes[1 - heroFront]
            val prev = heroes[heroFront]
            next.setImageBitmap(hero.bitmap)
            next.tag = hero
            placeHero(next, hero)
            next.animate().cancel()
            prev.animate().cancel()
            next.animate().alpha(1f).setDuration(Motion.BACKDROP_MS).setInterpolator(Motion.EASE).start()
            prev.animate().alpha(0f).setDuration(Motion.BACKDROP_MS).setInterpolator(Motion.EASE).start()
            heroFront = 1 - heroFront
        }
    }

    /**
     * Sizes [view] for [hero]: as large as fits between the top of the screen and the favourites row, across
     * the content width, sitting just above the row and clear of the clock and gear (LogoFit).
     */
    private fun placeHero(view: ImageView, hero: Hero) {
        val root = heroArea
        if (root.width == 0 || corner.width == 0) { root.post { placeHero(view, hero) }; return }
        val res = resources
        val boxL = list.paddingStart.toFloat()
        val boxR = (root.width - res.getDimensionPixelSize(R.dimen.safe_h)).toFloat()
        val boxT = res.getDimensionPixelSize(R.dimen.hero_top_gap).toFloat()
        val boxB = (list.paddingTop + res.getDimensionPixelSize(R.dimen.shelf_height) -
            res.getDimensionPixelSize(R.dimen.hero_bottom_gap)).toFloat()
        val pad = 16 * res.displayMetrics.density
        val avoid = floatArrayOf(corner.left - pad, corner.top - pad, corner.right + pad, corner.bottom + pad)
        val (l, t, w, h) = LogoFit.place(boxL, boxT, boxR, boxB, hero.aspect, avoid, if (hero.icon) 0.6f else 1f).toList()
        val lp = view.layoutParams as android.widget.FrameLayout.LayoutParams
        lp.width = w.toInt()
        lp.height = h.toInt()
        lp.leftMargin = l.toInt()
        lp.topMargin = t.toInt()
        view.layoutParams = lp
    }

    private fun showBackdrop(item: Item) {
        if (item is Item.App) showHero(item.app)
        val art = (item as? Item.App)?.let { loader.cached(it.app.pkg) }
        val key: Any = art ?: (item as? Item.App)?.app?.pkg ?: "settings"
        if (key == backdropKey) return
        backdropKey = key
        val next = backdrops[1 - backdropFront]
        val prev = backdrops[backdropFront]
        when {
            art?.blur != null -> next.setImageBitmap(art.blur)
            art != null -> next.setImageDrawable(ColorDrawable(art.color))
            else -> next.setImageDrawable(ColorDrawable(getColor(R.color.surface)))
        }
        next.animate().cancel()
        prev.animate().cancel()
        next.animate().alpha(1f).setDuration(Motion.BACKDROP_MS).setInterpolator(Motion.EASE).start()
        prev.animate().alpha(0f).setDuration(Motion.BACKDROP_MS).setInterpolator(Motion.EASE).start()
        backdropFront = 1 - backdropFront
        // Banner may still be loading: retry once it is cached.
        if (art == null && item is Item.App) loader.load(item.app) { if (backdropKey == item.app.pkg) { backdropKey = null; showBackdrop(item) } }
    }

    private fun updateShelfParallax() {
        val first = list.findViewHolderForAdapterPosition(0)?.itemView
        val shelfHeight = resources.getDimensionPixelSize(R.dimen.shelf_height)
        val progress = if (first == null) 1f else ((list.paddingTop - first.top).toFloat() / shelfHeight).coerceIn(0f, 1f)
        // The colour stays behind everything (dimming a little); the sharp logo scrolls away with the page.
        shelf.alpha = 1f - 0.45f * progress
        // The logo is background: it drifts up at half the scroll speed and fades out as the grid comes up.
        heroArea.translationY = if (first == null) -shelfHeight / 2f else (first.top - list.paddingTop) / 2f
        heroArea.alpha = (1f - 1.3f * progress).coerceAtLeast(0f)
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
        private const val REPEAT_GAP_MS = 90L
    }
}
