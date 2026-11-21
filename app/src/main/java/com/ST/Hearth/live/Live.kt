package com.ST.Hearth.live

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.net.Uri

data class LiveChannel(val id: Long, val inputId: String, val number: String, val name: String)

/** What live TV can do on this device, decided at open time. */
sealed interface LiveMode {
    /** No tuner input exists on this device. */
    data object NoTuner : LiveMode

    /** Hearth can read and tune the tuner's channels itself (Tier A). */
    data class InApp(val channels: List<LiveChannel>) : LiveMode

    /** Channels are not readable here; open the system's live TV app instead (Tier B). */
    data class HandOff(val intent: Intent) : LiveMode

    /** A tuner exists but nothing can show it: no readable channels and no live TV app to hand off to. */
    data object NoChannels : LiveMode
}

/** Picks the next channel index with wraparound; returns -1 for an empty list. */
fun stepChannel(count: Int, current: Int, delta: Int): Int =
    if (count <= 0) -1 else ((current + delta) % count + count) % count

class LiveSource(private val context: Context, private val tunerInputIds: () -> List<String>) {

    fun mode(): LiveMode {
        val tuners = tunerInputIds()
        if (tuners.isEmpty()) return LiveMode.NoTuner
        val channels = readChannels(tuners)
        if (channels.isNotEmpty()) return LiveMode.InApp(channels)
        // An unprivileged app cannot tell "denied" from "empty": the TV provider just hides other apps' channels.
        return handOffIntent()?.let { LiveMode.HandOff(it) } ?: LiveMode.NoChannels
    }

    private fun readChannels(tuners: List<String>): List<LiveChannel> = try {
        context.contentResolver.query(
            TvContract.Channels.CONTENT_URI,
            arrayOf(
                TvContract.Channels._ID,
                TvContract.Channels.COLUMN_INPUT_ID,
                TvContract.Channels.COLUMN_DISPLAY_NUMBER,
                TvContract.Channels.COLUMN_DISPLAY_NAME,
            ),
            null, null, null,
        )?.use { c ->
            buildList {
                while (c.moveToNext()) {
                    val input = c.getString(1) ?: continue
                    if (input in tuners) add(LiveChannel(c.getLong(0), input, c.getString(2).orEmpty(), c.getString(3).orEmpty()))
                }
            }.sortedBy { it.number.toDoubleOrNull() ?: Double.MAX_VALUE }
        }.orEmpty()
    } catch (_: SecurityException) {
        emptyList()
    }

    /** Best-effort launch of the system live TV experience. Candidates are checked in order. */
    fun handOffIntent(): Intent? {
        val pm = context.packageManager
        for (pkg in listOf("com.google.android.tv", "com.android.tv")) {
            (pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg))
                ?.let { return it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        }
        val view = Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (view.resolveActivity(pm) != null) view else null
    }

    fun channelUri(c: LiveChannel): Uri = TvContract.buildChannelUri(c.id)
}
