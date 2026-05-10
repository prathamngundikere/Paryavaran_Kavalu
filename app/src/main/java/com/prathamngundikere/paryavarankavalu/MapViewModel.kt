package com.prathamngundikere.paryavarankavalu

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class MapViewModel @Inject constructor() : ViewModel() {

    // ... Keep your existing location and permission flows ...
    private val _isPermissionGranted = MutableStateFlow(false)
    val isPermissionGranted = _isPermissionGranted.asStateFlow()

    private val _userLocation = MutableStateFlow<LatLng?>(null)
    val userLocation = _userLocation.asStateFlow()

    // Firebase instances
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    // Flow to hold all blackspots for the map
    private val _blackspots = MutableStateFlow<List<Blackspot>>(emptyList())
    val blackspots: StateFlow<List<Blackspot>> = _blackspots.asStateFlow()

    init {
        // Real-time listener for Firestore. This handles offline caching automatically!
        db.collection("blackspots")
            .addSnapshotListener { snapshot, e ->
                if (e != null || snapshot == null) return@addSnapshotListener
                val spots = snapshot.documents.mapNotNull { it.toObject(Blackspot::class.java) }
                _blackspots.value = spots
            }
    }

    fun reportBlackspot(location: LatLng, imageFile: File, onComplete: (Boolean) -> Unit) {
        val imageId = UUID.randomUUID().toString()
        val storageRef = storage.reference.child("blackspot_images/$imageId.jpg")

        storageRef.putFile(Uri.fromFile(imageFile))
            .continueWithTask { task ->
                if (!task.isSuccessful) {
                    task.exception?.let {
                        Log.e("FirebaseError", "Storage Upload Failed: ${it.message}")
                        throw it
                    }
                }
                storageRef.downloadUrl
            }
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val downloadUri = task.result.toString()

                    val spotId = db.collection("blackspots").document().id
                    val spot = Blackspot(spotId, location.latitude, location.longitude, downloadUri, "not cleaned")

                    db.collection("blackspots").document(spotId).set(spot)
                        .addOnSuccessListener {
                            Log.d("FirebaseSuccess", "Firestore Save Successful!")
                            onComplete(true)
                        }
                        .addOnFailureListener { e ->
                            Log.e("FirebaseError", "Firestore Save Failed: ${e.message}")
                            onComplete(false)
                        }
                } else {
                    Log.e("FirebaseError", "Storage Task Failed: ${task.exception?.message}")
                    onComplete(false)
                }
            }

    // Call this from the Reporting Screen
    }

    fun updateStatus(spotId: String, newStatus: String) {
        db.collection("blackspots").document(spotId)
            .update("status", newStatus)
    }

    // Keep your existing location update functions
    fun updatePermissionStatus(isGranted: Boolean) { _isPermissionGranted.value = isGranted }
    fun updateUserLocation(latLng: LatLng) { _userLocation.value = latLng }
}