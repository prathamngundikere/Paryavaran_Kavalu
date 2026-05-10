package com.prathamngundikere.paryavarankavalu

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.google.android.gms.maps.model.LatLng

@Composable
fun AppNavigator(viewModel: MapViewModel = hiltViewModel()) {
    val isPermissionGranted by viewModel.isPermissionGranted.collectAsState()
    val context = LocalContext.current

    // Initialize the Navigation Controller
    val navController = rememberNavController()

    // Check if permission is already granted when the app starts
    LaunchedEffect(Unit) {
        val hasFineLocation = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarseLocation = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCamera = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if ((hasFineLocation || hasCoarseLocation) && hasCamera) {
            viewModel.updatePermissionStatus(true)
        }
    }

    // Show Permission Screen if not granted
    if (!isPermissionGranted) {
        PermissionScreen(
            onPermissionGranted = {
                viewModel.updatePermissionStatus(true)
            }
        )
        return // Stop execution here until permission is granted
    }

    // Main App Navigation Graph
    NavHost(navController = navController, startDestination = "map_screen") {

        // 1. The Map Screen
        composable("map_screen") {
            MapScreen(
                viewModel = viewModel,
                onMarkerClick = { spotId ->
                    // Navigate to status screen passing the specific marker ID
                    navController.navigate("status_screen/$spotId")
                },
                // Assuming you add a Floating Action Button in MapScreen to trigger this
                onReportClick = {
                    navController.navigate("report_screen")
                }
            )
        }

        // 2. The Reporting Screen
        composable("report_screen") {
            val userLocation by viewModel.userLocation.collectAsState()
            val fallbackLocation = LatLng(0.0, 0.0) // Fallback if location isn't ready

            ReportingScreen(
                currentLocation = userLocation ?: fallbackLocation,
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack() // Go back to Map
                }
            )
        }

        // 3. The Status/Details Screen
        composable(
            route = "status_screen/{spotId}",
            arguments = listOf(navArgument("spotId") { type = NavType.StringType })
        ) { backStackEntry ->
            // Retrieve the ID passed in the navigation route
            val spotId = backStackEntry.arguments?.getString("spotId") ?: ""

            StatusScreen(
                spotId = spotId,
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack() // Go back to Map
                }
            )
        }
    }
}