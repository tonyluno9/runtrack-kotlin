package com.example.runtrack.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.runtrack.ui.theme.CardGray
import com.example.runtrack.ui.viewmodel.MainViewModel
import com.mapbox.geojson.Point
import com.mapbox.maps.MapboxExperimental
import com.mapbox.maps.Style
import com.mapbox.maps.extension.compose.MapboxMap
import com.mapbox.maps.extension.compose.animation.viewport.rememberMapViewportState
import com.mapbox.maps.extension.compose.annotation.generated.PolylineAnnotation
import com.mapbox.maps.extension.compose.style.MapStyle
import com.mapbox.maps.plugin.LocationPuck2D
import com.mapbox.maps.plugin.locationcomponent.location
import com.mapbox.maps.plugin.viewport.data.FollowPuckViewportStateOptions
import java.util.*

@OptIn(MapboxExperimental::class)
@Composable
fun LiveMapScreen(
    viewModel: MainViewModel,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val pathPoints by viewModel.pathPoints.collectAsState()
    val distanceKm by viewModel.distanceKm.collectAsState()
    val durationSeconds by viewModel.durationSeconds.collectAsState()
    val steps by viewModel.currentSteps.collectAsState()

    val mapViewportState = rememberMapViewportState()

    // Seguimiento de la cámara al usuario
    LaunchedEffect(Unit) {
        mapViewportState.transitionToFollowPuckState(
            followPuckViewportStateOptions = FollowPuckViewportStateOptions.Builder()
                .zoom(17.0)
                .build()
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        MapboxMap(
            modifier = Modifier.fillMaxSize(),
            mapViewportState = mapViewportState,
            style = { MapStyle(style = Style.DARK) }
        ) {
            if (pathPoints.isNotEmpty()) {
                PolylineAnnotation(
                    points = pathPoints,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .align(Alignment.TopCenter)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardGray.copy(alpha = 0.9f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    MetricColumn("TIEMPO", formatDuration(durationSeconds))
                    MetricColumn("DISTANCIA", String.format(Locale.US, "%.2f km", distanceKm))
                    MetricColumn("PASOS", steps.toString())
                }
            }
        }

        Button(
            onClick = {
                viewModel.stopTracking(context)
                onFinish()
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
                .height(64.dp)
                .width(200.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
            shape = RoundedCornerShape(32.dp)
        ) {
            Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
            Spacer(Modifier.width(8.dp))
            Text("FINALIZAR", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
    }
}

@Composable
fun MetricColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = Color.Gray, fontSize = 12.sp)
        Text(text = value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}
