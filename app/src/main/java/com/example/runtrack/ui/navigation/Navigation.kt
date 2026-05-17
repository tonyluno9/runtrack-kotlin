package com.example.runtrack.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.runtrack.ui.screen.DashboardScreen
import com.example.runtrack.ui.screen.LiveMapScreen
import com.example.runtrack.ui.screen.ResumenScreen
import com.example.runtrack.ui.viewmodel.MainViewModel

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.runtrack.ui.screen.*

@Composable
fun RunTrackNavigation(viewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()

    NavHost(
        navController = navController, 
        startDestination = if (isLoggedIn) "dashboard" else "login"
    ) {
        composable("login") {
            LoginScreen(
                viewModel = viewModel,
                onNavigateToRegister = { navController.navigate("register") },
                onLoginSuccess = {
                    navController.navigate("dashboard") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        composable("register") {
            RegisterScreen(
                viewModel = viewModel,
                onNavigateToLogin = { navController.popBackStack() },
                onRegisterSuccess = {
                    navController.navigate("dashboard") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        composable("dashboard") {
            DashboardScreen(
                viewModel = viewModel,
                navController = navController,
                onStartRun = { navController.navigate("live_map") },
                onLogout = {
                    navController.navigate("login") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                }
            )
        }
        composable("live_map") {
            LiveMapScreen(
                viewModel = viewModel,
                onFinish = {
                    navController.navigate("resumen") {
                        popUpTo("dashboard")
                    }
                }
            )
        }
        composable("resumen") {
            ResumenScreen(
                viewModel = viewModel,
                onBackToDashboard = {
                    navController.navigate("dashboard") {
                        popUpTo("dashboard") { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = "detalle/{sesionId}",
            arguments = listOf(navArgument("sesionId") { type = NavType.IntType })
        ) { backStackEntry ->
            val sesionId = backStackEntry.arguments?.getInt("sesionId") ?: 0
            DetalleSesionScreen(
                sesionId = sesionId,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
