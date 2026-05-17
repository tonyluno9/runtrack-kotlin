package com.example.runtrack.ui.screen

import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.runtrack.ui.theme.CardGray
import com.example.runtrack.ui.theme.DarkBG
import com.example.runtrack.ui.theme.LimeAccent
import com.example.runtrack.ui.viewmodel.MainViewModel
import com.example.runtrack.ui.viewmodel.SyncStatus
import java.io.File
import java.io.FileOutputStream
import java.util.*

@Composable
fun ResumenScreen(
    viewModel: MainViewModel,
    onBackToDashboard: () -> Unit
) {
    val syncStatus by viewModel.syncStatus.collectAsState()
    val distanceKm by viewModel.distanceKm.collectAsState()
    val durationSeconds by viewModel.durationSeconds.collectAsState()
    val latestSessionId by viewModel.latestSessionId.collectAsState()
    
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val controller = remember { LifecycleCameraController(context) }
    
    var capturedImage by remember { mutableStateOf<Bitmap?>(null) }
    var showCamera by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBG)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "¡Buen trabajo!",
            color = LimeAccent,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )
        
        Spacer(modifier = Modifier.height(24.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            SummaryCard(Modifier.weight(1f), "Distancia", String.format(Locale.US, "%.2f km", distanceKm))
            SummaryCard(Modifier.weight(1f), "Duración", formatDuration(durationSeconds))
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val pace = if (distanceKm > 0) (durationSeconds / 60f) / distanceKm else 0f
            SummaryCard(Modifier.weight(1f), "Ritmo", String.format(Locale.US, "%.2f min/km", pace))
            SummaryCard(Modifier.weight(1f), "Calorías", (distanceKm * 60).toInt().toString())
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(text = "Captura tu momento", color = Color.White, fontSize = 18.sp)
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(350.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(CardGray),
            contentAlignment = Alignment.Center
        ) {
            if (showCamera) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = {
                            PreviewView(it).apply {
                                this.controller = controller
                                controller.bindToLifecycle(lifecycleOwner)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                    
                    // Botón para capturar
                    FloatingActionButton(
                        onClick = {
                            val executor = ContextCompat.getMainExecutor(context)
                            controller.takePicture(executor, object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    val bitmap = image.toBitmap().rotate(image.imageInfo.rotationDegrees)
                                    capturedImage = bitmap
                                    showCamera = false
                                    image.close()

                                    // Guardar en archivo y actualizar DB
                                    latestSessionId?.let { id ->
                                        try {
                                            val file = File(context.filesDir, "run_photo_$id.jpg")
                                            val out = FileOutputStream(file)
                                            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                                            out.flush()
                                            out.close()
                                            viewModel.updateSessionPhoto(id, file.absolutePath)
                                        } catch (e: Exception) {
                                            Log.e("Camera", "Error saving image", e)
                                        }
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Log.e("Camera", "Error capturando imagen", exception)
                                }
                            })
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 16.dp),
                        containerColor = LimeAccent
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Capturar")
                    }
                }
            } else if (capturedImage != null) {
                Image(
                    bitmap = capturedImage!!.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                IconButton(
                    onClick = { showCamera = true },
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Repetir", tint = Color.White)
                }
            } else {
                Button(
                    onClick = { showCamera = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Tomar Foto")
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        SyncStatusIndicator(syncStatus) {
            viewModel.retrySyncPending()
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onBackToDashboard,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = LimeAccent),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("VOLVER AL DASHBOARD", color = Color.Black, fontWeight = FontWeight.Bold)
        }
    }
}

// Extensiones útiles para manejar la imagen de la cámara
fun Bitmap.rotate(degrees: Int): Bitmap {
    val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
    return Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
}

@Composable
fun SummaryCard(modifier: Modifier, label: String, value: String) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CardGray),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = label, color = Color.Gray, fontSize = 12.sp)
            Text(text = value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SyncStatusIndicator(status: SyncStatus, onRetry: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxWidth()
    ) {
        when (status) {
            SyncStatus.SYNCING -> {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = LimeAccent)
                Spacer(Modifier.width(12.dp))
                Text("Sincronizando...", color = Color.White)
            }
            SyncStatus.SUCCESS -> {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = LimeAccent)
                Spacer(Modifier.width(12.dp))
                Text("Sincronizado", color = LimeAccent)
            }
            SyncStatus.ERROR -> {
                Icon(Icons.Default.Warning, contentDescription = null, tint = Color.Red)
                Spacer(Modifier.width(12.dp))
                Text("Error de red", color = Color.Red)
                IconButton(onClick = onRetry) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.White)
                }
            }
            else -> {}
        }
    }
}
