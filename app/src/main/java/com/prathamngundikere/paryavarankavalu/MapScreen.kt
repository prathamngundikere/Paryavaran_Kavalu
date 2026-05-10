package com.prathamngundikere.paryavarankavalu

import android.annotation.SuppressLint
import android.location.Location
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberMarkerState
import com.google.maps.android.compose.rememberUpdatedMarkerState

@SuppressLint("MissingPermission")
@Composable
fun MapScreen(
    viewModel: MapViewModel,
    onMarkerClick: (String) -> Unit, // Callback to navigate to StatusScreen
    onReportClick: () -> Unit        // Callback to navigate to ReportingScreen
) {
    val context = LocalContext.current

    // State Collections
    val userLocation by viewModel.userLocation.collectAsState()
    val blackspots by viewModel.blackspots.collectAsState() // Fetch Firebase data

    // Fallback location if GPS takes a second to load
    val defaultLocation = LatLng(20.5937, 78.9629)

    // Initialize FusedLocationProviderClient
    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultLocation, 5f)
    }

    // Fetch the location as soon as the map screen opens
    LaunchedEffect(Unit) {
        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            location?.let {
                val currentLatLng = LatLng(it.latitude, it.longitude)
                viewModel.updateUserLocation(currentLatLng)
            }
        }
    }

    // Animate the camera to the user's location once we have it
    LaunchedEffect(userLocation) {
        userLocation?.let { currentLatLng ->
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f),
                durationMs = 1000
            )
        }
    }

    // Use a Box to overlay the FloatingActionButton on top of the Map
    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(isMyLocationEnabled = true) // Shows the blue dot
        ) {
            // Draw all the blackspots synced from Firebase
            blackspots.forEach { spot ->
                // Determine the color based on the status
                val markerColor = if (spot.status.lowercase() == "cleaned") {
                    BitmapDescriptorFactory.HUE_GREEN
                } else {
                    BitmapDescriptorFactory.HUE_RED
                }

                Marker(
                    state = rememberUpdatedMarkerState(position = LatLng(spot.lat, spot.lng)),
                    title = "Status: ${spot.status.uppercase()}",
                    snippet = "Tap to view or update",
                    // Apply the color here
                    icon = BitmapDescriptorFactory.defaultMarker(markerColor),
                    onClick = {
                        onMarkerClick(spot.id)
                        true
                    }
                )
            }
        }

        // Floating Action Button for reporting a new issue
        FloatingActionButton(
            onClick = onReportClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .padding(bottom = 32.dp) // Extra padding to avoid overlapping with map controls
        ) {
            Text("Add")
        }
    }
}