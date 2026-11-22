package com.ST.Hearth.live

/** One antenna/cable channel as the TV's channel list describes it. */
data class Channel(val id: Long, val number: String, val name: String)

/** Ordering and "recents" for the Live TV column. Pure, so it's unit-tested. */
object LiveRules {
    const val MAX_RECENTS = 8

    /** Recently opened channels first (most recent first), then the rest by channel number ("2.1" < "11.1"). */
    fun order(channels: List<Channel>, recents: List<Long>): List<Channel> {
        val rank = recents.withIndex().associate { (i, id) -> id to i }
        return channels.sortedWith(
            compareBy<Channel> { rank[it.id] ?: Int.MAX_VALUE }
                .thenBy { major(it.number) }
                .thenBy { minor(it.number) }
                .thenBy { it.name },
        )
    }

    /** Puts [id] at the front of [recents], once, keeping at most [MAX_RECENTS]. */
    fun remember(recents: List<Long>, id: Long): List<Long> = (listOf(id) + recents.filter { it != id }).take(MAX_RECENTS)

    private fun major(n: String) = n.substringBefore('.').substringBefore('-').trim().toIntOrNull() ?: Int.MAX_VALUE
    private fun minor(n: String) = n.substringAfter('.', "").substringAfter('-', n.substringAfter('.', "")).trim().toIntOrNull() ?: 0
}
