package com.ST.Hearth.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutTest {

    private fun app(pkg: String, label: String = pkg.substringAfterLast('.')) = AppEntry(pkg, label, "$pkg.Main", true)

    private val netflix = app("com.netflix.ninja", "Netflix")
    private val youtube = app("com.google.android.youtube.tv", "YouTube")
    private val tubi = app("com.tubitv", "Tubi")
    private val pluto = app("tv.pluto.android", "Pluto TV")
    private val crackle = app("com.crackle.androidtv", "Crackle")
    private val spotify = app("com.spotify.tv.android", "Spotify")
    private val prime = app("com.amazon.amazonvideo.livingroom", "Prime Video")
    private val disney = app("com.disney.disneyplus", "Disney+")
    private val hulu = app("com.hulu.livingroomplus", "Hulu")

    private val installed = listOf(tubi, youtube, pluto, netflix, crackle)

    private fun pkgs(list: List<AppEntry>) = list.map { it.pkg }

    @Test
    fun firstRunPutsInstalledDefaultsInTopRowAndRestSortedInGrid() {
        val a = HomeLayout.arrange(installed, SavedLayout.EMPTY)
        assertEquals(listOf(netflix.pkg, youtube.pkg), pkgs(a.top))
        assertEquals(listOf(crackle.pkg, pluto.pkg, tubi.pkg), pkgs(a.grid))
        assertTrue(a.hidden.isEmpty())
    }

    @Test
    fun everyAppAppearsExactlyOnce() {
        val a = HomeLayout.arrange(installed + netflix, SavedLayout.EMPTY)
        val all = pkgs(a.top) + pkgs(a.grid)
        assertEquals(all.toSet().size, all.size)
        assertEquals(installed.map { it.pkg }.toSet(), all.toSet())
    }

    @Test
    fun topRowIsCappedAtFive() {
        val many = listOf(netflix, youtube, prime, disney, hulu, spotify, tubi)
        val a = HomeLayout.arrange(many, SavedLayout.EMPTY)
        assertEquals(HomeLayout.TOP_MAX, a.top.size)
        assertTrue(spotify in a.grid)
        assertFalse(HomeLayout.canAddToTop(a, tubi.pkg))
        assertEquals(HomeLayout.snapshot(a), HomeLayout.addToTop(a, tubi.pkg))
    }

    @Test
    fun addAndRemoveFromTopRow() {
        val a = HomeLayout.arrange(installed, SavedLayout.EMPTY)
        val added = HomeLayout.arrange(installed, HomeLayout.addToTop(a, tubi.pkg))
        assertEquals(listOf(netflix.pkg, youtube.pkg, tubi.pkg), pkgs(added.top))
        assertFalse(tubi in added.grid)

        val removed = HomeLayout.arrange(installed, HomeLayout.removeFromTop(added, netflix.pkg))
        assertEquals(listOf(youtube.pkg, tubi.pkg), pkgs(removed.top))
        assertEquals(netflix, removed.grid.first())
    }

    @Test
    fun hideThenRestoreReturnsAppAtEndOfGrid() {
        val a = HomeLayout.arrange(installed, SavedLayout.EMPTY)
        val hidden = HomeLayout.arrange(installed, HomeLayout.hide(a, crackle.pkg))
        assertFalse(crackle in hidden.grid)
        assertEquals(listOf(crackle), hidden.hidden)

        val restored = HomeLayout.arrange(installed, HomeLayout.unhide(hidden, crackle.pkg))
        assertEquals(crackle, restored.grid.last())
        assertTrue(restored.hidden.isEmpty())
    }

    @Test
    fun hidingATopRowAppRemovesItFromTheTopRow() {
        val a = HomeLayout.arrange(installed, SavedLayout.EMPTY)
        val b = HomeLayout.arrange(installed, HomeLayout.hide(a, netflix.pkg))
        assertEquals(listOf(youtube.pkg), pkgs(b.top))
        assertFalse(netflix in b.grid)
    }

    @Test
    fun moveStaysInsideSectionAndClamps() {
        val a = HomeLayout.arrange(installed, SavedLayout.EMPTY) // grid: crackle, pluto, tubi
        val right = HomeLayout.arrange(installed, HomeLayout.move(a, crackle.pkg, +1))
        assertEquals(listOf(pluto.pkg, crackle.pkg, tubi.pkg), pkgs(right.grid))

        val pastEnd = HomeLayout.arrange(installed, HomeLayout.move(right, tubi.pkg, +5))
        assertEquals(pkgs(right.grid), pkgs(pastEnd.grid))
        assertEquals(pkgs(right.top), pkgs(pastEnd.top))

        val topMove = HomeLayout.arrange(installed, HomeLayout.move(a, youtube.pkg, -1))
        assertEquals(listOf(youtube.pkg, netflix.pkg), pkgs(topMove.top))
        assertEquals(pkgs(a.grid), pkgs(topMove.grid))
    }

    @Test
    fun uninstalledAppsAreDroppedAndOthersKeepOrder() {
        val saved = SavedLayout(
            top = listOf(youtube.pkg, "gone.app"),
            order = listOf(tubi.pkg, "gone.too", pluto.pkg, crackle.pkg),
            hidden = setOf("gone.hidden"),
            initialized = true,
        )
        val a = HomeLayout.arrange(installed, saved)
        assertEquals(listOf(youtube.pkg), pkgs(a.top))
        // netflix is installed but in no saved list -> newcomer at the end
        assertEquals(listOf(tubi.pkg, pluto.pkg, crackle.pkg, netflix.pkg), pkgs(a.grid))
        assertTrue(a.hidden.isEmpty())
        val snap = HomeLayout.snapshot(a)
        assertFalse("gone.app" in snap.top || "gone.too" in snap.order || "gone.hidden" in snap.hidden)
    }

    @Test
    fun newlyInstalledAppGoesToEndOfGrid() {
        val a = HomeLayout.arrange(installed, SavedLayout.EMPTY)
        val b = HomeLayout.arrange(installed + spotify.copy(label = "Aaa first by name"), HomeLayout.snapshot(a))
        assertEquals(spotify.pkg, b.grid.last().pkg)
    }

    @Test
    fun initializedEmptyTopRowStaysEmpty() {
        val a = HomeLayout.arrange(installed, SavedLayout(initialized = true))
        assertTrue(a.top.isEmpty())
        assertEquals(installed.size, a.grid.size)
    }

    @Test
    fun resetReturnsToFirstRunDefaults() {
        val a = HomeLayout.arrange(installed, SavedLayout.EMPTY)
        val custom = HomeLayout.arrange(installed, HomeLayout.hide(HomeLayout.arrange(installed, HomeLayout.move(a, tubi.pkg, -2)), pluto.pkg))
        val reset = HomeLayout.arrange(installed, SavedLayout.EMPTY)
        assertFalse(pkgs(custom.grid) == pkgs(reset.grid))
        assertEquals(pkgs(a.top), pkgs(reset.top))
        assertEquals(pkgs(a.grid), pkgs(reset.grid))
    }

    @Test
    fun appThatComesBackReturnsToItsPlace() {
        val a = HomeLayout.arrange(installed, SavedLayout.EMPTY) // grid: crackle, pluto, tubi
        val saved = HomeLayout.snapshot(a)
        val gone = HomeLayout.arrange(installed - crackle, saved)
        assertEquals(listOf(pluto.pkg, tubi.pkg), pkgs(gone.grid))
        val back = HomeLayout.arrange(installed, saved)
        assertEquals(listOf(crackle.pkg, pluto.pkg, tubi.pkg), pkgs(back.grid))
    }

    @Test
    fun unhideSavedMatchesUnhide() {
        val a = HomeLayout.arrange(installed, SavedLayout.EMPTY)
        val hiddenSaved = HomeLayout.hide(a, crackle.pkg)
        val viaSaved = HomeLayout.arrange(installed, HomeLayout.unhideSaved(hiddenSaved, crackle.pkg))
        val viaArranged = HomeLayout.arrange(installed, HomeLayout.unhide(HomeLayout.arrange(installed, hiddenSaved), crackle.pkg))
        assertEquals(pkgs(viaArranged.grid), pkgs(viaSaved.grid))
        assertEquals(crackle, viaSaved.grid.last())
    }

    @Test
    fun storIsHiddenOnceThenLeftToTheViewer() {
        val stor = app("com.Stor.tv", "Stor")
        val apps = installed + stor
        val saved = HomeLayout.snapshot(HomeLayout.arrange(installed, SavedLayout.EMPTY))

        val (hidden, applied) = HomeLayout.hideDefaults(apps, saved, emptySet())
        assertEquals(setOf(stor.pkg), applied)
        val a = HomeLayout.arrange(apps, hidden)
        assertEquals(listOf(stor), a.hidden)
        assertFalse(stor in a.grid)

        // Shown again from Settings: it stays shown, because it was already handled.
        val shown = HomeLayout.unhide(a, stor.pkg)
        val (again, _) = HomeLayout.hideDefaults(apps, shown, applied)
        assertTrue(stor in HomeLayout.arrange(apps, again).grid)

        // Not installed yet: nothing is marked, so it's hidden when it does arrive.
        assertEquals(emptySet<String>(), HomeLayout.hideDefaults(installed, saved, emptySet()).second)
    }
}
