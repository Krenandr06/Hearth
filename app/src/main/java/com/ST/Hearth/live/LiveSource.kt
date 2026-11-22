package com.ST.Hearth.live

import android.content.ActivityNotFoundException
import android.content.Context
import android.app.ActivityOptions
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import java.util.concurrent.Executors

/** One card in the Live TV column. */
data class LiveItem(
    val key: String,
    val title: String,
    val subtitle: String?,
    val kind: Kind,
    val channelId: Long = -1,
    val inputId: String? = null,
    /** Debug-build stand-in (the emulator has no tuner); never present in release builds. */
    val fake: Boolean = false,
) {
    enum class Kind { TUNER, GUIDE, CHANNEL }
}

/**
 * The Live TV column: the antenna/cable tuner ("Live TV"), the TV's programme guide if it has one, and channels
 * (recently opened from Hearth first) when the TV lets Hearth read its channel list (READ_EPG_DATA). Everything
 * opens in the TV's own TV app. Recents only know what was opened from Hearth: the system's watch history is
 * private to system apps.
 */
class LiveSource(private val context: Context, private val onChange: (List<LiveItem>) -> Unit) {

    private val tvm: TvInputManager? = context.getSystemService(TvInputManager::class.java)
    private val prefs = context.getSharedPreferences("live", Context.MODE_PRIVATE)
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "hearth-live").apply { priority = Thread.NORM_PRIORITY - 1 } }

    /** Reloads in the background (channel queries are a content-provider call) and posts the result. */
    fun refresh() {
        worker.execute {
            val items = try { load() } catch (e: RuntimeException) { Log.w(TAG, "live load failed", e); emptyList() }
            main.post { onChange(items) }
        }
    }

    fun shutdown() = worker.shutdownNow()

    private fun load(): List<LiveItem> {
        val tuner = tuner() ?: return DevLive.items(recents())
        val items = ArrayList<LiveItem>()
        val label = tuner.loadCustomLabel(context)?.toString()?.takeIf { it.isNotBlank() }
            ?: tuner.loadLabel(context)?.toString()
        items += LiveItem("tuner", LIVE_TV, label, LiveItem.Kind.TUNER, inputId = tuner.id)
        if (guideIntent() != null) items += LiveItem("guide", GUIDE, null, LiveItem.Kind.GUIDE)
        val channels = LiveRules.order(channels(tuner.id), recents()).take(MAX_CHANNELS)
        channels.forEach { items += LiveItem("ch${it.id}", it.name.ifBlank { it.number }, it.number.takeIf { n -> it.name.isNotBlank() && n.isNotBlank() }, LiveItem.Kind.CHANNEL, channelId = it.id, inputId = tuner.id) }
        return items
    }

    private fun tuner(): TvInputInfo? = try {
        tvm?.tvInputList.orEmpty().firstOrNull {
            !it.isHidden(context) && (it.type == TvInputInfo.TYPE_TUNER || (it.type == TvInputInfo.TYPE_OTHER && it.id.contains("tuner", true)))
        }
    } catch (_: RuntimeException) { null }

    private fun channels(inputId: String): List<Channel> = try {
        val projection = arrayOf(TvContract.Channels._ID, TvContract.Channels.COLUMN_DISPLAY_NUMBER, TvContract.Channels.COLUMN_DISPLAY_NAME)
        context.contentResolver.query(TvContract.buildChannelsUriForInput(inputId), projection, null, null, null)?.use { c ->
            val out = ArrayList<Channel>()
            while (c.moveToNext()) out += Channel(c.getLong(0), c.getString(1).orEmpty(), c.getString(2).orEmpty())
            out
        }.orEmpty()
    } catch (_: SecurityException) {
        emptyList() // the TV doesn't let Hearth read channels: the column keeps Live TV and Guide
    }

    /** Opens [item] in the TV's own TV app. Returns false when nothing on the device can. */
    fun open(item: LiveItem, from: View? = null): Boolean {
        if (item.kind == LiveItem.Kind.CHANNEL) remember(item.channelId)
        if (item.fake) return DevLive.open(context, item)
        val intents = when (item.kind) {
            LiveItem.Kind.CHANNEL -> listOf(Intent(Intent.ACTION_VIEW, TvContract.buildChannelUri(item.channelId)))
            LiveItem.Kind.GUIDE -> listOfNotNull(guideIntent())
            LiveItem.Kind.TUNER -> listOfNotNull(
                item.inputId?.let { Intent(Intent.ACTION_VIEW, TvContract.buildChannelsUriForInput(it)) },
                context.packageManager.getLeanbackLaunchIntentForPackage(TV_APP),
            )
        }
        for (intent in intents) {
            try {
                context.startActivity(
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    from?.let { ActivityOptions.makeScaleUpAnimation(it, 0, 0, it.width, it.height).toBundle() },
                )
                return true
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
        return false
    }

    private fun guideIntent(): Intent? = GUIDE_APPS.firstNotNullOfOrNull { pkg ->
        context.packageManager.getLeanbackLaunchIntentForPackage(pkg) ?: context.packageManager.getLaunchIntentForPackage(pkg)
    }

    private fun recents(): List<Long> = prefs.getString(KEY_RECENTS, null).orEmpty().split(',').mapNotNull { it.toLongOrNull() }

    private fun remember(id: Long) {
        prefs.edit().putString(KEY_RECENTS, LiveRules.remember(recents(), id).joinToString(",")).apply()
    }

    companion object {
        private const val TAG = "HearthLiveTv"
        private const val KEY_RECENTS = "recent_channels"
        const val MAX_CHANNELS = 4
        const val LIVE_TV = "Live TV"
        const val GUIDE = "Guide"
        /** Sony's TV app, and its programme guide (from the BRAVIA's package list). */
        private const val TV_APP = "com.sony.dtv.tvx"
        private val GUIDE_APPS = listOf("com.sony.dtv.tvxlauncher.programguide")
    }
}
