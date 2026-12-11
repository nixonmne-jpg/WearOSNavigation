package com.montetours.wearosnav

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import java.util.Locale

class MainActivity : ComponentActivity(), LocationListener {

    private lateinit var tvStatus: TextView
    private lateinit var tvCoords: TextView
    private lateinit var btnRefresh: Button
    private lateinit var locationManager: LocationManager

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        updatePermissionStatusAndRequestLocation()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        tvCoords = findViewById(R.id.tvCoords)
        btnRefresh = findViewById(R.id.btnRefresh)
        locationManager = getSystemService(LOCATION_SERVICE) as LocationManager

        btnRefresh.setOnClickListener {
            requestLocationUpdatesSafe()
        }

        ensureLocationPermissions()
        updatePermissionStatusAndRequestLocation()
    }

    override fun onResume() {
        super.onResume()
        requestLocationUpdatesSafe()
    }

    override fun onPause() {
        super.onPause()
        try {
            locationManager.removeUpdates(this)
        } catch (_: Exception) {
        }
    }

    private fun ensureLocationPermissions() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted || !coarseGranted) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    @SuppressLint("MissingPermission")
    private fun updatePermissionStatusAndRequestLocation() {
        if (!hasLocationPermission()) {
            tvStatus.text = "Čeka se dozvola za lokaciju"
            return
        }
        tvStatus.text = "Tražim GPS lokaciju..."
        requestLocationUpdatesSafe()
    }

    @SuppressLint("MissingPermission")
    private fun requestLocationUpdatesSafe() {
        if (!hasLocationPermission()) {
            ensureLocationPermissions()
            return
        }

        try {
            val lastGps = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            val lastNet = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            val bestLast = lastGps ?: lastNet
            if (bestLast != null) {
                showLocation(bestLast)
            }

            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    2000L,
                    1f,
                    this
                )
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    3000L,
                    2f,
                    this
                )
            }
        } catch (e: Exception) {
            tvStatus.text = "Greška GPS-a: ${e.message ?: "nepoznato"}"
        }
    }

    override fun onLocationChanged(location: Location) {
        showLocation(location)
    }

    private fun showLocation(location: Location) {
        tvStatus.text = "GPS aktivan (${location.provider ?: "sat"})"
        tvCoords.text = String.format(
            Locale.US,
            "%.5f, %.5f\nBrzina: %.1f km/h",
            location.latitude,
            location.longitude,
            location.speed * 3.6f
        )
    }
}
