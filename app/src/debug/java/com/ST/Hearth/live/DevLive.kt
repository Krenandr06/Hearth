package com.ST.Hearth.live

import android.content.Context
import android.content.Intent
import com.ST.Hearth.inputs.DevInputActivity

/** Debug builds only: stand-in tuner, guide and channels when the device has no tuner (the emulator). */
object DevLive {
    private val channels = listOf(
        Channel(102, "2.1", "KCBS"),
        Channel(104, "4.1", "KNBC"),
        Channel(107, "7.1", "KABC"),
        Channel(111, "11.1", "KTTV"),
        Channel(113, "13.1", "KCOP"),
    )

    fun items(recents: List<Long>): List<LiveItem> =
        listOf(
            LiveItem("tuner", LiveSource.LIVE_TV, "Cable/Antenna", LiveItem.Kind.TUNER, fake = true),
            LiveItem("guide", LiveSource.GUIDE, null, LiveItem.Kind.GUIDE, fake = true),
        ) + LiveRules.order(channels, recents).take(LiveSource.MAX_CHANNELS).map {
            LiveItem("ch${it.id}", it.name, it.number, LiveItem.Kind.CHANNEL, channelId = it.id, fake = true)
        }

    fun open(context: Context, item: LiveItem): Boolean {
        context.startActivity(
            Intent(context, DevInputActivity::class.java)
                .putExtra(DevInputActivity.EXTRA_NAME, item.title)
                .putExtra(DevInputActivity.EXTRA_DEVICE, item.subtitle)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        return true
    }
}
