package com.example.runtrack.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.runtrack.ui.theme.CardGray
import com.example.runtrack.ui.theme.DarkBG
import com.example.runtrack.ui.theme.LimeAccent
import com.example.runtrack.ui.viewmodel.MainViewModel
import com.example.runtrack.ui.viewmodel.SyncStatus
import com.mapbox.geojson.Point
import com.mapbox.maps.MapboxExperimental
import com.mapbox.maps.Style
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.generated.PolylineAnnotation
import com.mapbox.maps.extension.compose.style.MapStyle
import java.io.File
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, MapboxExperimental::class)
@Composable
fun DetalleSesionScreen(
    sesionId: Int,
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val sesion by viewModel.getSesionById(sesionId).collectAsState(initial = null)
    val puntos by viewModel.getPuntosBySesion(sesionId).collectAsState(initial = emptyList())
    val syncStatus by viewModel.syncStatus.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle de Carrera", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkBG)
            )
        },
        containerColor = DarkBG
    ) { padding ->
        sesion?.let { s ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
            ) {
                // Mapa
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    if (puntos.isNotEmpty()) {
                        val coordinates = puntos.map { Point.fromLngLat(it.longitud, it.latitud) }
                        
                        val mapViewportState = rememberMapViewportState {
                            setCameraOptions {
                                center(coordinates.first())
                                zoom(14.0)
                            }
                        }

                        MapboxMap(
                            modifier = Modifier.fillMaxSize(),
                            mapViewportState = mapViewportState,
                            style = { MapStyle(style = Style.DARK) }
                        ) {
                            PolylineAnnotation(
                                points = coordinates,
                                onClick = { false }
                            )
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(CardGray), contentAlignment = Alignment.Center) {
                            Text("Mapa no disponible", color = Color.Gray)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Métricas principales
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricInfo("Distancia", String.format(Locale.US, "%.2f km", s.distanciaTotalKm))
                    MetricInfo("Tiempo", formatDuration(s.duracionTotalSegundos))
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricInfo("Ritmo", String.format(Locale.US, "%.2f min/km", s.ritmoPromedioMinKm))
                    MetricInfo("Calorías", "${s.caloriasEstimadas} kcal")
                }

                Spacer(modifier = Modifier.height(16.dp))

                MetricInfo("Tipo de Carrera", s.tipoCarrera)
                MetricInfo("Fecha", s.fechaHoraInicio.replace("T", " "))

                Spacer(modifier = Modifier.height(24.dp))

                // Foto si existe
                s.rutaFotoLocal?.let { path ->
                    Text("Foto de la carrera", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Foto de la carrera",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                }

                // Estado de Sincronización
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CardGray),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (s.estaSincronizado) Icons.Default.CheckCircle else Icons.Default.Refresh,
                                contentDescription = null,
                                tint = if (s.estaSincronizado) LimeAccent else Color.Yellow
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (s.estaSincronizado) "Sincronizado con el servidor" else "Pendiente de sincronización",
                                color = Color.White,
                                fontSize = 14.sp
                            )
                        }

                        if (!s.estaSincronizado) {
                            Button(
                                onClick = { viewModel.retrySyncSingle(s.idSesionLocal) },
                                colors = ButtonDefaults.buttonColors(containerColor = LimeAccent),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                enabled = syncStatus != SyncStatus.SYNCING
                            ) {
                                if (syncStatus == SyncStatus.SYNCING) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = DarkBG, strokeWidth = 2.dp)
                                } else {
                                    Text("Reintentar", color = DarkBG, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MetricInfo(label: String, value: String) {
    Column {
        Text(text = label, color = Color.Gray, fontSize = 12.sp)
        Text(text = value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
    }
}
