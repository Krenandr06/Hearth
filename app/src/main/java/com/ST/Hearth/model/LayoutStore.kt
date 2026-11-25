package com.ST.Hearth.model

/** Minimal key-value storage, so the store can be tested without Android. */
interface KeyValue {
    fun get(key: String): String?
    fun put(values: Map<String, String?>)
}

/** Persists [SavedLayout] as three newline-separated package lists plus an "initialized" flag. */
class LayoutStore(private val kv: KeyValue) {

    fun load(): SavedLayout {
        if (kv.get(KEY_INIT) != "1") return SavedLayout.EMPTY
        return SavedLayout(
            top = list(KEY_TOP),
            order = list(KEY_ORDER),
            hidden = list(KEY_HIDDEN).toSet(),
            initialized = true,
        )
    }

    fun save(layout: SavedLayout) {
        kv.put(
            mapOf(
                KEY_TOP to layout.top.joinToString("\n"),
                KEY_ORDER to layout.order.joinToString("\n"),
                KEY_HIDDEN to layout.hidden.sorted().joinToString("\n"),
                KEY_INIT to if (layout.initialized) "1" else null,
            ),
        )
    }

    /** A reset also forgets which default-hidden apps were handled, so they start hidden again. */
    fun reset() {
        save(SavedLayout.EMPTY)
        kv.put(mapOf(KEY_DEFAULTS to null))
    }

    /** The default-hidden apps already hidden once ([HomeLayout.hideDefaults]); kept apart from the layout. */
    fun defaultsApplied(): Set<String> = list(KEY_DEFAULTS).toSet()

    fun saveDefaultsApplied(pkgs: Set<String>) = kv.put(mapOf(KEY_DEFAULTS to pkgs.sorted().joinToString("\n")))

    private fun list(key: String): List<String> = kv.get(key).orEmpty().split('\n').filter { it.isNotBlank() }

    private companion object {
        const val KEY_TOP = "top"
        const val KEY_ORDER = "order"
        const val KEY_HIDDEN = "hidden"
        const val KEY_INIT = "initialized"
        const val KEY_DEFAULTS = "defaults_hidden"
    }
}
