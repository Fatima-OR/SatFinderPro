package com.example.satfinderpro.ui.main

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.example.satfinderpro.R
import com.example.satfinderpro.databinding.FragmentMainBinding
import com.example.satfinderpro.utils.SatCalc
import com.example.satfinderpro.utils.SoundManager
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Fragment principal avec caméra en arrière-plan et boussole centrée
 */
class MainFragment : Fragment(), SensorEventListener {

    private var _binding: FragmentMainBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MainViewModel by viewModels()

    // Camera
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var cameraProviderFuture: ListenableFuture<ProcessCameraProvider>

    // Location & Sensors
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var sensorManager: SensorManager
    private lateinit var locationManager: com.example.satfinderpro.utils.LocationManager
    private var accelerometer: Sensor? = null
    private var magnetometer: Sensor? = null

    private var gravity: FloatArray? = null
    private var geomagnetic: FloatArray? = null
    private var currentAzimuth = 0f
    private var currentPitch = 0f

    // Sound Manager for alignment beep
    private lateinit var soundManager: SoundManager
    private var wasAligned = false

    // Permission launcher for both Location and Camera
    private val requestPermissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            val cameraGranted = permissions[Manifest.permission.CAMERA] ?: false
            val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] ?: false

            if (cameraGranted) {
                startCamera()
            } else {
                binding.btnEnableCamera.visibility = View.VISIBLE
                Toast.makeText(requireContext(), "Camera permission denied", Toast.LENGTH_SHORT).show()
            }

            if (locationGranted) {
                startLocationUpdates()
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMainBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupLocationAndSensors()
        setupCamera()
        setupSound()
        setupUI()
        observeViewModel()
        checkPermissions()
    }

    /**
     * Initialise la caméra avec CameraX
     */
    private fun setupCamera() {
        cameraExecutor = Executors.newSingleThreadExecutor()
        cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())
    }

    /**
     * Démarre la caméra et bind le preview
     */
    private fun startCamera() {
        val cameraProvider = cameraProviderFuture.get()

        val preview = Preview.Builder()
            .build()
            .also {
                it.setSurfaceProvider(binding.cameraPreview.surfaceProvider)
            }

        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

        try {
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                this, cameraSelector, preview
            )
        } catch (exc: Exception) {
            Toast.makeText(requireContext(), "Camera failed to start", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Initialise le gestionnaire de son
     */
    private fun setupSound() {
        soundManager = SoundManager(requireContext())
    }

    /**
     * Initialise les services de localisation et capteurs
     */
    private fun setupLocationAndSensors() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
        sensorManager = requireContext().getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        
        // Initialiser le LocationManager pour mises à jour en temps réel
        locationManager = com.example.satfinderpro.utils.LocationManager(requireContext()) { location ->
            android.util.Log.d("MainFragment", "Location received: ${location.latitude}, ${location.longitude}")
            viewModel.updateLocation(location)
        }
    }

    /**
     * Configure l'interface utilisateur
     */
    private fun setupUI() {
        // Toolbar
        binding.toolbar.inflateMenu(R.menu.menu_main)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_logout -> {
                    logout()
                    true
                }
                else -> false
            }
        }

        // Spinner satellite
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            viewModel.satellites.map { it.name }
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerSatellites.adapter = adapter

        binding.spinnerSatellites.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                viewModel.selectSatellite(viewModel.satellites[position])
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // Buttons
        binding.btnSaveHistory.setOnClickListener {
            viewModel.saveAlignment()
            Toast.makeText(requireContext(), R.string.main_saved, Toast.LENGTH_SHORT).show()
        }

        binding.btnViewHistory.setOnClickListener {
            findNavController().navigate(R.id.action_mainFragment_to_historyFragment)
        }

        binding.cardLocation.setOnClickListener {
            startLocationUpdates()
            Toast.makeText(requireContext(), "Actualisation GPS...", Toast.LENGTH_SHORT).show()
        }

        binding.btnEnableCamera.setOnClickListener {
            checkPermissions()
        }
    }

    /**
     * Observe les LiveData du ViewModel
     */
    private fun observeViewModel() {
        viewModel.currentLocation.observe(viewLifecycleOwner) { location ->
            updateLocationUI(location)
        }

        viewModel.azimuth.observe(viewLifecycleOwner) { azimuth ->
            binding.tvAzimuth.text = String.format("%.0f°", azimuth)
            updateCompass()
        }

        viewModel.elevation.observe(viewLifecycleOwner) { elevation ->
            binding.tvElevation.text = String.format("%.0f°", elevation)
        }

        // Calculate skew
        viewModel.currentLocation.observe(viewLifecycleOwner) { location ->
            viewModel.selectedSatellite.value?.let { sat ->
                if (location != null) {
                    val skew = SatCalc.calculateSkew(location.latitude, location.longitude, sat.longitude)
                    binding.tvSkew.text = String.format("%.0f°", skew)
                }
            }
        }
    }

    private fun updateLocationUI(location: Location?) {
        location?.let {
            // Format avec directions cardinales
            val latDir = if (it.latitude >= 0) "N" else "S"
            val lonDir = if (it.longitude >= 0) "E" else "W"
            
            // Texte principal: 48.8567° N, 2.3522° E
            binding.tvLocation.text = String.format("%.4f° %s, %.4f° %s", 
                kotlin.math.abs(it.latitude), latDir,
                kotlin.math.abs(it.longitude), lonDir)
            
            // Cartes individuelles avec plus de précision
            binding.tvLatitude.text = String.format("%.5f° %s", 
                kotlin.math.abs(it.latitude), latDir)
            binding.tvLongitude.text = String.format("%.5f° %s", 
                kotlin.math.abs(it.longitude), lonDir)
            
            // Altitude
            if (it.hasAltitude()) {
                binding.tvAltitude.text = String.format("%.1f m", it.altitude)
            } else {
                binding.tvAltitude.text = "--- m"
            }
            
            // Forcer le rafraîchissement de l'overlay quand la position change
            updateCompass()
            
        } ?: run {
            binding.tvLocation.text = getString(R.string.main_location_detecting)
            binding.tvLatitude.text = "--.-----"
            binding.tvLongitude.text = "--.-----"
            binding.tvAltitude.text = "--- m"
        }
    }

    /**
     * Vérifie et demande les permissions
     */
    private fun checkPermissions() {
        val permissions = mutableListOf<String>()

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.CAMERA)
        }

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            permissions.add(Manifest.permission.ACCESS_FINE_LOCATION)
            permissions.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }

        if (permissions.isNotEmpty()) {
            requestPermissionsLauncher.launch(permissions.toTypedArray())
        } else {
            startCamera()
            startLocationUpdates()
        }
    }

    private fun startLocationUpdates() {
        locationManager.startLocationUpdates()
    }

    private fun stopLocationUpdates() {
        locationManager.stopLocationUpdates()
    }

    override fun onResume() {
        super.onResume()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        magnetometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        // Reprendre les mises à jour GPS
        if (::locationManager.isInitialized && locationManager.hasLocationPermissions()) {
            locationManager.startLocationUpdates()
        }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
        // Arrêter les mises à jour GPS pour économiser batterie
        if (::locationManager.isInitialized) {
            locationManager.stopLocationUpdates()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return

        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> gravity = event.values.copyOf()
            Sensor.TYPE_MAGNETIC_FIELD -> geomagnetic = event.values.copyOf()
        }

        if (gravity != null && geomagnetic != null) {
            val r = FloatArray(9)
            val i = FloatArray(9)
            if (SensorManager.getRotationMatrix(r, i, gravity, geomagnetic)) {
                val orientation = FloatArray(3)
                SensorManager.getOrientation(r, orientation)

                currentAzimuth = Math.toDegrees(orientation[0].toDouble()).toFloat()
                if (currentAzimuth < 0) currentAzimuth += 360f

                currentPitch = Math.toDegrees(orientation[1].toDouble()).toFloat()

                updateCompass()
            }
        }
    }

    /**
     * Met à jour la boussole et les indicateurs
     */
    private fun updateCompass() {
        // Rotate compass needle
        binding.ivCompass.rotation = -currentAzimuth

        // Update heading text
        binding.tvCompassHeading.text = String.format("%.0f°", currentAzimuth)

        // Calculate signal quality
        val targetAzimuth = viewModel.azimuth.value?.toFloat() ?: 0f
        val azimuthDiff = abs(currentAzimuth - targetAzimuth)
        val normalizedDiff = if (azimuthDiff > 180) 360 - azimuthDiff else azimuthDiff

        val quality = (100 - normalizedDiff).toInt().coerceIn(0, 100)
        binding.progressBarSignal.progress = quality
        binding.tvSignalPercent.text = "$quality%"

        // Update colors and status + play sound if aligned
        when {
            quality >= 95 -> {
                binding.progressBarSignal.setIndicatorColor(
                    ContextCompat.getColor(requireContext(), R.color.green_success)
                )
                binding.tvStatus.text = getString(R.string.main_status_aligned)
                binding.tvStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.green_success)
                )
                binding.ivTargetArrow.setColorFilter(
                    ContextCompat.getColor(requireContext(), R.color.green_success)
                )

                // Play sound and vibrate when aligned (only once per alignment)
                if (!wasAligned && isNilesatSelected()) {
                    soundManager.playAlignmentBeep()
                    Toast.makeText(context, R.string.sound_aligned, Toast.LENGTH_SHORT).show()
                }
                wasAligned = true
            }
            quality >= 70 -> {
                binding.progressBarSignal.setIndicatorColor(
                    ContextCompat.getColor(requireContext(), R.color.orange_warning)
                )
                binding.tvStatus.text = getString(R.string.main_status_align)
                binding.tvStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.orange_warning)
                )
                binding.ivTargetArrow.setColorFilter(
                    ContextCompat.getColor(requireContext(), R.color.orange_warning)
                )
                wasAligned = false
            }
            else -> {
                binding.progressBarSignal.setIndicatorColor(
                    ContextCompat.getColor(requireContext(), R.color.red_error)
                )
                binding.tvStatus.text = getString(R.string.main_status_align)
                binding.tvStatus.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.red_error)
                )
                binding.ivTargetArrow.setColorFilter(
                    ContextCompat.getColor(requireContext(), R.color.red_error)
                )
                wasAligned = false
            }
        }

        // Rotate target arrow to show direction to turn
        val rotation = targetAzimuth - currentAzimuth
        binding.ivTargetArrow.rotation = rotation

        // Update satellite overlay with line to target
        binding.satelliteOverlay.updateOrientation(
            targetAzimuth = targetAzimuth,
            currentAzimuth = currentAzimuth,
            currentPitch = currentPitch,
            targetElevation = viewModel.elevation.value?.toFloat() ?: 0f,
            signalQuality = quality
        )
    }

    /**
     * Vérifie si Nilesat est le satellite sélectionné
     */
    private fun isNilesatSelected(): Boolean {
        val selectedSat = viewModel.selectedSatellite.value
        return selectedSat?.name?.contains("Nilesat", ignoreCase = true) == true
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun logout() {
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle(R.string.main_logout)
            .setMessage(R.string.main_logout_confirm)
            .setPositiveButton(R.string.dialog_yes) { _, _ ->
                findNavController().navigate(R.id.action_mainFragment_to_loginFragment)
            }
            .setNegativeButton(R.string.dialog_no, null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        soundManager.release()
        cameraExecutor.shutdown()
        _binding = null
    }
}
