package com.ST.Hearth.data

import com.ST.Hearth.settings.HearthSettings
import com.ST.Hearth.settings.MotionLevel
import com.ST.Hearth.settings.SPECTRUM
import com.ST.Hearth.settings.sanitizeAccent
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

data class HearthState(
    val layout: Layout = Layout(),
    val settings: HearthSettings = HearthSettings(),
    val lastChannel: Long = -1L,
)

/** Versioned JSON with separate `layout` and `settings` sections. Any unreadable section falls back to defaults. */
object StoreCodec {
    const val VERSION = 1

    fun encode(s: HearthState): String = JSONObject().apply {
        put("version", VERSION)
        put("layout", JSONObject().apply {
            put("hidden", JSONArray(s.layout.hidden.sorted()))
            put("pinned", JSONArray(s.layout.pinned.sorted()))
            put("order", JSONArray(s.layout.order))
        })
        put("settings", JSONObject().apply {
            put("motion", s.settings.motion.name)
            put("accent", s.settings.accent)
        })
        put("lastChannel", s.lastChannel)
    }.toString()

    fun decode(text: String?): HearthState {
        val root = runCatching { JSONObject(text ?: return HearthState()) }.getOrNull() ?: return HearthState()
        val layout = runCatching {
            val l = root.getJSONObject("layout")
            Layout(
                hidden = l.getJSONArray("hidden").strings().toSet(),
                pinned = l.getJSONArray("pinned").strings().toSet(),
                order = l.getJSONArray("order").strings(),
            )
        }.getOrDefault(Layout())
        val settings = runCatching {
            val s = root.getJSONObject("settings")
            HearthSettings(
                motion = MotionLevel.entries.firstOrNull { it.name == s.optString("motion") } ?: MotionLevel.Full,
                accent = sanitizeAccent(s.optInt("accent", SPECTRUM)),
            )
        }.getOrDefault(HearthSettings())
        return HearthState(layout, settings, root.optLong("lastChannel", -1L))
    }

    private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }
}

class HearthStore(private val file: File) {
    fun load(): HearthState = StoreCodec.decode(runCatching { file.readText() }.getOrNull())

    fun save(state: HearthState) {
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(StoreCodec.encode(state))
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }
    }
}
