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

    fun reset() = save(SavedLayout.EMPTY)

    private fun list(key: String): List<String> = kv.get(key).orEmpty().split('\n').filter { it.isNotBlank() }

    private companion object {
        const val KEY_TOP = "top"
        const val KEY_ORDER = "order"
        const val KEY_HIDDEN = "hidden"
        const val KEY_INIT = "initialized"
    }
}
