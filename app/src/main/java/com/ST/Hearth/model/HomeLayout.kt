package com.ST.Hearth.model

/** One launchable app, keyed by package (each package appears at most once on the home screen). */
data class AppEntry(val pkg: String, val label: String, val activity: String, val leanback: Boolean)

/** What the viewer has chosen, as stored on the device. Lists hold package names. */
data class SavedLayout(
    val top: List<String> = emptyList(),
    val order: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    /** False until the viewer (or first run) has produced a layout; selects the first-run defaults. */
    val initialized: Boolean = false,
) {
    companion object {
        val EMPTY = SavedLayout()
    }
}

/** The home screen as shown: top row, grid (Settings tile is appended by the UI), and the hidden list. */
data class Arranged(val top: List<AppEntry>, val grid: List<AppEntry>, val hidden: List<AppEntry>)

enum class Section { TOP, GRID, RAIL, GEAR, LIVE }

/** Pure layout rules: installed apps + saved choices -> what the home screen shows, and edits to the choices. */
object HomeLayout {
    const val TOP_MAX = 5

    /** First-run favourites, in order; the first [TOP_MAX] that are installed fill the top row. */
    val DEFAULT_TOP = listOf(
        "com.netflix.ninja",
        "com.google.android.youtube.tv",
        "com.amazon.amazonvideo.livingroom",
        "com.disney.disneyplus",
        "com.hulu.livingroomplus",
        "com.spotify.tv.android",
        "com.apple.atve.androidtv.appletv",
        "com.wbd.stream",
        "com.peacocktv.peacockandroid",
    )

    /**
     * Apps that start hidden: the viewer can show them from Settings, and that choice sticks (they're hidden once,
     * when first seen; a layout reset hides them again). Stor's TV app is opened from elsewhere, not Home.
     */
    val DEFAULT_HIDDEN = setOf("com.Stor.tv")

    /**
     * [saved] with each default-hidden app hidden the first time it is installed; [applied] are the ones already
     * handled (and so maybe shown again by the viewer since). Returns the layout and the new applied set.
     */
    fun hideDefaults(installed: List<AppEntry>, saved: SavedLayout, applied: Set<String>): Pair<SavedLayout, Set<String>> {
        val fresh = installed.map { it.pkg }.filter { it in DEFAULT_HIDDEN && it !in applied }
        if (fresh.isEmpty()) return saved to applied
        return saved.copy(top = saved.top - fresh.toSet(), order = saved.order - fresh.toSet(), hidden = saved.hidden + fresh) to (applied + fresh)
    }

    fun arrange(installed: List<AppEntry>, saved: SavedLayout): Arranged {
        val sorted = installed.distinctBy { it.pkg }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        val byPkg = sorted.associateBy { it.pkg }
        val hidden = sorted.filter { it.pkg in saved.hidden }
        val visible = sorted.filter { it.pkg !in saved.hidden }

        val topPkgs = if (saved.initialized) saved.top else DEFAULT_TOP
        val top = topPkgs.asSequence().distinct().filter { it !in saved.hidden }.mapNotNull { byPkg[it] }.take(TOP_MAX).toList()
        val topSet = top.map { it.pkg }.toSet()

        val ordered = saved.order.asSequence().distinct()
            .filter { it !in topSet && it !in saved.hidden }.mapNotNull { byPkg[it] }.toList()
        val orderedSet = ordered.map { it.pkg }.toSet()
        val newcomers = visible.filter { it.pkg !in topSet && it.pkg !in orderedSet }
        return Arranged(top, ordered + newcomers, hidden)
    }

    /** Freezes what is shown into a saved layout, dropping anything no longer installed. */
    fun snapshot(arranged: Arranged): SavedLayout = SavedLayout(
        top = arranged.top.map { it.pkg },
        order = arranged.grid.map { it.pkg },
        hidden = arranged.hidden.map { it.pkg }.toSet(),
        initialized = true,
    )

    fun canAddToTop(arranged: Arranged, pkg: String): Boolean =
        arranged.top.size < TOP_MAX && arranged.grid.any { it.pkg == pkg }

    fun addToTop(arranged: Arranged, pkg: String): SavedLayout {
        val s = snapshot(arranged)
        if (!canAddToTop(arranged, pkg)) return s
        return s.copy(top = s.top + pkg, order = s.order - pkg)
    }

    fun removeFromTop(arranged: Arranged, pkg: String): SavedLayout {
        val s = snapshot(arranged)
        if (pkg !in s.top) return s
        return s.copy(top = s.top - pkg, order = listOf(pkg) + s.order)
    }

    fun hide(arranged: Arranged, pkg: String): SavedLayout {
        val s = snapshot(arranged)
        return s.copy(top = s.top - pkg, order = s.order - pkg, hidden = s.hidden + pkg)
    }

    /** Shows a hidden app again; it is not in any list, so [arrange] appends it to the end of the grid. */
    fun unhide(arranged: Arranged, pkg: String): SavedLayout {
        val s = snapshot(arranged)
        return s.copy(hidden = s.hidden - pkg, order = s.order - pkg)
    }

    /** [unhide] working on the saved layout alone (the settings page has no installed-app list). */
    fun unhideSaved(saved: SavedLayout, pkg: String): SavedLayout =
        saved.copy(hidden = saved.hidden - pkg, order = saved.order - pkg)

    /** Moves [pkg] by [delta] positions inside its own section, clamped to the section's ends. */
    fun move(arranged: Arranged, pkg: String, delta: Int): SavedLayout {
        val s = snapshot(arranged)
        return when (pkg) {
            in s.top -> s.copy(top = shift(s.top, pkg, delta))
            in s.order -> s.copy(order = shift(s.order, pkg, delta))
            else -> s
        }
    }

    fun sectionOf(arranged: Arranged, pkg: String): Section? = when {
        arranged.top.any { it.pkg == pkg } -> Section.TOP
        arranged.grid.any { it.pkg == pkg } -> Section.GRID
        else -> null
    }

    private fun shift(list: List<String>, pkg: String, delta: Int): List<String> {
        val from = list.indexOf(pkg)
        val to = (from + delta).coerceIn(0, list.lastIndex)
        if (from < 0 || from == to) return list
        return list.toMutableList().apply { removeAt(from); add(to, pkg) }
    }
}
