// PARITY: twin of ios/Clinometer/ClinometerView.swift
package dev.trailtools.clinometer

import android.Manifest
import android.content.pm.PackageManager
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.util.Locale
import kotlin.math.abs

private val zoomSteps = listOf(1f, 2f, 4f)

/** Main screen. */
@Composable
fun ClinometerScreen(model: InclinometerModel) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
        permissionDenied = !granted
    }
    LaunchedEffect(Unit) {
        if (!hasPermission) launcher.launch(Manifest.permission.CAMERA)
    }
    // Re-check on every resume: granting camera access in Settings doesn't
    // restart the app, so without this the placeholder would stay up.
    // (iOS re-checks in CameraController.start() when the scene becomes active.)
    LifecycleResumeEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (granted) {
            hasPermission = true
            permissionDenied = false
        }
        onPauseOrDispose {}
    }

    var cameraStatus by remember { mutableStateOf(CameraStatus.Starting) }
    var zoom by remember { mutableFloatStateOf(1f) }

    // Haptic tick whenever HOLD changes (not on first composition).
    val view = LocalView.current
    var firstHoldState by remember { mutableStateOf(true) }
    LaunchedEffect(model.isHeld) {
        if (firstHoldState) firstHoldState = false
        else view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
    var showHelp by remember { mutableStateOf(false) }
    var firstZeroState by remember { mutableStateOf(true) }
    LaunchedEffect(model.isZeroed) {
        if (firstZeroState) firstZeroState = false
        else view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Theme.housing)) {
        val tapeHeight = min(Theme.maxTapeHeight, maxHeight * 0.36f)

        // 1. Camera — the sighting scope.
        when {
            permissionDenied -> Placeholder(
                "CAMERA ACCESS OFF", "Enable camera access in Settings to use the sighting scope."
            )
            cameraStatus == CameraStatus.Unavailable -> Placeholder(
                "NO CAMERA", "The sighting scope needs a device with a rear camera."
            )
            hasPermission -> CameraPreview(
                zoom = zoom,
                onStatus = { cameraStatus = it },
                onZoomApplied = { zoom = it },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // 2. Scale drum, vertically centered on the line of sight.
        ScaleTape(
            elevation = model.elevation,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
                .width(Theme.tapeWidth)
                .height(tapeHeight),
        )

        // 3. Reticle on top, so the hairline crosses the scale.
        Reticle(roll = model.roll, isHeld = model.isHeld, modifier = Modifier.fillMaxSize())

        // 4. Status strip and instrument panel.
        Column(Modifier.fillMaxSize()) {
            StatusStrip(model)
            InfoButton(onClick = { showHelp = true }, modifier = Modifier.padding(start = 16.dp, top = 10.dp))
            Spacer(Modifier.weight(1f))
            InstrumentPanel(
                model = model,
                zoom = zoom,
                onZoom = { zoom = it },
            )
        }

        // 5. How-to panel, above everything else.
        if (showHelp) HelpPanel(onDismiss = { showHelp = false })
    }
}

// MARK: - Help

private val helpSteps = listOf(
    "Sight" to "Hold the phone upright and look through the camera. Put the orange hairline on a target at your own eye height — a marked point on an assistant, or a ribbon on a stake. A dashed amber line warns that the phone is rolled sideways.",
    "Hold" to "Wait for the status to read STEADY, then tap HOLD (or press a volume button) to freeze the reading. Tap RELEASE to go live again.",
    "Read" to "GRADE % is rise ÷ run × 100 — the same slope you would read on the percent scale of a mechanical clinometer. ANGLE shows it in degrees.",
    "Zero" to "To calibrate, stand on level ground, aim at a mark at your lens height and tap ZERO. The offset is saved; tap CLEAR to remove it.",
)

@Composable
private fun InfoButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Theme.housing.copy(alpha = 0.82f))
            .border(1.dp, Theme.bezel, CircleShape)
            .semantics { contentDescription = "How to use" }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text("i", style = Theme.mono(16, FontWeight.Bold))
    }
}

@Composable
private fun HelpPanel(onDismiss: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(onClick = onDismiss),   // tap outside the panel dismisses
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(24.dp)
                .widthIn(max = 340.dp)
                .heightIn(max = 520.dp)
                .clip(shape)
                .background(Theme.panel)
                .border(1.dp, Theme.bezel, shape)
                .clickable(enabled = false) {}   // swallow taps inside the panel
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("HOW TO USE", style = Theme.caption(Theme.readout))
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Theme.accent)
                        .semantics { contentDescription = "Close" }
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✓", style = Theme.mono(17, FontWeight.Bold, Theme.ink))
                }
            }
            Text(
                "Use the phone as a sighting clinometer: it replaces the handheld mechanical one for measuring trail grade.",
                style = Theme.mono(12, color = Theme.label).copy(fontFamily = FontFamily.Default),
            )
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                helpSteps.forEachIndexed { index, (title, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${index + 1}. ${title.uppercase()}", style = Theme.caption(Theme.accent))
                        Text(body, style = Theme.mono(12).copy(fontFamily = FontFamily.Default))
                    }
                }
            }
        }
    }
}

@Composable
private fun Placeholder(title: String, detail: String) {
    Box(Modifier.fillMaxSize().background(Theme.housing), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            // Shift content left so it doesn't overlap the scale drum
            // (112dp wide + 12dp trailing padding = ~124dp from right edge).
            modifier = Modifier.padding(bottom = 280.dp, end = 128.dp),
        ) {
            Text(title, style = Theme.caption())
            Spacer(Modifier.height(8.dp))
            Text(
                detail,
                color = Theme.label,
                fontSize = 13.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 200.dp),
            )
        }
    }
}

// MARK: - Status strip

@Composable
private fun StatusStrip(model: InclinometerModel) {
    val (label, color) = when {
        model.isHeld -> "HOLD" to Theme.accent
        model.isSteady -> "STEADY" to Theme.ok
        else -> "SETTLING" to Theme.warn
    }
    Column(Modifier.fillMaxWidth().background(Theme.housing.copy(alpha = 0.82f))) {
        Row(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(7.dp).shadow(3.dp, CircleShape, ambientColor = color, spotColor = color)
                    .background(color, CircleShape)
            )
            Spacer(Modifier.width(6.dp))
            Text(label, style = Theme.caption(Theme.readout))
            Spacer(Modifier.weight(1f))
            Field("ROLL", String.format(Locale.US, "%4.1f°", abs(model.roll)))
            Spacer(Modifier.width(14.dp))
            Field("ZERO", Format.signed(GradeMath.percentGrade(model.zeroOffset)) + "% / " + Format.signed(model.zeroOffset, decimals = 2) + "°")
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Theme.bezelDark))
    }
}

@Composable
private fun Field(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = Theme.caption())
        Spacer(Modifier.width(5.dp))
        Text(value, style = Theme.mono(12, FontWeight.Medium))
    }
}

// MARK: - Instrument panel

@Composable
private fun InstrumentPanel(
    model: InclinometerModel,
    zoom: Float,
    onZoom: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth().background(Theme.panel)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Theme.bezel))
        Column(
            Modifier
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Readouts(model)
            Controls(model, zoom, onZoom)
        }
    }
}

@Composable
private fun Readouts(model: InclinometerModel) {
    val valueColor = if (model.isHeld) Theme.accent else Theme.readout
    val available = model.isAvailable
    Row(
        Modifier.fillMaxWidth().semantics {
            contentDescription = String.format(
                Locale.US, "Grade %.1f percent, %.1f degrees", model.grade, model.elevation
            )
        },
    ) {
        // Everything sits on the last text baseline, like iOS `.lastTextBaseline`.
        Column(Modifier.alignBy(LastBaseline), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("GRADE", style = Theme.caption())
            Row {
                Text(
                    if (available) Format.signed(model.grade) else "--.-",
                    style = Theme.mono(52, FontWeight.Medium, valueColor),
                    modifier = Modifier.alignByBaseline(),
                )
                Spacer(Modifier.width(4.dp))
                Text("%", style = Theme.mono(22, color = Theme.label), modifier = Modifier.alignByBaseline())
            }
        }
        Spacer(Modifier.weight(1f))
        Column(
            Modifier.alignBy(LastBaseline),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text("ANGLE", style = Theme.caption())
            Row {
                Text(
                    if (available) Format.signed(model.elevation) else "--.-",
                    style = Theme.mono(28, FontWeight.Medium, valueColor),
                    modifier = Modifier.alignByBaseline(),
                )
                Spacer(Modifier.width(2.dp))
                Text("°", style = Theme.mono(20, color = Theme.label), modifier = Modifier.alignByBaseline())
            }
        }
    }
}

@Composable
private fun Controls(model: InclinometerModel, zoom: Float, onZoom: (Float) -> Unit) {
    val shape = RoundedCornerShape(6.dp)
    Row(
        Modifier.fillMaxWidth().height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        InstrumentButton(
            if (model.isZeroed) "CLEAR" else "ZERO",
            Modifier.width(64.dp),
            prominent = true,
            active = model.isZeroed,
            tint = Theme.zero,
            onClick = { model.toggleZero() },
        )

        Row(
            Modifier
                .weight(1f)
                .fillMaxSize()
                .clip(shape)
                .background(Theme.housing)
                .border(1.dp, Theme.bezel, shape)
        ) {
            for (step in zoomSteps) {
                val selected = abs(zoom - step) < 0.01f
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(if (selected) Theme.scale else Color.Transparent)
                        .clickable { onZoom(step) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${step.toInt()}×",
                        style = Theme.mono(14, FontWeight.SemiBold, if (selected) Theme.ink else Theme.readout),
                    )
                }
            }
        }

        InstrumentButton(
            if (model.isHeld) "RELEASE" else "HOLD",
            Modifier.width(96.dp),
            prominent = true,
            active = model.isHeld,
            onClick = { model.toggleHold() },
        )
    }
}

/** Machined-looking button: dark face, light bezel, engraved caps label. */
@Composable
private fun InstrumentButton(
    text: String,
    modifier: Modifier = Modifier,
    prominent: Boolean = false,
    active: Boolean = false,
    tint: Color = Theme.accent,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(6.dp)
    val fill = if (active) tint else if (prominent) Theme.bezelDark else Theme.housing
    val textColor = if (active) Theme.ink else if (prominent) tint else Theme.readout
    Box(
        modifier
            .fillMaxSize()
            .clip(shape)
            .background(fill)
            .border(1.dp, if (active) tint else Theme.bezel, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = Theme.mono(14, FontWeight.Bold, textColor).copy(letterSpacing = 1.4.sp))
    }
}
