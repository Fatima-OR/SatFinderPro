package com.example.satfinderpro.utils

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Gestionnaire des capteurs pour la boussole et l'inclinaison
 * Utilise l'accéléromètre et le magnétomètre pour déterminer l'orientation
 */
class CompassSensorManager(
    context: Context,
    private val onOrientationUpdate: (azimuth: Float, pitch: Float, roll: Float) -> Unit
) : SensorEventListener {

    private val sensorManager: SensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val rotationSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    // Données brutes des capteurs
    private var gravity: FloatArray? = null
    private var geomagnetic: FloatArray? = null
    private var rotationVector: FloatArray? = null

    // Valeurs filtrées (low-pass filter)
    private var filteredAzimuth = 0f
    private var filteredPitch = 0f
    private var filteredRoll = 0f

    // Constantes pour le filtre
    private val alpha = 0.15f // Coefficient de lissage (plus petit = plus lisse mais plus lent)

    /**
     * Démarre l'écoute des capteurs
     */
    fun start() {
        // Priorité au capteur de rotation si disponible (plus précis et stable)
        rotationSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        } ?: run {
            // Fallback sur accéléromètre + magnétomètre
            accelerometer?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
            magnetometer?.let {
                sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    /**
     * Arrête l'écoute des capteurs
     */
    fun stop() {
        sensorManager.unregisterListener(this)
    }

    /**
     * Vérifie si le capteur de boussole est disponible
     */
    fun hasCompass(): Boolean {
        return rotationSensor != null || (accelerometer != null && magnetometer != null)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return

        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                rotationVector = event.values.copyOf()
                calculateOrientationFromRotationVector()
            }
            Sensor.TYPE_ACCELEROMETER -> {
                gravity = event.values.copyOf()
                if (geomagnetic != null) calculateOrientationFromAccelMag()
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                geomagnetic = event.values.copyOf()
                if (gravity != null) calculateOrientationFromAccelMag()
            }
        }
    }

    private fun calculateOrientationFromRotationVector() {
        val rotationVector = this.rotationVector ?: return
        
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        
        SensorManager.getRotationMatrixFromVector(rotationMatrix, rotationVector)
        SensorManager.getOrientation(rotationMatrix, orientation)
        
        // Convertir en degrés et normaliser
        val azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
        val pitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
        val roll = Math.toDegrees(orientation[2].toDouble()).toFloat()
        
        updateFilteredValues(azimuth, pitch, roll)
    }

    private fun calculateOrientationFromAccelMag() {
        val gravity = this.gravity ?: return
        val geomagnetic = this.geomagnetic ?: return
        
        val r = FloatArray(9)
        val i = FloatArray(9)
        
        if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
            val orientation = FloatArray(3)
            SensorManager.getOrientation(r, orientation)
            
            val azimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
            val pitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
            val roll = Math.toDegrees(orientation[2].toDouble()).toFloat()
            
            updateFilteredValues(azimuth, pitch, roll)
        }
    }

    private fun updateFilteredValues(azimuth: Float, pitch: Float, roll: Float) {
        // Normaliser l'azimuth entre 0 et 360
        val normalizedAzimuth = when {
            azimuth < 0 -> azimuth + 360f
            azimuth >= 360 -> azimuth - 360f
            else -> azimuth
        }
        
        // Application du filtre passe-bas pour lisser les valeurs
        filteredAzimuth = lowPass(normalizedAzimuth, filteredAzimuth)
        filteredPitch = lowPass(pitch, filteredPitch)
        filteredRoll = lowPass(roll, filteredRoll)
        
        // Notifier le callback
        onOrientationUpdate(filteredAzimuth, filteredPitch, filteredRoll)
    }

    /**
     * Filtre passe-bas pour lisser les valeurs du capteur
     */
    private fun lowPass(input: Float, output: Float): Float {
        return if (abs(input - output) > 180) {
            // Gestion du passage par 0°/360°
            val adjustedInput = if (input > output) input - 360 else input + 360
            output + alpha * (adjustedInput - output)
        } else {
            output + alpha * (input - output)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Peut être utilisé pour informer l'utilisateur de la qualité du capteur
    }

    /**
     * Formate l'angle pour affichage avec direction cardinale
     */
    fun formatAzimuth(azimuth: Float): String {
        val directions = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = ((azimuth + 22.5f) / 45f).toInt() % 8
        return "%.1f° %s".format(azimuth, directions[index])
    }

    /**
     * Détermine si l'appareil est approximativement horizontal
     */
    fun isLevel(pitch: Float, roll: Float): Boolean {
        return abs(pitch) < 10 && abs(roll) < 10
    }

    /**
     * Calcule la différence angulaire entre deux azimuths
     * Gère correctement le passage par 0°/360°
     */
    fun azimuthDifference(target: Float, current: Float): Float {
        var diff = abs(target - current)
        if (diff > 180) diff = 360 - diff
        return diff
    }

    /**
     * Détermine la direction à tourner pour atteindre la cible
     * @return -1 pour tourner à gauche, 1 pour tourner à droite, 0 si aligné
     */
    fun getTurnDirection(target: Float, current: Float): Int {
        val diff = (target - current + 360) % 360
        return when {
            diff < 2 || diff > 358 -> 0 // Aligné (marge d'erreur de 2°)
            diff < 180 -> 1 // Tourner à droite
            else -> -1 // Tourner à gauche
        }
    }
}
