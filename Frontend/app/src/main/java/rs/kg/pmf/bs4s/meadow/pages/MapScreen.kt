package rs.kg.pmf.bs4s.meadow.pages

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.models.LocationDto
import rs.kg.pmf.bs4s.meadow.models.NearbyUserDto
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import kotlin.math.*

private const val TAG = "MapScreen"

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(navController: NavController) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showFilters by remember { mutableStateOf(false) }
    var selectedStudent by remember { mutableStateOf<NearbyUserDto?>(null) }

    var userLocation by remember { mutableStateOf<GeoPoint?>(null) }
    var locationPermissionGranted by remember { mutableStateOf(false) }
    var isLoadingLocation by remember { mutableStateOf(true) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var shouldRetry by remember { mutableStateOf(0) }

    var nearbyUsers by remember { mutableStateOf<List<NearbyUserDto>>(emptyList()) }
    var isLoadingUsers by remember { mutableStateOf(false) }
    var usersError by remember { mutableStateOf<String?>(null) }

    var isScreenActive by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        locationPermissionGranted = granted

        if (!granted) {
            locationError = "Dozvola za lokaciju nije odobrena"
            isLoadingLocation = false
        } else {
            shouldRetry++
        }
    }

    suspend fun sendLocationRealTime(location: GeoPoint): Boolean {
        return try {
            Log.d(TAG, "⚡ [REALTIME] Šaljem lokaciju: ${location.latitude}, ${location.longitude}")

            val locationDto = LocationDto(
                latitude = location.latitude,
                longitude = location.longitude,
                timestamp = System.currentTimeMillis(),
                accuracy = null,
                altitude = null,
                speed = null
            )

            val response = RetrofitClient.locationService.sendLocation(locationDto)

            if (response.isSuccessful && response.body()?.success == true) {
                Log.d(TAG, "✅ [REALTIME] Lokacija poslata")
                true
            } else {
                Log.e(TAG, "❌ [REALTIME] Greška: ${response.code()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ [REALTIME] Exception: ${e.message}", e)
            false
        }
    }

    suspend fun fetchNearbyUsers() {
        if (!isScreenActive) {
            Log.d(TAG, "⏸️ Screen nije aktivan, preskačem fetch")
            return
        }

        isLoadingUsers = true
        usersError = null

        try {
            Log.d(TAG, "🔍 Povlačim nearby korisnike...")
            val response = RetrofitClient.service.getNearbyUsers()

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    nearbyUsers = body.users
                    usersError = null
                    Log.d(TAG, "✅ Pronađeno ${body.users.size} korisnika")
                } else {
                    usersError = body.message
                    nearbyUsers = emptyList()
                    Log.w(TAG, "⚠️ Backend greška: ${body.message}")
                }
            } else {
                usersError = "Greška: ${response.code()}"
                nearbyUsers = emptyList()
                Log.e(TAG, "❌ HTTP greška: ${response.code()}")
            }
        } catch (e: Exception) {
            usersError = "Greška: ${e.message}"
            nearbyUsers = emptyList()
            Log.e(TAG, "❌ Exception", e)
        } finally {
            isLoadingUsers = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    Log.d(TAG, "▶️ [LIFECYCLE] Screen RESUME")
                    Log.d(TAG, "⚡ Aktiviram REAL-TIME tracking (svakih 10s)")
                    isScreenActive = true

                    if (locationError != null || userLocation == null) {
                        shouldRetry++
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    Log.d(TAG, "⏸️ [LIFECYCLE] Screen PAUSE")
                    Log.d(TAG, "⏹️ Deaktiviram REAL-TIME tracking")
                    Log.d(TAG, "ℹ️ Background service nastavlja da radi (svakih 5min)")
                    isScreenActive = false
                }
                else -> {}
            }
        }

        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            Log.d(TAG, "🧹 [LIFECYCLE] Cleanup")
            lifecycleOwner.lifecycle.removeObserver(observer)
            isScreenActive = false
        }
    }

    LaunchedEffect(userLocation, isScreenActive) {
        if (!isScreenActive) {
            Log.d(TAG, "⏹️ [REALTIME] Screen nije aktivan, STOP")
            return@LaunchedEffect
        }

        if (userLocation == null) {
            Log.d(TAG, "⏹️ [REALTIME] Nema lokacije, čekam...")
            return@LaunchedEffect
        }

        Log.d(TAG, "🚀 [REALTIME] Pokrećem update cycle")

        sendLocationRealTime(userLocation!!)
        delay(500)
        fetchNearbyUsers()

        while (isActive && isScreenActive) {
            delay(10000L)

            if (!isScreenActive) {
                Log.d(TAG, "⏹️ [REALTIME] Screen više nije aktivan, BREAK")
                break
            }

            Log.d(TAG, "🔄 [REALTIME] Periodic update (10s)...")
            userLocation?.let { location ->
                sendLocationRealTime(location)
                delay(500)
                fetchNearbyUsers()
            }
        }

        Log.d(TAG, "🛑 [REALTIME] Update cycle završen")
        Log.d(TAG, "ℹ️ Background service nastavlja (svakih 5min)")
    }

    LaunchedEffect(Unit) {
        Configuration.getInstance().userAgentValue = context.packageName

        val hasFineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        locationPermissionGranted = hasFineLocation || hasCoarseLocation

        if (!locationPermissionGranted) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        } else {
            shouldRetry++
        }
    }

    LaunchedEffect(shouldRetry) {
        if (shouldRetry == 0 || !locationPermissionGranted) {
            Log.d(TAG, "⏹️ Nema dozvola ili retry=0")
            return@LaunchedEffect
        }

        isLoadingLocation = true
        locationError = null

        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

            val isGPSEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val isNetworkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            if (!isGPSEnabled && !isNetworkEnabled) {
                locationError = "Uključite GPS ili mrežu"
                isLoadingLocation = false
                Log.e(TAG, "❌ Location services nisu omogućeni")
                return@LaunchedEffect
            }

            val lastKnownLocation: Location? = when {
                isGPSEnabled -> locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                isNetworkEnabled -> locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                else -> null
            }

            if (lastKnownLocation != null) {
                userLocation = GeoPoint(lastKnownLocation.latitude, lastKnownLocation.longitude)
                isLoadingLocation = false
                Log.d(TAG, "✅ Last known location: ${lastKnownLocation.latitude}, ${lastKnownLocation.longitude}")
            } else {
                Log.d(TAG, "⚠️ Last location je null, zahtevam novu")
            }

            val locationListener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    userLocation = GeoPoint(location.latitude, location.longitude)
                    isLoadingLocation = false
                    locationError = null
                    Log.d(TAG, "📍 Nova lokacija: ${location.latitude}, ${location.longitude}")
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                override fun onProviderEnabled(provider: String) {
                    Log.d(TAG, "✅ Provider enabled: $provider")
                }
                override fun onProviderDisabled(provider: String) {
                    Log.w(TAG, "⚠️ Provider disabled: $provider")
                }
            }

            val provider = when {
                isGPSEnabled -> LocationManager.GPS_PROVIDER
                isNetworkEnabled -> LocationManager.NETWORK_PROVIDER
                else -> return@LaunchedEffect
            }

            locationManager.requestLocationUpdates(
                provider,
                10000L,
                10f,
                locationListener
            )

            delay(60000L)
            locationManager.removeUpdates(locationListener)
            Log.d(TAG, "🧹 Location listener cleanup")

        } catch (e: SecurityException) {
            locationError = "Nedostaju dozvole"
            isLoadingLocation = false
            Log.e(TAG, "❌ SecurityException", e)
        } catch (e: Exception) {
            locationError = "Greška: ${e.message}"
            isLoadingLocation = false
            Log.e(TAG, "❌ Exception", e)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (locationPermissionGranted && userLocation != null) {
            MapViewComposable(
                userLocation = userLocation!!,
                nearbyUsers = nearbyUsers,
                onMarkerClick = { user ->
                    selectedStudent = user
                    Log.d(TAG, "🎯 Kliknut marker: ${user.firstName}")
                }
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (isLoadingLocation) {
                        CircularProgressIndicator(color = PurplePrimary)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Učitavam lokaciju...", textAlign = TextAlign.Center)
                    } else if (locationError != null) {
                        Icon(
                            imageVector = Icons.Default.LocationOff,
                            contentDescription = null,
                            tint = Color.Red,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = locationError!!,
                            textAlign = TextAlign.Center,
                            color = Color.Red
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { shouldRetry++ },
                            colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary)
                        ) {
                            Text("Pokušaj ponovo")
                        }
                    }
                }
            }
        }

        if (locationPermissionGranted && userLocation != null) {
            FloatingActionButton(
                onClick = { showFilters = !showFilters },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                containerColor = PurplePrimary
            ) {
                Icon(
                    imageVector = if (showFilters) Icons.Default.Close else Icons.Default.FilterList,
                    contentDescription = "Filteri",
                    tint = Color.White
                )
            }
        }

        AnimatedVisibility(
            visible = isLoadingUsers,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 80.dp),
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically()
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = PurplePrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Tražim korisnike...")
                }
            }
        }

        AnimatedVisibility(
            visible = selectedStudent != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(initialOffsetY = { it }),
            exit = slideOutVertically(targetOffsetY = { it })
        ) {
            selectedStudent?.let { student ->
                StudentDetailCard(
                    student = student,
                    onDismiss = { selectedStudent = null },
                    onViewProfile = {
                        navController.navigate("profile/${student.userId}")
                        selectedStudent = null
                    }
                )
            }
        }
    }
}

@Composable
fun MapViewComposable(
    userLocation: GeoPoint,
    nearbyUsers: List<NearbyUserDto>,
    onMarkerClick: (NearbyUserDto) -> Unit
) {
    AndroidView(
        factory = { context ->
            MapView(context).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(15.0)
                controller.setCenter(userLocation)

                val userMarker = Marker(this).apply {
                    position = userLocation
                    title = "Vi ste ovde"
                    icon = createUserLocationMarker(context)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                }
                overlays.add(userMarker)

                val circle = createCircleOverlay(userLocation, 1000.0, context)
                overlays.add(circle)

                invalidate()
            }
        },
        update = { mapView ->
            mapView.overlays.clear()

            val userMarker = Marker(mapView).apply {
                position = userLocation
                title = "Vi ste ovde"
                icon = createUserLocationMarker(mapView.context)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            }
            mapView.overlays.add(userMarker)

            val circle = createCircleOverlay(userLocation, 1000.0, mapView.context)
            mapView.overlays.add(circle)

            nearbyUsers.forEach { user ->
                val marker = Marker(mapView).apply {
                    position = GeoPoint(user.latitude, user.longitude)
                    title = "${user.firstName ?: ""} ${user.lastName ?: ""}"
                    snippet = "${user.distanceInMeters.toInt()}m od vas"
                    icon = createStudentMarker(mapView.context)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setOnMarkerClickListener { _, _ ->
                        onMarkerClick(user)
                        true
                    }
                }
                mapView.overlays.add(marker)
            }

            mapView.invalidate()
        }
    )
}

private fun createUserLocationMarker(context: Context): android.graphics.drawable.Drawable {
    val size = 80
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val outerPaint = Paint().apply {
        color = PurplePrimary.copy(alpha = 0.2f).toArgb()
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, outerPaint)

    val innerPaint = Paint().apply {
        color = PurplePrimary.toArgb()
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 4f, innerPaint)

    val borderPaint = Paint().apply {
        color = Color.White.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 4f, borderPaint)

    return android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
}

private fun createStudentMarker(context: Context): android.graphics.drawable.Drawable {
    val size = 60
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val paint = Paint().apply {
        color = Color(0xFF9C27B0).toArgb()
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)

    val borderPaint = Paint().apply {
        color = Color.White.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 4f
        isAntiAlias = true
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, borderPaint)

    return android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
}

private fun createCircleOverlay(center: GeoPoint, radiusInMeters: Double, context: Context): Polygon {
    val earthRadius = 6371000.0
    val numPoints = 50
    val points = mutableListOf<GeoPoint>()

    for (i in 0 until numPoints) {
        val angle = 2.0 * Math.PI * i / numPoints
        val dx = radiusInMeters * cos(angle)
        val dy = radiusInMeters * sin(angle)

        val deltaLat = dy / earthRadius
        val deltaLon = dx / (earthRadius * cos(Math.toRadians(center.latitude)))

        val lat = center.latitude + Math.toDegrees(deltaLat)
        val lon = center.longitude + Math.toDegrees(deltaLon)

        points.add(GeoPoint(lat, lon))
    }
    points.add(points[0])

    return Polygon().apply {
        this.points = points
        fillPaint.color = PurplePrimary.copy(alpha = 0.1f).toArgb()
        outlinePaint.color = PurplePrimary.copy(alpha = 0.3f).toArgb()
        outlinePaint.strokeWidth = 3f
    }
}

@Composable
fun StudentDetailCard(
    student: NearbyUserDto,
    onDismiss: () -> Unit,
    onViewProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Detalji studenta",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Zatvori"
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(PurplePrimary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (student.picture != null) {
                        AsyncImage(
                            model = BASE_IMAGE_URL + student.picture,
                            contentDescription = "Profilna slika",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        val initials = "${student.firstName?.firstOrNull() ?: ""}${student.lastName?.firstOrNull() ?: ""}"
                        Text(
                            text = initials,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = PurplePrimary
                        )
                    }
                }

                Spacer(Modifier.width(16.dp))

                Column {
                    Text(
                        text = "${student.firstName ?: ""} ${student.lastName ?: ""}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "${student.distanceInMeters.toInt()}m od vas",
                        fontSize = 14.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onViewProfile,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Vidi profil")
                }

                Button(
                    onClick = { },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PurplePrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Pošalji poziv")
                }
            }
        }
    }
}