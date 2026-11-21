package com.ST.Hearth.inputs

import android.content.Context
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.util.Log

/**
 * Read-only check: which tuner inputs exist and how many of their channels Hearth may read. Nothing is tuned,
 * played or stored. Run off the main thread.
 */
object LiveTvProbe {
    private const val TAG = "HearthLiveTv"
    private const val EXAMPLES = 8

    fun run(context: Context): String {
        val out = StringBuilder()
        val tvm = context.getSystemService(TvInputManager::class.java)
        val inputs = try { tvm?.tvInputList.orEmpty() } catch (_: RuntimeException) { emptyList() }
        val tuners = inputs.filter { it.type == TvInputInfo.TYPE_TUNER || (it.type == TvInputInfo.TYPE_OTHER && it.id.contains("tuner", true)) }
        if (tuners.isEmpty()) out.append("No tuner input found.\n")
        for (t in tuners) {
            out.append("Tuner: ").append(t.loadLabel(context)).append("\n  ").append(t.id).append('\n')
            out.append("  ").append(channels(context, TvContract.buildChannelsUriForInput(t.id))).append('\n')
        }
        out.append("\nAll channels Hearth can read (any input): ")
        out.append(channels(context, TvContract.Channels.CONTENT_URI, examples = 0))
        val text = out.toString().trimEnd()
        text.lines().forEach { Log.i(TAG, it) }
        return text
    }

    private fun channels(context: Context, uri: android.net.Uri, examples: Int = EXAMPLES): String {
        val projection = arrayOf(
            TvContract.Channels._ID,
            TvContract.Channels.COLUMN_DISPLAY_NUMBER,
            TvContract.Channels.COLUMN_DISPLAY_NAME,
        )
        return try {
            context.contentResolver.query(uri, projection, null, null, null)?.use { c ->
                val names = ArrayList<String>()
                while (names.size < examples && c.moveToNext()) {
                    names += listOfNotNull(c.getString(1), c.getString(2)).joinToString(" ")
                }
                val count = c.count
                if (count == 0) "0 readable (none scanned, or not allowed to see them)"
                else "$count readable" + if (names.isEmpty()) "" else ": " + names.joinToString(", ")
            } ?: "no answer from the TV channel database"
        } catch (_: SecurityException) {
            "access refused"
        } catch (e: RuntimeException) {
            "failed: ${e.javaClass.simpleName}"
        }
    }
}
