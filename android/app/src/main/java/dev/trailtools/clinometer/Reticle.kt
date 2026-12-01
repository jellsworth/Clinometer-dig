package dev.trailtools.clinometer

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sighting reticle drawn over the camera image.
 * PARITY: mirrors ios/Clinometer/ReticleView.swift.
 */
@Composable
fun Reticle(roll: Double, isHeld: Boolean, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val gap = 14.dp.toPx()

        // Hairline, broken around the center.
        val hw = (if (isHeld) 2f else 1.2f)
        haloLine(Offset(0f, c.y), Offset(c.x - gap, c.y), Theme.accent, hw)
        haloLine(Offset(c.x + gap, c.y), Offset(size.width, c.y), Theme.accent, hw)

        // Vertical crosshair.
        val v = 70.dp.toPx()
        haloLine(Offset(c.x, c.y - v), Offset(c.x, c.y - gap), Color.White, 1f)
        haloLine(Offset(c.x, c.y + gap), Offset(c.x, c.y + v), Color.White, 1f)

        // Graduation ticks along the hairline near the center.
        for (i in 1..4) {
            val dx = (i * 20).dp.toPx() + gap - 4.dp.toPx()
            val len = (if (i % 2 == 0) 7 else 4).dp.toPx()
            for (x in listOf(c.x - dx, c.x + dx)) {
                haloLine(Offset(x, c.y - len), Offset(x, c.y + len), Color.White, 1f)
            }
        }

        // Center dot.
        drawCircle(Theme.accent, radius = 1.5.dp.toPx(), center = c)

        // Plumb line: stays aligned with the true horizon; fades in when rolled.
        val rollRad = Math.toRadians(-roll)
        val r = 110.dp.toPx()
        val dx = (cos(rollRad) * r).toFloat()
        val dy = (sin(rollRad) * r).toFloat()
        val alpha = ((abs(roll) - 0.5) / 3).coerceIn(0.0, 1.0).toFloat()
        if (alpha > 0f) {
            haloLine(
                Offset(c.x - dx, c.y - dy), Offset(c.x + dx, c.y + dy),
                Theme.warn.copy(alpha = alpha), 1f,
                dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 5.dp.toPx())),
            )
        }
    }
}

/** A dark halo then the color, so lines read against bright sky and dark forest. */
private fun DrawScope.haloLine(a: Offset, b: Offset, color: Color, widthDp: Float, dash: PathEffect? = null) {
    drawLine(Color.Black.copy(alpha = 0.55f), a, b, (widthDp + 2).dp.toPx(), StrokeCap.Round, dash)
    drawLine(color, a, b, widthDp.dp.toPx(), StrokeCap.Round, dash)
}
