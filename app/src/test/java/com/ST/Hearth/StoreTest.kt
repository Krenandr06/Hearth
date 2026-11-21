package com.ST.Hearth

import com.ST.Hearth.data.HearthState
import com.ST.Hearth.data.HearthStore
import com.ST.Hearth.data.Layout
import com.ST.Hearth.data.StoreCodec
import com.ST.Hearth.settings.HearthSettings
import com.ST.Hearth.settings.MotionLevel
import com.ST.Hearth.settings.SPECTRUM
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class StoreTest {
    private val sample = HearthState(
        layout = Layout(setOf("h"), setOf("p"), listOf("p", "a")),
        settings = HearthSettings(MotionLevel.Reduced, 2),
        lastChannel = 42,
    )

    @Test fun roundTrip() {
        assertEquals(sample, StoreCodec.decode(StoreCodec.encode(sample)))
    }

    @Test fun corruptFileFallsBackToDefaults() {
        assertEquals(HearthState(), StoreCodec.decode("{not json"))
        assertEquals(HearthState(), StoreCodec.decode(null))
    }

    @Test fun corruptSettingsKeepLayout() {
        val text = """{"version":1,"layout":{"hidden":["h"],"pinned":[],"order":["a"]},"settings":"oops"}"""
        val s = StoreCodec.decode(text)
        assertEquals(setOf("h"), s.layout.hidden)
        assertEquals(HearthSettings(), s.settings)
    }

    @Test fun corruptLayoutKeepsSettings() {
        val text = """{"version":1,"layout":5,"settings":{"motion":"Off","accent":1}}"""
        val s = StoreCodec.decode(text)
        assertEquals(Layout(), s.layout)
        assertEquals(HearthSettings(MotionLevel.Off, 1), s.settings)
    }

    @Test fun unknownValuesFallBack() {
        val s = StoreCodec.decode("""{"layout":{"hidden":[],"pinned":[],"order":[]},"settings":{"motion":"Wild","accent":99}}""")
        assertEquals(HearthSettings(MotionLevel.Full, SPECTRUM), s.settings)
    }

    @Test fun revertingOneSectionLeavesTheOther() {
        val reverted = sample.copy(settings = HearthSettings())
        assertEquals(sample.layout, reverted.layout)
        assertEquals(HearthSettings(), reverted.settings)
        val layoutReverted = sample.copy(layout = Layout())
        assertEquals(sample.settings, layoutReverted.settings)
    }

    @Test fun fileStoreSavesAndLoads() {
        val dir = File.createTempFile("hearth", "").apply { delete(); mkdirs() }
        val store = HearthStore(File(dir, "hearth.json"))
        store.save(sample)
        assertEquals(sample, store.load())
        File(dir, "hearth.json").writeText("garbage")
        assertEquals(HearthState(), store.load())
    }
}
