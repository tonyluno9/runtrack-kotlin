package com.example.runtrack.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.navigation.NavController
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.runtrack.data.entity.SesionEntrenamiento
import com.example.runtrack.ui.theme.CardGray
import com.example.runtrack.ui.theme.DarkBG
import com.example.runtrack.ui.theme.LimeAccent
import com.example.runtrack.ui.viewmodel.MainViewModel

@Composable
fun DashboardScreen(
    viewModel: MainViewModel,
    navController: NavController,
    onStartRun: () -> Unit,
    onLogout: () -> Unit
) {
    val sesiones by viewModel.sesiones.collectAsState(initial = emptyList())
    val totalKm by viewModel.totalKm.collectAsState()
    val userName by viewModel.userName.collectAsState()
    val context = LocalContext.current
    var showTypeSelector by remember { mutableStateOf(false) }

    if (showTypeSelector) {
        RunTypeDialog(
            onDismiss = { showTypeSelector = false },
            onTypeSelected = { type ->
                viewModel.setRunType(type)
                viewModel.startTracking(context)
                showTypeSelector = false
                onStartRun()
            }
        )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showTypeSelector = true },
                containerColor = LimeAccent,
                contentColor = Color.Black,
                shape = CircleShape
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Iniciar Carrera", modifier = Modifier.size(32.dp))
            }
        },
        containerColor = DarkBG
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Hola, $userName",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = "RunTrack", color = LimeAccent, fontSize = 14.sp)
                }
                
                TextButton(onClick = {
                    viewModel.logout()
                    onLogout()
                }) {
                    Text("Cerrar Sesión", color = Color.Red)
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = CardGray),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "KM TOTALES", color = Color.Gray, fontSize = 14.sp)
                    Text(
                        text = String.format("%.1f", totalKm),
                        color = LimeAccent,
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "Actividad Reciente",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(sesiones) { sesion ->
                    SesionItem(
                        sesion = sesion,
                        onClick = {
                            navController.navigate("detalle/${sesion.idSesionLocal}")
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun RunTypeDialog(onDismiss: () -> Unit, onTypeSelected: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardGray,
        title = {
            Text("¿Qué vas a correr hoy?", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("5k", "10k", "21k", "Libre").forEach { type ->
                    Button(
                        onClick = { onTypeSelected(type) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.DarkGray.copy(alpha = 0.5f),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(type)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCELAR", color = LimeAccent)
            }
        }
    )
}

@Composable
fun SesionItem(sesion: SesionEntrenamiento, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = CardGray),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = sesion.fechaHoraInicio.split("T")[0],
                    color = Color.White,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${String.format("%.2f", sesion.distanciaTotalKm)} km • ${formatDuration(sesion.duracionTotalSegundos)}",
                    color = Color.Gray,
                    fontSize = 14.sp
                )
            }

            if (sesion.estaSincronizado) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Sincronizado", tint = LimeAccent)
            } else {
                Icon(Icons.Default.Refresh, contentDescription = "Pendiente", tint = Color.Yellow)
            }
        }
    }
}

fun formatDuration(seconds: Int): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format("%02d:%02d:%02d", h, m, s) 
           else String.format("%02d:%02d", m, s)
}
