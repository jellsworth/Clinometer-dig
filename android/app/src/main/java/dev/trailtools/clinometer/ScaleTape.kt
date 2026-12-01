package dev.trailtools.clinometer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * A rolling scale drum like the one you read through an optical clinometer's
 * window: degrees on the left, percent grade on the right, both on the same
 * angular axis so the hairline reads both at once.
 * PARITY: mirrors ios/Clinometer/ScaleTapeView.swift.
 */
@Composable
fun ScaleTape(elevation: Double, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val labelStyle = Theme.mono(11, FontWeight.Medium, Theme.ink)
    val outer = RoundedCornerShape(9.dp)
    val inner = RoundedCornerShape(6.dp)

    Box(
        modifier
            .background(Theme.housing, outer)
            .padding(3.dp)
            .clip(inner)
            .background(Theme.scale)
            .semantics { contentDescription = String.format(Locale.US, "Scale %.1f degrees", elevation) }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val ppd = Theme.pointsPerDegree.toPx()
            val midX = size.width / 2
            val midY = size.height / 2
            val halfSpan = midY / ppd + 1

            fun y(deg: Double) = midY - ((deg - elevation) * ppd).toFloat()
            fun tick(x0: Float, x1: Float, yy: Float, width: Float) =
                drawLine(Theme.ink, Offset(x0, yy), Offset(x1, yy), strokeWidth = width.dp.toPx())
            fun label(text: String, x: Float, yy: Float, alignEnd: Boolean) {
                val layout = measurer.measure(text, labelStyle)
                val left = if (alignEnd) x - layout.size.width else x
                drawText(layout, topLeft = Offset(left, yy - layout.size.height / 2f))
            }

            // Center divider between the two scales.
            drawLine(Theme.ink.copy(alpha = 0.6f), Offset(midX, 0f), Offset(midX, size.height), 0.75.dp.toPx())

            val tickMajor = 16.dp.toPx()
            val tickMid = 11.dp.toPx()
            val tickMinor = 6.dp.toPx()
            val labelGap = 20.dp.toPx()

            // Degrees — left half.
            val lo = max(-90.0, floor(elevation - halfSpan)).toInt()
            val hi = min(90.0, ceil(elevation + halfSpan)).toInt()
            for (d in lo..hi) {
                val yy = y(d.toDouble())
                val major = d % 10 == 0
                val mid = d % 5 == 0
                val len = if (major) tickMajor else if (mid) tickMid else tickMinor
                tick(midX - len, midX, yy, if (major || mid) 1.3f else 0.8f)
                if (major) label(signedLabel(d), midX - labelGap, yy, alignEnd = true)
            }

            // Percent — right half, non-linear spacing (tick at atan(p/100)).
            for (p in percentTicks) {
                val deg = GradeMath.degrees(p.toDouble())
                if (abs(deg - elevation) > halfSpan) continue
                val yy = y(deg)
                val major = p % 10 == 0
                val mid = p % 5 == 0
                val len = if (major) tickMajor else if (mid) tickMid else tickMinor
                tick(midX, midX + len, yy, if (major || mid) 1.3f else 0.8f)
                val labelled = if (abs(p) <= 100) major else p % 50 == 0
                if (labelled) label(signedLabel(p), midX + labelGap, yy, alignEnd = false)
            }
        }

        // Shading top and bottom so it reads as a curved drum.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.55f),
                    0.28f to Color.Transparent,
                    0.72f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.55f),
                )
            )
        )

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).align(Alignment.TopCenter)
        ) {
            Text("DEG", style = Theme.caption(Theme.scale))
            Spacer(Modifier.weight(1f))
            Text("%", style = Theme.caption(Theme.scale))
        }

        Box(Modifier.fillMaxSize().border(1.5.dp, Theme.bezel, inner))
    }
}

/** −200…200 %: every 1 % to ±50, every 2 % to ±100, every 5 % beyond. */
private val percentTicks: List<Int> = (-200..200).filter { p ->
    val a = abs(p)
    when {
        a <= 50 -> true
        a <= 100 -> p % 2 == 0
        else -> p % 5 == 0
    }
}

private fun signedLabel(value: Int): String =
    if (value > 0) "+$value" else if (value < 0) "−${-value}" else "0"
