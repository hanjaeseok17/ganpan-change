package com.ganpanchange.app.ui.screen.scan

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ganpanchange.app.GanpanApplication
import com.ganpanchange.app.di.ViewModels
import com.ganpanchange.app.R
import com.ganpanchange.app.media.BitmapScanImage
import com.ganpanchange.app.ui.SystemScreens
import com.ganpanchange.app.ui.component.GanpanDialog
import androidx.compose.ui.res.stringResource
import com.ganpanchange.app.ui.currentLanguageTag
import com.ganpanchange.app.ui.nav.ScanMode
import com.ganpanchange.domain.model.SignId

/**
 * Connects [ScanScreen] to the camera (CameraX), the Photo Picker and the ViewModel. Photos are decoded into
 * memory and never written anywhere (FR-119). The camera permission is asked the first time it is needed;
 * refused or no camera → the picker with a short note (TC-SCAN-29).
 */
@Composable
fun ScanRoute(mode: ScanMode, onClose: () -> Unit, onOpenCard: (SignId) -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as GanpanApplication
    val vm: ScanViewModel = viewModel(factory = ViewModels.scan(app.container, mode))
    val language = currentLanguageTag()
    LaunchedEffect(language) { vm.setLanguage(language) }
    val state by vm.state.collectAsStateWithLifecycle()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { decode(context, it) }?.let { vm.onAction(ScanAction.Photo(BitmapScanImage(it))) }
    }
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    // "Translate a photo" opens the picker straight away, once (PRD §4.16).
    var autoPicked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (mode == ScanMode.Pick && !autoPicked) { autoPicked = true; pick() } }

    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    // Refused twice, Android stops asking: then "Allow camera" opens the app's settings page instead (QA T-06).
    var blocked by remember { mutableStateOf(false) }
    val askCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        granted = ok
        if (!ok) {
            blocked = (context as? Activity)?.let { !ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA) } ?: false
            vm.onAction(ScanAction.CameraUnavailable)
        }
    }
    val hasCamera = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    LaunchedEffect(state is ScanUiState.Camera) {
        if (state is ScanUiState.Camera) {
            if (!hasCamera) vm.onAction(ScanAction.CameraUnavailable)
            else if (!granted) askCamera.launch(Manifest.permission.CAMERA)
        }
    }

    if ((state as? ScanUiState.Result)?.voiceDialog == true) {
        GanpanDialog(
            title = stringResource(R.string.voice_missing_title),
            body = stringResource(R.string.voice_missing_body),
            dismissText = stringResource(R.string.not_now),
            confirmText = stringResource(R.string.open_settings),
            onDismiss = { vm.onAction(ScanAction.DismissVoice) },
            onConfirm = {
                vm.onAction(ScanAction.DismissVoice)
                SystemScreens.openTtsSettings(context)
            },
        )
    }

    val capture = remember { ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build() }
    ScanScreen(
        state = state,
        cameraPreview = { modifier -> if (granted) CameraPreview(capture, modifier) },
        onShoot = {
            capture.takePicture(ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val bitmap = image.use { it.toBitmap().rotated(it.imageInfo.rotationDegrees) }
                    vm.onAction(ScanAction.Photo(BitmapScanImage(bitmap)))
                }
                override fun onError(e: ImageCaptureException) = vm.onAction(ScanAction.CameraUnavailable)
            })
        },
        onPick = pick,
        onAction = vm::onAction,
        onClose = onClose,
        onOpenCard = onOpenCard,
        onAllowCamera = if (!hasCamera || granted) null else {
            { if (blocked) SystemScreens.openAppSettings(context) else vm.onAction(ScanAction.Retake) }
        },
    )
}

@Composable
private fun CameraPreview(capture: ImageCapture, modifier: Modifier) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val view = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    DisposableEffect(owner) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val provider = future.get()
            val preview = Preview.Builder().build().also { it.surfaceProvider = view.surfaceProvider }
            provider.unbindAll()
            provider.bindToLifecycle(owner, androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
        }, ContextCompat.getMainExecutor(context))
        onDispose { if (future.isDone) future.get().unbindAll() }
    }
    AndroidView({ view }, modifier)
}

private fun Bitmap.rotated(degrees: Int): Bitmap =
    if (degrees == 0) this else Bitmap.createBitmap(this, 0, 0, width, height, Matrix().apply { postRotate(degrees.toFloat()) }, true)

/** Reads the picked photo into memory (scaled to at most ~2000px); nothing is copied to the app's files. */
private fun decode(context: Context, uri: Uri): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 2000) sample *= 2
    return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
}
