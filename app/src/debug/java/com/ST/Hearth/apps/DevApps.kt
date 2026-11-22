package com.ST.Hearth.apps

import android.content.Context
import android.content.Intent
import com.ST.Hearth.inputs.DevInputActivity
import com.ST.Hearth.model.AppEntry

/** Debug builds only: stand-in streaming apps so the emulator's Home looks lived-in. Opening one shows a placeholder. */
object DevApps {
    private const val PREFIX = "dev.fake."
    private val names = listOf(
        "Crunchyroll", "Netflix", "YouTube", "Disney+", "Max", "Prime Video", "Hulu", "Plex",
        "Spotify", "Apple TV", "Paramount+", "Peacock", "Twitch", "Tubi",
    )

    fun list(): List<AppEntry> = names.map {
        AppEntry(PREFIX + it.lowercase().filter(Char::isLetterOrDigit), it, DevInputActivity::class.java.name, true)
    }

    fun owns(pkg: String) = pkg.startsWith(PREFIX)

    fun open(context: Context, app: AppEntry): Boolean {
        context.startActivity(
            Intent(context, DevInputActivity::class.java)
                .putExtra(DevInputActivity.EXTRA_NAME, app.label)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        return true
    }
}
