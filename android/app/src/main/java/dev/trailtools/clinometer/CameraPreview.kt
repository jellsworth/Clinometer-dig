// PARITY: twin of ios/Clinometer/CameraController.swift
package dev.trailtools.clinometer

import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.lifecycle.awaitInstance
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner

enum class CameraStatus { Starting, Running, Unavailable }

/**
 * Live camera preview filling its frame; the center of the view is the line
 * of sight. The camera is only a sighting scope: nothing is recorded or saved.
 *
 * [zoom] is the requested zoom; [onZoomApplied] reports the value actually
 * used after clamping to what the camera supports (iOS `CameraController.zoom`).
 */
@Composable
fun CameraPreview(
    zoom: Float,
    onStatus: (CameraStatus) -> Unit,
    onZoomApplied: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER }
    }
    var camera by remember { mutableStateOf<Camera?>(null) }

    LaunchedEffect(lifecycleOwner) {
        try {
            val provider = ProcessCameraProvider.awaitInstance(context)
            val selector = CameraSelector.DEFAULT_BACK_CAMERA
            if (!provider.hasCamera(selector)) {
                onStatus(CameraStatus.Unavailable)
                return@LaunchedEffect
            }
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(previewView.surfaceProvider)
            }
            provider.unbindAll()
            camera = provider.bindToLifecycle(lifecycleOwner, selector, preview)
            onStatus(CameraStatus.Running)
        } catch (e: Exception) {
            onStatus(CameraStatus.Unavailable)
        }
    }

    LaunchedEffect(camera, zoom) {
        val cam = camera ?: return@LaunchedEffect
        // If the zoom range isn't known yet, pass the request through unclamped
        // rather than silently falling back to 1×.
        val state = cam.cameraInfo.zoomState.value
        val max = minOf(state?.maxZoomRatio ?: zoom, 10f)
        val min = minOf(state?.minZoomRatio ?: 1f, max)
        val clamped = zoom.coerceIn(min, max)
        cam.cameraControl.setZoomRatio(clamped)
        if (clamped != zoom) onZoomApplied(clamped)
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}
