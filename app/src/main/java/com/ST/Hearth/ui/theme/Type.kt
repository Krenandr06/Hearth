package com.ST.Hearth.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Hearth's own type scale, using the system sans-serif (no third-party fonts). */
object HearthType {
    private val family = FontFamily.SansSerif
    val hero = TextStyle(fontFamily = family, fontWeight = FontWeight.Light, fontSize = 44.sp, letterSpacing = 2.sp, color = TextPrimary)
    val title = TextStyle(fontFamily = family, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, color = TextPrimary)
    val body = TextStyle(fontFamily = family, fontWeight = FontWeight.Normal, fontSize = 20.sp, color = TextPrimary)
    val label = TextStyle(fontFamily = family, fontWeight = FontWeight.Medium, fontSize = 17.sp, color = TextSecondary)
}
