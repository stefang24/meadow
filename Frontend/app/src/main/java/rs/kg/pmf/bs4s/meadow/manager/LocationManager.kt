package rs.kg.pmf.bs4s.meadow.managers

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager as AndroidLocationManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.Services.LocationTrackingService

/**
 Provera dozvola za lokaciju
 Pokretanje/zaustavljanje LocationTrackingService-a
 Automatsko pokretanje kada se korisnik uloguje
 Automatsko zaustavljanje kada se korisnik izloguje
 */
object LocationManager {

    private const val TAG = "LocationManager"
    const val LOCATION_PERMISSION_REQUEST_CODE = 1001

    private var isServiceRunning = false

    /**
     * Proveri da li aplikacija ima dozvole za lokaciju
     */
    fun hasLocationPermissions(context: Context): Boolean {
        val hasFineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return hasFineLocation || hasCoarseLocation
    }

    /**
     * Proveri da li su location services (GPS/Network) omogućeni na uređaju
     */
    fun areLocationServicesEnabled(context: Context): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as AndroidLocationManager

        return try {
            val isGPSEnabled = locationManager.isProviderEnabled(AndroidLocationManager.GPS_PROVIDER)
            val isNetworkEnabled = locationManager.isProviderEnabled(AndroidLocationManager.NETWORK_PROVIDER)

            isGPSEnabled || isNetworkEnabled
        } catch (e: Exception) {
            Log.e(TAG, "Greška pri proveri location services", e)
            false
        }
    }

//    dozvole
    fun requestLocationPermissions(activity: Activity) {
        Log.d(TAG, "📋 Tražim dozvole za lokaciju...")

        ActivityCompat.requestPermissions(
            activity,
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            LOCATION_PERMISSION_REQUEST_CODE
        )
    }

    /**
     * Pokreni praćenje lokacije
     * Automatski proverava da li je korisnik ulogovan i ima dozvole
     */
    fun startLocationTracking(context: Context) {
        Log.d(TAG, "▶️ startLocationTracking() pozvan")

        // Proveri da li je korisnik ulogovan
        val prefs = SharedPreferencesManager(context.applicationContext)
        val isLoggedIn = !prefs.getJwtToken().isNullOrEmpty()

        if (!isLoggedIn) {
            Log.w(TAG, "⚠️ Korisnik nije ulogovan - ne pokrećem praćenje lokacije")
            return
        }

        // Proveri dozvole za lokaciju
        if (!hasLocationPermissions(context)) {
            Log.w(TAG, "⚠️ Nema dozvole za lokaciju - ne mogu da pokrenem praćenje")
            return
        }

        // Proveri da li su location services omogućeni
        if (!areLocationServicesEnabled(context)) {
            Log.w(TAG, "⚠️ Location services nisu omogućeni na uređaju")
        }

        // Pokreni service ako već nije pokrenut
        if (!isServiceRunning) {
            Log.d(TAG, "🚀 Pokrećem LocationTrackingService")
            LocationTrackingService.start(context)
            isServiceRunning = true
        } else {
            Log.d(TAG, "ℹ️ LocationTrackingService je već pokrenut")
        }
    }


    fun stopLocationTracking(context: Context) {
        if (isServiceRunning) {
            Log.d(TAG, "🛑 Zaustavljam LocationTrackingService")
            LocationTrackingService.stop(context)
            isServiceRunning = false
        } else {
            Log.d(TAG, "ℹ️ LocationTrackingService nije pokrenut")
        }
    }


    fun onUserLoggedIn(context: Context) {
        Log.d(TAG, "✅ Korisnik se ulogovao - pokrećem praćenje lokacije")
        startLocationTracking(context)
    }

    fun onUserLoggedOut(context: Context) {
        Log.d(TAG, "🔓 Korisnik se izlogovao - zaustavljam praćenje lokacije")
        stopLocationTracking(context)
    }


//      Pozovi ovu funkciju kada korisnik odgovori na request za dozvole

    fun handlePermissionResult(
        requestCode: Int,
        grantResults: IntArray,
        context: Context
    ) {
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "✅ Dozvole za lokaciju odobrene - pokrećem tracking")

                if (!areLocationServicesEnabled(context)) {
                    Log.w(TAG, "⚠️ Location services nisu omogućeni - obavesti korisnika")
                }

                startLocationTracking(context)
            } else {
                Log.w(TAG, "⚠️ Dozvole za lokaciju odbijene")
            }
        }
    }

//    provera da li je service aktivan
    fun isTrackingActive(): Boolean = isServiceRunning
}