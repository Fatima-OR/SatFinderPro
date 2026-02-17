package com.example.satfinderpro.utils

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.activity.result.ActivityResultLauncher
import androidx.core.content.ContextCompat
import com.google.android.gms.location.*
import kotlin.math.abs

/**
 * Gestionnaire de localisation utilisant FusedLocationProviderClient
 * Permet d'obtenir la position GPS avec haute précision
 */
class LocationManager(
    private val context: Context,
    private val onLocationUpdate: (Location) -> Unit
) {
    private val fusedLocationClient: FusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(context)
    
    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.lastLocation?.let { location ->
                onLocationUpdate(location)
            }
        }
    }

    /**
     * Vérifie si les permissions de localisation sont accordées
     */
    fun hasLocationPermissions(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Demande les permissions de localisation
     */
    fun requestPermissions(launcher: ActivityResultLauncher<Array<String>>) {
        launcher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    /**
     * Récupère la dernière position connue
     */
    @SuppressLint("MissingPermission")
    fun getLastLocation() {
        if (!hasLocationPermissions()) return
        
        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            location?.let { onLocationUpdate(it) }
        }
    }

    /**
     * Démarre les mises à jour de localisation en temps réel
     */
    @SuppressLint("MissingPermission")
    fun startLocationUpdates() {
        if (!hasLocationPermissions()) return

        val locationRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            5000L // 5 secondes
        ).apply {
            setWaitForAccurateLocation(true)
            setMinUpdateIntervalMillis(2000L) // 2 secondes minimum
        }.build()

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    /**
     * Arrête les mises à jour de localisation
     */
    fun stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    /**
     * Calcule la distance entre deux points GPS en km (formule de Haversine)
     */
    fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0 // Rayon de la Terre en km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
                kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
                kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
        val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        return r * c
    }

    /**
     * Formate la localisation pour affichage
     */
    fun formatLocation(latitude: Double, longitude: Double): String {
        val latDir = if (latitude >= 0) "N" else "S"
        val lonDir = if (longitude >= 0) "E" else "W"
        return "${abs(latitude)}° $latDir, ${abs(longitude)}° $lonDir"
    }

    /**
     * Calcule la précision de la localisation
     */
    fun getAccuracy(location: Location): String {
        return when {
            location.accuracy < 10 -> "Excellente (${location.accuracy.toInt()}m)"
            location.accuracy < 50 -> "Bonne (${location.accuracy.toInt()}m)"
            location.accuracy < 100 -> "Moyenne (${location.accuracy.toInt()}m)"
            else -> "Faible (${location.accuracy.toInt()}m)"
        }
    }
}
