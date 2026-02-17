package com.example.satfinderpro.ui.main

import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.example.satfinderpro.data.AlignmentHistory
import com.example.satfinderpro.data.AppDatabase
import com.example.satfinderpro.data.Satellite
import com.example.satfinderpro.utils.SatelliteCalculator
import com.example.satfinderpro.utils.AlignmentStatus
import kotlinx.coroutines.launch

/**
 * 🎯 MainViewModel - Logique métier principale
 *
 * Responsabilités :
 * - Calcul des angles azimut/élévation/skew
 * - Suivi de la localisation GPS
 * - Gestion du satellite sélectionné
 * - Évaluation de la qualité d'alignement
 * - Sauvegarde de l'historique
 */
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val historyDao = AppDatabase.getDatabase(application).historyDao()

    private val _currentLocation = MutableLiveData<Location?>()
    val currentLocation: LiveData<Location?> = _currentLocation

    private val _selectedSatellite = MutableLiveData<Satellite?>()
    val selectedSatellite: LiveData<Satellite?> = _selectedSatellite

    private val _azimuth = MutableLiveData<Double>()
    val azimuth: LiveData<Double> = _azimuth

    private val _elevation = MutableLiveData<Double>()
    val elevation: LiveData<Double> = _elevation

    private val _skew = MutableLiveData<Double>()
    val skew: LiveData<Double> = _skew

    private val _signalQuality = MutableLiveData<Int>()
    val signalQuality: LiveData<Int> = _signalQuality

    private val _alignmentStatus = MutableLiveData<AlignmentStatus>()
    val alignmentStatus: LiveData<AlignmentStatus> = _alignmentStatus

    /** 📍 Liste complète des satellites disponibles */
    val satellites = Satellite.ALL_SATELLITES

    /** Azimut actuel depuis le capteur de boussole */
    private var currentSensorAzimuth: Float = 0f

    /** Inclinaison actuelle depuis les capteurs */
    private var currentDeviceTilt: Float = 0f

    fun updateLocation(location: Location) {
        _currentLocation.value = location
        calculateOrientation()
    }

    fun selectSatellite(satellite: Satellite) {
        _selectedSatellite.value = satellite
        calculateOrientation()
    }

    /**
     * Met à jour l'orientation depuis les capteurs
     */
    fun updateSensorData(azimuth: Float, tilt: Float) {
        currentSensorAzimuth = azimuth
        currentDeviceTilt = tilt
        checkAlignment()
    }

    private fun calculateOrientation() {
        val loc = _currentLocation.value
        val sat = _selectedSatellite.value
        if (loc != null && sat != null) {
            val deltaLon = SatelliteCalculator.calculateLongitudeDelta(sat.longitude, loc.longitude)
            _azimuth.value = SatelliteCalculator.calculateAzimuth(loc.latitude, deltaLon)
            _elevation.value = SatelliteCalculator.calculateElevation(loc.latitude, deltaLon)
            _skew.value = SatelliteCalculator.calculateSkew(loc.latitude, deltaLon)
            checkAlignment()
        }
    }

    private fun checkAlignment() {
        val targetAz = _azimuth.value ?: return
        val targetEl = _elevation.value ?: return

        val quality = SatelliteCalculator.calculateSignalQuality(
            targetAzimuth = targetAz,
            currentAzimuth = currentSensorAzimuth,
            targetElevation = targetEl,
            deviceTilt = currentDeviceTilt
        )
        _signalQuality.value = quality

        val status = SatelliteCalculator.checkAlignment(
            targetAzimuth = targetAz,
            currentAzimuth = currentSensorAzimuth,
            targetElevation = targetEl,
            deviceTilt = currentDeviceTilt
        )
        _alignmentStatus.value = status
    }

    fun saveAlignment() {
        val loc = _currentLocation.value
        val sat = _selectedSatellite.value
        val az = _azimuth.value
        val el = _elevation.value

        if (loc != null && sat != null && az != null && el != null) {
            viewModelScope.launch {
                historyDao.insert(
                    AlignmentHistory(
                        satelliteName = sat.name,
                        date = System.currentTimeMillis(),
                        latitude = loc.latitude,
                        longitude = loc.longitude,
                        azimuth = az,
                        elevation = el
                    )
                )
            }
        }
    }
}
