// © Roberto Di Flumeri
package com.opticpro.suite.ui.common

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Camera
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.compose.ui.platform.LocalLifecycleOwner
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Schermata generica: anteprima fotocamera + torcia + scatto salvato in galleria (Pictures/Optools/…).
 * Usata da funduscopia, lampada a fessura, penlight e vein finder.
 */
@Composable
fun CameraCaptureScreen(
    title: String,
    instructions: String,
    onBack: () -> Unit,
    facing: Int = CameraSelector.LENS_FACING_BACK,
    albumName: String = "Optools"
) {
    val context = LocalContext.current
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val haTorcia = camera?.cameraInfo?.hasFlashUnit() == true

    fun scatta() {
        val capture = imageCapture ?: return
        val name = "Optools_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ITALY).format(Date())}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/$albumName")
        }
        val out = ImageCapture.OutputFileOptions.Builder(context.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values).build()
        capture.takePicture(out, ContextCompat.getMainExecutor(context), object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) { message = "Foto salvata in galleria: $name" }
            override fun onError(exception: ImageCaptureException) { message = "Foto non salvata: ${exception.message}" }
        })
    }
    // Android 8 e 9 chiedono il permesso per scrivere in galleria
    val permesso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (ok) scatta() else message = "Senza il permesso la foto non può essere salvata." }

    ToolScaffold(title, onBack) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Text(instructions, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.bodySmall)
            CameraCapturePreview(modifier = Modifier.weight(1f).fillMaxWidth(), facing = facing) { cam, capture -> camera = cam; imageCapture = capture }
            message?.let { Text(it, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), style = MaterialTheme.typography.bodySmall) }
            Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(enabled = haTorcia, onClick = { torchOn = !torchOn; camera?.cameraControl?.enableTorch(torchOn) }) {
                    Icon(if (torchOn) Icons.Filled.FlashOff else Icons.Filled.FlashOn, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (torchOn) "Spegni torcia" else "Torcia")
                }
                Button(enabled = imageCapture != null, onClick = {
                    if (Build.VERSION.SDK_INT < 29 && ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED)
                        permesso.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    else scatta()
                }) {
                    Icon(Icons.Filled.Camera, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Scatta")
                }
            }
        }
    }
}

/** Anteprima della fotocamera: chiede il permesso, spiega cosa fare se è negato e rilascia la camera all'uscita. */
@Composable
fun CameraCapturePreview(
    modifier: Modifier = Modifier,
    facing: Int = CameraSelector.LENS_FACING_BACK,
    onView: (PreviewView) -> Unit = {},
    onReady: (Camera, ImageCapture) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    fun permesso() = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var hasPermission by remember { mutableStateOf(permesso()) }
    var negato by remember { mutableStateOf(false) }
    var errore by remember { mutableStateOf<String?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> hasPermission = granted; negato = !granted }
    LaunchedEffect(Unit) { if (!hasPermission) launcher.launch(Manifest.permission.CAMERA) }
    // tornando dalle impostazioni il permesso può essere cambiato
    DisposableEffect(lifecycleOwner) {
        val o = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) hasPermission = permesso() }
        lifecycleOwner.lifecycle.addObserver(o)
        onDispose { lifecycleOwner.lifecycle.removeObserver(o) }
    }

    // clipToBounds: l'anteprima riempie il riquadro ritagliandosi, senza coprire testi e pulsanti vicini
    Box(modifier.clipToBounds().background(Color(0xFF101010)), contentAlignment = Alignment.Center) {
        if (hasPermission) {
            val attivo = remember { booleanArrayOf(true) }
            var provider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
            DisposableEffect(Unit) { onDispose { attivo[0] = false; provider?.unbindAll() } }
            AndroidView(factory = { ctx ->
                val previewView = PreviewView(ctx).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
                onView(previewView)
                val future = ProcessCameraProvider.getInstance(ctx)
                future.addListener({
                    if (!attivo[0]) return@addListener
                    try {
                        val cp = future.get()
                        val richiesta = CameraSelector.Builder().requireLensFacing(facing).build()
                        val selector = when { // tablet con una sola fotocamera: usa quella che c'è
                            cp.hasCamera(richiesta) -> richiesta
                            cp.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) -> CameraSelector.DEFAULT_BACK_CAMERA
                            else -> CameraSelector.DEFAULT_FRONT_CAMERA
                        }
                        val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                        val imageCapture = ImageCapture.Builder().build()
                        cp.unbindAll()
                        val cam = cp.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                        provider = cp
                        onReady(cam, imageCapture)
                    } catch (e: Exception) { errore = "Fotocamera non disponibile. Chiudi le altre app che la usano e riprova." }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            }, modifier = Modifier.fillMaxSize())
            errore?.let { Text(it, Modifier.padding(24.dp), color = Color.White, textAlign = TextAlign.Center) }
        } else Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Per questo strumento serve la fotocamera.", color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Button({
                if (negato) context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
                else launcher.launch(Manifest.permission.CAMERA)
            }) { Text(if (negato) "Apri le impostazioni" else "Consenti la fotocamera") }
        }
    }
}
