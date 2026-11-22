package com.ST.Hearth.apps

import android.content.Context
import com.ST.Hearth.model.AppEntry

/** Release builds never show stand-in apps. */
object DevApps {
    fun list(): List<AppEntry> = emptyList()

    @Suppress("UNUSED_PARAMETER")
    fun owns(pkg: String) = false

    @Suppress("UNUSED_PARAMETER")
    fun open(context: Context, app: AppEntry): Boolean = false
}
