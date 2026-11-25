package com.ST.Hearth.model

import org.junit.Assert.assertEquals
import org.junit.Test

class LayoutStoreTest {

    private class MapKv : KeyValue {
        val map = HashMap<String, String>()
        override fun get(key: String) = map[key]
        override fun put(values: Map<String, String?>) {
            values.forEach { (k, v) -> if (v == null) map.remove(k) else map[k] = v }
        }
    }

    @Test
    fun emptyStoreLoadsEmptyLayout() {
        assertEquals(SavedLayout.EMPTY, LayoutStore(MapKv()).load())
    }

    @Test
    fun roundTrip() {
        val kv = MapKv()
        val layout = SavedLayout(listOf("a", "b"), listOf("c"), setOf("z", "y"), initialized = true)
        LayoutStore(kv).save(layout)
        assertEquals(layout, LayoutStore(kv).load())
    }

    @Test
    fun emptyListsRoundTrip() {
        val kv = MapKv()
        val layout = SavedLayout(initialized = true)
        LayoutStore(kv).save(layout)
        assertEquals(layout, LayoutStore(kv).load())
    }

    @Test
    fun resetForgetsEverything() {
        val kv = MapKv()
        val store = LayoutStore(kv)
        store.save(SavedLayout(listOf("a"), listOf("b"), setOf("c"), initialized = true))
        store.reset()
        assertEquals(SavedLayout.EMPTY, store.load())
    }

    @Test
    fun defaultsAppliedSurviveSavesAndResetClearsThem() {
        val kv = MapKv()
        val store = LayoutStore(kv)
        store.saveDefaultsApplied(setOf("com.Stor.tv"))
        store.save(SavedLayout(listOf("a"), emptyList(), setOf("com.Stor.tv"), initialized = true))
        assertEquals(setOf("com.Stor.tv"), store.defaultsApplied())
        store.reset()
        assertEquals(emptySet<String>(), store.defaultsApplied())
    }
}
