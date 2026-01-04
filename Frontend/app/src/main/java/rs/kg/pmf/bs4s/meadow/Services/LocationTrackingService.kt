package rs.kg.pmf.bs4s.meadow.Services

import android.Manifest
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager as AndroidLocationManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*
import rs.kg.pmf.bs4s.meadow.MainActivity
import rs.kg.pmf.bs4s.meadow.R
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.models.LocationDto
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

class LocationTrackingService : Service(), LocationListener {

    private lateinit var locationManager: AndroidLocationManager
    private lateinit var prefsManager: SharedPreferencesManager

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var lastSentLocation: Location? = null
    private var lastLocationTime: Long = 0

    companion object {
        private const val TAG = "LocationTrackingService"
        private const val CHANNEL_ID = "location_tracking_channel"
        private const val NOTIFICATION_ID = 1001

        // Intervali za ažuriranje lokacije
        const val LOCATION_UPDATE_INTERVAL = 5 * 60 * 1000L // 5 minuta
        const val MIN_TIME_BETWEEN_UPDATES = 2 * 60 * 1000L // 2 minuta
        const val MIN_DISTANCE_FOR_UPDATE = 50f // 50 metara

        fun start(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            Log.d(TAG, "🚀 LocationTrackingService start() pozvan")
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LocationTrackingService::class.java))
            Log.d(TAG, "🛑 LocationTrackingService stop() pozvan")
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "🎬 onCreate() - Service kreiran")

        prefsManager = SharedPreferencesManager(applicationContext)
        locationManager = getSystemService(Context.LOCATION_SERVICE) as AndroidLocationManager

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification("Praćenje lokacije je aktivno"))

        startLocationUpdates()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "▶️ onStartCommand() pozvan")

        if (!isUserLoggedIn()) {
            Log.w(TAG, "⚠️ Korisnik nije ulogovan, zaustavljam service")
            stopSelf()
            return START_NOT_STICKY
        }

        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startLocationUpdates() {
        if (!checkLocationPermissions()) {
            Log.e(TAG, "❌ Nema dozvole za lokaciju - zaustavljam service")
            stopSelf()
            return
        }

        try {
            val isGPSEnabled = locationManager.isProviderEnabled(AndroidLocationManager.GPS_PROVIDER)
            val isNetworkEnabled = locationManager.isProviderEnabled(AndroidLocationManager.NETWORK_PROVIDER)

            if (!isGPSEnabled && !isNetworkEnabled) {
                Log.e(TAG, "❌ Ni GPS ni Network provider nisu omogućeni")
                updateNotification("Lokacijske usluge nisu omogućene")
                return
            }

            if (isGPSEnabled) {
                locationManager.requestLocationUpdates(
                    AndroidLocationManager.GPS_PROVIDER,
                    MIN_TIME_BETWEEN_UPDATES,
                    MIN_DISTANCE_FOR_UPDATE,
                    this
                )
                Log.d(TAG, "✅ GPS location updates started")
            }

            if (isNetworkEnabled) {
                locationManager.requestLocationUpdates(
                    AndroidLocationManager.NETWORK_PROVIDER,
                    MIN_TIME_BETWEEN_UPDATES,
                    MIN_DISTANCE_FOR_UPDATE,
                    this
                )
                Log.d(TAG, "✅ Network location updates started")
            }

            getCurrentLocation()

        } catch (e: SecurityException) {
            Log.e(TAG, "❌ SecurityException pri startovanju location updates", e)
            stopSelf()
        }
    }

    private fun getCurrentLocation() {
        if (!checkLocationPermissions()) return

        try {
            var bestLocation = locationManager.getLastKnownLocation(AndroidLocationManager.GPS_PROVIDER)

            if (bestLocation == null) {
                bestLocation = locationManager.getLastKnownLocation(AndroidLocationManager.NETWORK_PROVIDER)
            }

            bestLocation?.let {
                Log.d(TAG, "📍 Trenutna poznata lokacija: lat=${it.latitude}, lon=${it.longitude}")
                handleLocationUpdate(it)
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "❌ SecurityException pri dobavljanju trenutne lokacije", e)
        }
    }

    override fun onLocationChanged(location: Location) {
        Log.d(TAG, "📍 Nova lokacija: lat=${location.latitude}, lon=${location.longitude}, " +
                "provider=${location.provider}, accuracy=${location.accuracy}m")
        handleLocationUpdate(location)
    }

    @Deprecated("Deprecated in Java")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {
        Log.d(TAG, "📊 Status changed: provider=$provider, status=$status")
    }

    override fun onProviderEnabled(provider: String) {
        Log.d(TAG, "✅ Provider enabled: $provider")
        updateNotification("Praćenje lokacije je aktivno")
    }

    override fun onProviderDisabled(provider: String) {
        Log.w(TAG, "⚠️ Provider disabled: $provider")

        val hasActiveProvider = try {
            locationManager.isProviderEnabled(AndroidLocationManager.GPS_PROVIDER) ||
                    locationManager.isProviderEnabled(AndroidLocationManager.NETWORK_PROVIDER)
        } catch (e: Exception) {
            false
        }

        if (!hasActiveProvider) {
            updateNotification("Lokacijske usluge su isključene")
        }
    }

    private fun handleLocationUpdate(location: Location) {
        if (!isUserLoggedIn()) {
            Log.w(TAG, "⚠️ Korisnik više nije ulogovan, zaustavljam service")
            stopSelf()
            return
        }

        if (shouldSendLocation(location)) {
            val locationDto = LocationDto(
                latitude = location.latitude,
                longitude = location.longitude,
                timestamp = System.currentTimeMillis(),
                accuracy = location.accuracy,
                altitude = if (location.hasAltitude()) location.altitude else null,
                speed = if (location.hasSpeed()) location.speed else null
            )

            serviceScope.launch {
                val success = sendLocationToBackend(locationDto)
                if (success) {
                    lastSentLocation = location
                    lastLocationTime = System.currentTimeMillis()
                }
            }
        } else {
            Log.d(TAG, "⏭️ Preskačem slanje - lokacija se nije dovoljno promenila")
        }
    }

    private fun shouldSendLocation(newLocation: Location): Boolean {
        if (lastSentLocation == null) return true

        val timeSinceLastSent = System.currentTimeMillis() - lastLocationTime
        if (timeSinceLastSent < LOCATION_UPDATE_INTERVAL) {
            val distance = lastSentLocation!!.distanceTo(newLocation)
            return distance >= MIN_DISTANCE_FOR_UPDATE
        }

        return true
    }

    private suspend fun sendLocationToBackend(locationDto: LocationDto): Boolean {
        return try {
            Log.d(TAG, "📤 Šaljem lokaciju na backend...")

            val response = RetrofitClient.locationService.sendLocation(locationDto)

            if (response.isSuccessful) {
                val body = response.body()
                Log.d(TAG, "✅ Lokacija uspešno poslata: ${body?.message}")
                withContext(Dispatchers.Main) {
                    updateNotification("Lokacija ažurirana")
                }
                true
            } else {
                Log.e(TAG, "❌ Greška pri slanju lokacije: ${response.code()} - ${response.message()}")

                if (response.code() == 401) {
                    Log.e(TAG, "🔒 Unauthorized - token je istekao, zaustavljam service")
                    withContext(Dispatchers.Main) {
                        stopSelf()
                    }
                }
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exception pri slanju lokacije: ${e.message}", e)
            false
        }
    }

    private fun checkLocationPermissions(): Boolean {
        return ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
                ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
    }

    private fun isUserLoggedIn(): Boolean {
        val token = prefsManager.getJwtToken()
        val isLoggedIn = !token.isNullOrEmpty()
        if (!isLoggedIn) {
            Log.w(TAG, "⚠️ JWT token nije pronađen u SharedPreferences")
        }
        return isLoggedIn
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Praćenje lokacije",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Periodično ažuriranje vaše lokacije"
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }

            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
            Log.d(TAG, "✅ Notification channel kreiran")
        }
    }

    private fun createNotification(contentText: String): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Meadow - Praćenje lokacije")
            .setContentText(contentText)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
    }

    private fun updateNotification(contentText: String) {
        val notification = createNotification(contentText)
        val notificationManager = getSystemService(NotificationManager::class.java)
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "💀 onDestroy() - Service se gasi")

        try {
            locationManager.removeUpdates(this)
            Log.d(TAG, "✅ Location updates successfully removed")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Greška pri uklanjanju location updates", e)
        }

        serviceScope.cancel()
        Log.d(TAG, "✅ Service scope canceled")
    }
}