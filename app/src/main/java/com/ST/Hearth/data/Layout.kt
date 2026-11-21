package com.ST.Hearth.data

data class AppEntry(val pkg: String, val label: String, val activity: String)

/**
 * The viewer's home-screen layout: which apps are hidden, which are pinned, and the order.
 * Display order is pinned apps first, then the rest, each group following [order].
 */
data class Layout(
    val hidden: Set<String> = emptySet(),
    val pinned: Set<String> = emptySet(),
    val order: List<String> = emptyList(),
) {
    /** Visible apps in display order. */
    fun display(apps: List<AppEntry>): List<AppEntry> {
        val index = order.withIndex().associate { it.value to it.index }
        return apps.filter { it.pkg !in hidden }.sortedWith(
            compareBy<AppEntry>(
                { if (it.pkg in pinned) 0 else 1 },
                { index[it.pkg] ?: Int.MAX_VALUE },
                { it.label.lowercase() },
            ),
        )
    }

    fun toggleHidden(pkg: String): Layout =
        copy(hidden = if (pkg in hidden) hidden - pkg else hidden + pkg, pinned = pinned - pkg)

    fun togglePinned(pkg: String, apps: List<AppEntry>): Layout {
        val shown = display(apps).map { it.pkg }
        val hiddenTail = apps.map { it.pkg }.filter { it in hidden }
        return if (pkg in pinned) {
            copy(pinned = pinned - pkg, order = shown + hiddenTail)
        } else {
            val pinnedNow = shown.filter { it in pinned }
            copy(
                pinned = pinned + pkg,
                order = pinnedNow + pkg + shown.filter { it !in pinned && it != pkg } + hiddenTail,
            )
        }
    }

    /** Moves [pkg] by [delta] places within its group (pinned or unpinned). */
    fun move(pkg: String, delta: Int, apps: List<AppEntry>): Layout {
        val shown = display(apps).map { it.pkg }
        val isPinned = pkg in pinned
        val group = shown.filter { (it in pinned) == isPinned }.toMutableList()
        val from = group.indexOf(pkg)
        if (from < 0) return this
        val to = (from + delta).coerceIn(0, group.lastIndex)
        if (to == from) return this
        group.add(to, group.removeAt(from))
        val pinnedGroup = if (isPinned) group else shown.filter { it in pinned }
        val otherGroup = if (isPinned) shown.filter { it !in pinned } else group
        val hiddenTail = apps.map { it.pkg }.filter { it in hidden }
        return copy(order = pinnedGroup + otherGroup + hiddenTail)
    }

    /** Drops saved entries for apps that are no longer installed. */
    fun pruned(installed: Set<String>): Layout =
        copy(
            hidden = hidden.intersect(installed),
            pinned = pinned.intersect(installed),
            order = order.filter { it in installed },
        )
}
