package rs.kg.pmf.bs4s.meadow.pages

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.location.Location
import android.location.LocationManager
import android.os.Looper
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

    // ✅ Dodato - tracking za slanje lokacije
    var locationSentSuccessfully by remember { mutableStateOf(false) }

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

    // ✅ NOVA FUNKCIJA - Šalje trenutnu lokaciju na backend
    suspend fun sendCurrentLocationToBackend(location: GeoPoint): Boolean {
        return try {
            Log.d(TAG, "📤 Šaljem lokaciju na backend: lat=${location.latitude}, lon=${location.longitude}")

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
                Log.d(TAG, "✅ Lokacija uspešno poslata na backend")
                true
            } else {
                Log.e(TAG, "❌ Greška pri slanju lokacije: ${response.code()} - ${response.message()}")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Exception pri slanju lokacije: ${e.message}", e)
            false
        }
    }

    // ✅ IZMENJENO - Fetch nearby users (poziva se POSLE slanja lokacije)
    suspend fun fetchNearbyUsers() {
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
                    Log.d(TAG, "✅ Pronađeno ${body.users.size} korisnika u blizini")
                } else {
                    usersError = body.message
                    nearbyUsers = emptyList()
                    Log.w(TAG, "⚠️ Backend vratio grešku: ${body.message}")
                }
            } else {
                usersError = "Greška: ${response.code()}"
                nearbyUsers = emptyList()
                Log.e(TAG, "❌ HTTP greška: ${response.code()}")
            }
        } catch (e: Exception) {
            usersError = "Greška: ${e.message}"
            nearbyUsers = emptyList()
            Log.e(TAG, "❌ Exception pri dohvatanju korisnika", e)
        } finally {
            isLoadingUsers = false
        }
    }

    // ✅ NOVO - Automatsko povlačenje korisnika svakih 10 sekundi
    LaunchedEffect(locationSentSuccessfully) {
        if (!locationSentSuccessfully) return@LaunchedEffect

        // Prvo povuci odmah
        fetchNearbyUsers()

        // Zatim svakih 10 sekundi
        while (isActive) {
            delay(10000L)
            fetchNearbyUsers()
        }
    }

    // ✅ NOVO - Kad se dobije lokacija, ODMAH je pošalji na backend
    LaunchedEffect(userLocation) {
        if (userLocation != null && !locationSentSuccessfully) {
            Log.d(TAG, "🎯 Lokacija dobijena, šaljem na backend...")
            val success = sendCurrentLocationToBackend(userLocation!!)
            locationSentSuccessfully = success

            if (success) {
                Log.d(TAG, "✅ Lokacija poslata, sada povlačim ostale korisnike")
            } else {
                Log.e(TAG, "❌ Slanje lokacije nije uspelo")
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (locationError != null || userLocation == null) {
                    shouldRetry++
                }
                // Reset location sent flag when returning to screen
                locationSentSuccessfully = false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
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
        if (shouldRetry > 0 && locationPermissionGranted) {
            isLoadingLocation = true
            locationError = null
            locationSentSuccessfully = false // Reset kada retry-ujemo

            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

            val hasGPS = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val hasNetwork = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            if (!hasGPS && !hasNetwork) {
                locationError = "Lokacijske usluge su isključene"
                isLoadingLocation = false
                return@LaunchedEffect
            }

            try {
                locationManager.requestSingleUpdate(
                    if (hasGPS) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER,
                    { location: Location ->
                        userLocation = GeoPoint(location.latitude, location.longitude)
                        isLoadingLocation = false
                        locationError = null
                        Log.d(TAG, "📍 Lokacija dobijena: ${location.latitude}, ${location.longitude}")
                    },
                    Looper.getMainLooper()
                )

                delay(10000L)
                if (userLocation == null) {
                    locationError = "Nije moguće dobiti lokaciju"
                    isLoadingLocation = false
                }
            } catch (e: SecurityException) {
                locationError = "Greška pri pristupanju lokaciji"
                isLoadingLocation = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Mapa", fontWeight = FontWeight.Bold)
                        Text(
                            text = when {
                                !locationSentSuccessfully && userLocation != null -> "Ažuriram lokaciju..."
                                isLoadingUsers -> "Učitavanje..."
                                nearbyUsers.isEmpty() -> "Nema korisnika u blizini"
                                else -> "${nearbyUsers.size} ${if (nearbyUsers.size == 1) "korisnik" else "korisnika"} u blizini"
                            },
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showFilters = !showFilters }) {
                        Icon(
                            imageVector = if (showFilters) Icons.Default.Close else Icons.Default.FilterList,
                            contentDescription = if (showFilters) "Zatvori filtere" else "Otvori filtere"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PurplePrimary,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                !locationPermissionGranted -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOff,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = Color.Gray
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "Dozvola za lokaciju nije odobrena",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Omogućite pristup lokaciji da biste videli korisnike u blizini",
                                fontSize = 14.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION
                                        )
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PurplePrimary
                                )
                            ) {
                                Text("Omogući pristup")
                            }
                        }
                    }
                }
                isLoadingLocation -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator(color = PurplePrimary)
                            Spacer(Modifier.height(16.dp))
                            Text("Dohvatanje lokacije...")
                        }
                    }
                }
                locationError != null && userLocation == null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = Color.Red
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = locationError!!,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { shouldRetry++ },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PurplePrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Pokušaj ponovo")
                            }
                        }
                    }
                }
                userLocation != null -> {
                    MapViewComposable(
                        userLocation = userLocation!!,
                        nearbyUsers = nearbyUsers,
                        onMarkerClick = { user ->
                            selectedStudent = user
                        }
                    )

                    // ✅ NOVO - Prikaz statusa slanja lokacije
                    if (!locationSentSuccessfully) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFFFF9C4)
                                ),
                                elevation = CardDefaults.cardElevation(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = PurplePrimary
                                    )
                                    Text("Ažuriram vašu lokaciju...")
                                }
                            }
                        }
                    }

                    if (isLoadingUsers && locationSentSuccessfully) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Color.White
                                ),
                                elevation = CardDefaults.cardElevation(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = PurplePrimary
                                    )
                                    Text("Ažuriranje...")
                                }
                            }
                        }
                    }

                    if (usersError != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = Color(0xFFFFEBEE)
                                ),
                                elevation = CardDefaults.cardElevation(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ErrorOutline,
                                        contentDescription = null,
                                        tint = Color.Red,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = usersError!!,
                                        color = Color.Red,
                                        fontSize = 14.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedStudent != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                selectedStudent?.let { student ->
                    StudentDetailCard(
                        student = student,
                        onDismiss = { selectedStudent = null },
                        onViewProfile = {
                            selectedStudent = null
                        }
                    )
                }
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
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                overlays.add(userMarker)

                val circle = createCircleOverlay(userLocation, 1000.0, context)
                overlays.add(circle)

                nearbyUsers.forEach { user ->
                    val marker = Marker(this).apply {
                        position = GeoPoint(user.latitude, user.longitude)
                        title = "${user.firstName} ${user.lastName}"
                        snippet = "${user.distanceInMeters.toInt()}m od vas"
                        icon = createStudentMarker(context)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        setOnMarkerClickListener { _, _ ->
                            onMarkerClick(user)
                            true
                        }
                    }
                    overlays.add(marker)
                }

                invalidate()
            }
        },
        modifier = Modifier.fillMaxSize(),
        update = { mapView ->
            mapView.overlays.clear()

            val userMarker = Marker(mapView).apply {
                position = userLocation
                title = "Vi ste ovde"
                icon = createUserLocationMarker(mapView.context)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            mapView.overlays.add(userMarker)

            val circle = createCircleOverlay(userLocation, 1000.0, mapView.context)
            mapView.overlays.add(circle)

            nearbyUsers.forEach { user ->
                val marker = Marker(mapView).apply {
                    position = GeoPoint(user.latitude, user.longitude)
                    title = "${user.firstName} ${user.lastName}"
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