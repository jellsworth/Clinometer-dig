// PARITY: twin of ios/Clinometer/Theme.swift
package dev.trailtools.clinometer

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import kotlin.math.abs

/**
 * Visual language: a field instrument. Matte black housing, an off-white
 * engraved scale, a single safety-orange hairline, monospaced figures.
 *
 * PARITY: colors and sizes here must match shared/design-tokens.json and
 * ios/Clinometer/Theme.swift. Run `python3 tools/check_parity.py` after changes.
 */
object Theme {
    // Housing & panels
    val housing   = Color(0xFF121314)
    val panel     = Color(0xFF1C1D20)
    val bezel     = Color(0xFF4D4D4D)
    val bezelDark = Color(0xFF292929)

    // Scale (the "drum" you read through the window)
    val scale     = Color(0xFFF2EDE0)
    val ink       = Color(0xFF141414)

    // Signals
    val accent    = Color(0xFFFF5C1F)  // safety orange
    val ok        = Color(0xFF5CDB75)
    val warn      = Color(0xFFFFC238)
    val zero      = Color(0xFF38BDF8)  // sky blue: ZERO is set

    // Text on housing
    val readout   = Color(0xFFF2EDE0)
    val label     = Color(0xFF949494)

    // Scale drum geometry (dp ≈ iOS points)
    val pointsPerDegree = 9.dp
    val tapeWidth = 112.dp
    val maxTapeHeight = 320.dp

    fun mono(size: Int, weight: FontWeight = FontWeight.Normal, color: Color = readout) =
        TextStyle(fontFamily = FontFamily.Monospace, fontSize = size.sp, fontWeight = weight, color = color)

    /** Small engraved-style caption: uppercase, wide tracking. */
    fun caption(color: Color = label) = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 1.6.sp,
        color = color,
    )
}

object Format {
    /** "+08.4" style: always signed, fixed width, so digits don't jump around. */
    fun signed(value: Double, decimals: Int = 1, width: Int = 5): String {
        val v = if (abs(value) < 0.05) 0.0 else value   // avoid "-0.0"
        return String.format(Locale.US, "%+0${width}.${decimals}f", v)
    }
}
