package com.ST.Hearth.live

import android.content.Context

/** Release builds never show stand-in live TV items. */
object DevLive {
    @Suppress("UNUSED_PARAMETER")
    fun items(recents: List<Long>): List<LiveItem> = emptyList()

    @Suppress("UNUSED_PARAMETER")
    fun open(context: Context, item: LiveItem): Boolean = false
}
