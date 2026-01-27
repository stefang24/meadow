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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.BASE_IMAGE_URL
import rs.kg.pmf.bs4s.meadow.components.MapFilterSheet
import rs.kg.pmf.bs4s.meadow.models.*
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import rs.kg.pmf.bs4s.meadow.Views.MeetingsListViewModel
import rs.kg.pmf.bs4s.meadow.Views.MeetingsListViewModelFactory
import rs.kg.pmf.bs4s.meadow.components.MeetingInviteDialog
import rs.kg.pmf.bs4s.meadow.config.Routes
import kotlin.math.*

private fun getImageUrl(picture: String?): String? {
    if (picture.isNullOrBlank()) return null
    return if (picture.startsWith("http://") || picture.startsWith("https://")) {
        picture
    } else {
        "$BASE_IMAGE_URL$picture"
    }
}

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

    var allNearbyUsers by remember { mutableStateOf<List<NearbyUserDto>>(emptyList()) }
    var filterMetadata by remember { mutableStateOf<NearbyUsersFilterMetadata?>(null) }
    var filterState by remember { mutableStateOf(MapFilterState()) }

    var isLoadingUsers by remember { mutableStateOf(false) }
    var usersError by remember { mutableStateOf<String?>(null) }

    var isScreenActive by remember { mutableStateOf(false) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var userToInvite by remember { mutableStateOf<NearbyUserDto?>(null) }
    var inviteError by remember { mutableStateOf<String?>(null) }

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

// ✅ CHANGED: Use state for available meetings instead of ViewModel
    var availableMeetings by remember { mutableStateOf<List<MeetingResponse>>(emptyList()) }
    var isLoadingMeetings by remember { mutableStateOf(false) }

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
            Log.d(TAG, "⸻ Screen nije aktivan, preskačem fetch")
            return
        }

        isLoadingUsers = true
        usersError = null

        try {
            Log.d(TAG, "📍 Povlačim nearby korisnike sa filterima...")

            val response = RetrofitClient.service.getNearbyUsers(
                cities = if (filterState.cities.isNotEmpty()) filterState.cities.toList() else null,
                genders = if (filterState.genders.isNotEmpty()) filterState.genders.toList() else null,
                studyLevels = if (filterState.studyLevels.isNotEmpty()) filterState.studyLevels.toList() else null,
                universityIds = if (filterState.universityIds.isNotEmpty()) filterState.universityIds.toList() else null,
                facultyIds = if (filterState.facultyIds.isNotEmpty()) filterState.facultyIds.toList() else null,
                interestIds = if (filterState.interestIds.isNotEmpty()) filterState.interestIds.toList() else null,
                maxDistanceInMeters = if (filterState.maxDistance < 1000.0) filterState.maxDistance else null
            )

            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                if (body.success) {
                    allNearbyUsers = body.users
                    filterMetadata = body.filterMetadata
                    usersError = null
                    Log.d(TAG, "✅ Pronađeno ${body.users.size} korisnika (nakon filtriranja)")
                } else {
                    usersError = body.message
                    allNearbyUsers = emptyList()
                    Log.w(TAG, "⚠️ Backend greška: ${body.message}")
                }
            } else {
                usersError = "Greška: ${response.code()}"
                allNearbyUsers = emptyList()
                Log.e(TAG, "❌ HTTP greška: ${response.code()}")
            }
        } catch (e: Exception) {
            usersError = "Greška: ${e.message}"
            allNearbyUsers = emptyList()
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
                    Log.d(TAG, "⸻ [LIFECYCLE] Screen PAUSE")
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
            Log.d(TAG, "⏹️ [REALTIME] Nema lokacije, STOP")
            return@LaunchedEffect
        }

        Log.d(TAG, "⚡ [REALTIME] Pokrećem petlju (svakih 10s)")

        while (isActive && isScreenActive) {
            val currentLoc = userLocation
            if (currentLoc != null) {
                val sent = sendLocationRealTime(currentLoc)
                if (sent) {
                    Log.d(TAG, "✅ [REALTIME] Lokacija poslata, čekam 10s...")
                } else {
                    Log.e(TAG, "❌ [REALTIME] Slanje neuspešno, čekam 10s pre retry...")
                }
            }
            delay(10_000)
        }

        Log.d(TAG, "⏹️ [REALTIME] Petlja zaustavljena")
    }

    LaunchedEffect(userLocation, isScreenActive) {
        if (isScreenActive && userLocation != null) {
            Log.d(TAG, "🔄 Inicijalni fetch nearby users")
            fetchNearbyUsers()

            while (isActive && isScreenActive) {
                delay(30_000)
                Log.d(TAG, "🔄 Periodični refresh nearby users")
                fetchNearbyUsers()
            }
        }
    }

    LaunchedEffect(filterState) {
        if (isScreenActive) {
            delay(300)
            Log.d(TAG, "🔍 Filteri promenjeni, refetch users")
            fetchNearbyUsers()
        }
    }

    LaunchedEffect(shouldRetry) {
        if (shouldRetry == 0) return@LaunchedEffect

        Log.d(TAG, "📍 [LOCATION] Pokušavam dobiti lokaciju (retry=$shouldRetry)")
        isLoadingLocation = true
        locationError = null

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "❌ [LOCATION] Nema dozvola")
            locationError = "Nema dozvole za lokaciju"
            isLoadingLocation = false
            return@LaunchedEffect
        }

        try {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

            val isGpsEnabled = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
            val isNetworkEnabled = locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)

            if (!isGpsEnabled && !isNetworkEnabled) {
                Log.w(TAG, "⚠️ [LOCATION] GPS i Network isključeni")
                locationError = "Molimo uključite GPS ili mobilne podatke"
                isLoadingLocation = false
                return@LaunchedEffect
            }

            var locationObtained = false

            val locationListener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (!locationObtained) {
                        locationObtained = true
                        val geoPoint = GeoPoint(location.latitude, location.longitude)
                        userLocation = geoPoint
                        locationError = null
                        isLoadingLocation = false
                        Log.d(TAG, "✅ [LOCATION] Lokacija dobijena: $geoPoint")
                        locationManager.removeUpdates(this)
                    }
                }

                override fun onProviderEnabled(provider: String) {
                    Log.d(TAG, "📍 Provider enabled: $provider")
                }

                override fun onProviderDisabled(provider: String) {
                    Log.d(TAG, "📍 Provider disabled: $provider")
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
            }

            if (isGpsEnabled) {
                Log.d(TAG, "📍 [LOCATION] Tražim lokaciju preko GPS...")
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    0L,
                    0f,
                    locationListener
                )
            }

            if (isNetworkEnabled) {
                Log.d(TAG, "📍 [LOCATION] Tražim lokaciju preko Network...")
                locationManager.requestLocationUpdates(
                    LocationManager.NETWORK_PROVIDER,
                    0L,
                    0f,
                    locationListener
                )
            }

            delay(8000)

            if (!locationObtained) {
                Log.w(TAG, "⏱️ [LOCATION] Timeout, koristim last known")
                locationManager.removeUpdates(locationListener)

                val lastKnownGps = if (isGpsEnabled) {
                    locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                } else null

                val lastKnownNetwork = if (isNetworkEnabled) {
                    locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                } else null

                val bestLocation = when {
                    lastKnownGps != null && lastKnownNetwork != null -> {
                        if (lastKnownGps.time > lastKnownNetwork.time) lastKnownGps else lastKnownNetwork
                    }
                    lastKnownGps != null -> lastKnownGps
                    lastKnownNetwork != null -> lastKnownNetwork
                    else -> null
                }

                if (bestLocation != null) {
                    val geoPoint = GeoPoint(bestLocation.latitude, bestLocation.longitude)
                    userLocation = geoPoint
                    locationError = null
                    isLoadingLocation = false
                    Log.d(TAG, "✅ [LOCATION] Last known lokacija: $geoPoint")
                } else {
                    Log.e(TAG, "❌ [LOCATION] Ni last known lokacija nije dostupna")
                    locationError = "Ne mogu dobiti lokaciju. Pokušajte ponovo."
                    isLoadingLocation = false
                }
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "❌ [LOCATION] SecurityException", e)
            locationError = "Nema dozvole za lokaciju"
            isLoadingLocation = false
        } catch (e: Exception) {
            Log.e(TAG, "❌ [LOCATION] Exception", e)
            locationError = "Greška: ${e.message}"
            isLoadingLocation = false
        }
    }

    LaunchedEffect(Unit) {
        Configuration.getInstance().userAgentValue = context.packageName

        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            locationPermissionGranted = true
            shouldRetry++
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Load available meetings when user is selected
        LaunchedEffect(userToInvite) {
            if (userToInvite != null) {
                isLoadingMeetings = true
                try {
                    val response = RetrofitClient.meetingsApi.getMeetingsAvailableForInvite(userToInvite!!.userId)
                    if (response.isSuccessful && response.body() != null) {
                        availableMeetings = response.body()!!
                    }
                } catch (e: Exception) {
                    Log.e("MapScreen", "Error loading available meetings", e)
                } finally {
                    isLoadingMeetings = false
                }
            }
        }


    Box(modifier = Modifier.fillMaxSize()) {
        if (isLoadingLocation) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(
                    color = PurplePrimary,
                    modifier = Modifier.size(60.dp),
                    strokeWidth = 6.dp
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = "Učitavanje lokacije...",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Gray
                )
            }
        } else if (locationError != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOff,
                    contentDescription = null,
                    modifier = Modifier.size(80.dp),
                    tint = Color.Gray
                )
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    text = locationError!!,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    color = Color.Gray
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = { shouldRetry++ },
                    colors = ButtonDefaults.buttonColors(containerColor = PurplePrimary),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Pokušaj ponovo")
                }
            }
        } else if (userLocation != null) {
            AndroidView(
                factory = { ctx ->
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(15.0)
                        controller.setCenter(userLocation)

                        val userMarker = Marker(this).apply {
                            position = userLocation
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            icon = createUserMarker(ctx)
                            title = "Vi ste ovde"
                        }
                        overlays.add(userMarker)

                        val circle = createCircleOverlay(userLocation!!, filterState.maxDistance, ctx)
                        overlays.add(circle)

                        allNearbyUsers.forEach { student ->
                            val studentMarker = Marker(this).apply {
                                position = GeoPoint(student.latitude, student.longitude)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                icon = createStudentMarker(ctx)
                                title = "${student.firstName} ${student.lastName}"
                                setOnMarkerClickListener { marker, _ ->
                                    selectedStudent = student
                                    true
                                }
                            }
                            overlays.add(studentMarker)
                        }
                    }
                },
                update = { mapView ->
                    mapView.overlays.clear()

                    val userMarker = Marker(mapView).apply {
                        position = userLocation
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        icon = createUserMarker(context)
                        title = "Vi ste ovde"
                    }
                    mapView.overlays.add(userMarker)

                    val circle = createCircleOverlay(userLocation!!, filterState.maxDistance, context)
                    mapView.overlays.add(circle)

                    allNearbyUsers.forEach { student ->
                        val studentMarker = Marker(mapView).apply {
                            position = GeoPoint(student.latitude, student.longitude)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                            icon = createStudentMarker(context)
                            title = "${student.firstName} ${student.lastName}"
                            setOnMarkerClickListener { marker, _ ->
                                selectedStudent = student
                                true
                            }
                        }
                        mapView.overlays.add(studentMarker)
                    }

                    mapView.invalidate()
                },
                modifier = Modifier.fillMaxSize()
            )

            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FloatingActionButton(
                    onClick = { showFilters = true },
                    containerColor = if (filterState.isActive()) PurplePrimary else Color.White,
                    contentColor = if (filterState.isActive()) Color.White else PurplePrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filteri"
                        )
                        if (filterState.isActive()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(8.dp)
                                    .background(Color.White, CircleShape)
                            )
                        }
                    }
                }

                FloatingActionButton(
                    onClick = { shouldRetry++ },
                    containerColor = Color.White,
                    contentColor = PurplePrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Moja lokacija"
                    )
                }
            }

            if (isLoadingUsers) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = PurplePrimary,
                                strokeWidth = 3.dp
                            )
                            Text(
                                text = "Učitavam korisnike...",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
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
                            navController.navigate(Routes.profile(student.userId))
                        },
                        onInviteClick = { // ✅ ADDED
                            userToInvite = selectedStudent
                            showInviteDialog = true
                        },
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
    }

    if (showFilters && filterMetadata != null) {
        MapFilterSheet(
            metadata = filterMetadata!!,
            filterState = filterState,
            onFilterChange = { newState ->
                filterState = newState
            },
            onDismiss = { showFilters = false }
        )
    }

    if (showInviteDialog && userToInvite != null) {
        val coroutineScope = rememberCoroutineScope()
        MeetingInviteDialog(
            userId = userToInvite!!.userId,
            userName = "${userToInvite!!.firstName} ${userToInvite!!.lastName}",
            userPicture = userToInvite!!.picture,
            meetings = availableMeetings, // ✅ CHANGED: Use filtered list
            isLoading = isLoadingMeetings, // ✅ CHANGED: Use loading state
            error = inviteError,
            onDismiss = {
                showInviteDialog = false
                userToInvite = null
                inviteError = null
                availableMeetings = emptyList() // ✅ ADDED: Clear list
            },
            onInviteToMeeting = { meetingId ->
                coroutineScope.launch {
                    try {
                        val response = RetrofitClient.meetingsApi.inviteUsers(
                            meetingId,
                            InviteUsersRequest(listOf(userToInvite!!.userId))
                        )
                        if (response.isSuccessful) {
                            showInviteDialog = false
                            userToInvite = null
                            inviteError = null
                            availableMeetings = emptyList()
                            // TODO: Show success toast/snackbar
                        } else {
                            inviteError = "Greška pri slanju pozivnice"
                        }
                    } catch (e: Exception) {
                        inviteError = e.message ?: "Greška"
                    }
                }
            }
        )
    }
}

private fun createUserMarker(context: Context): android.graphics.drawable.Drawable {
    val size = 80
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val paint = Paint().apply {
        color = PurplePrimary.toArgb()
        style = Paint.Style.FILL
        isAntiAlias = true
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)

    val borderPaint = Paint().apply {
        color = Color.White.toArgb()
        style = Paint.Style.STROKE
        strokeWidth = 6f
        isAntiAlias = true
    }
    canvas.drawCircle(size / 2f, size / 2f, size / 2f, borderPaint)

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
    onInviteClick: () -> Unit, // ✅ ADDED
    modifier: Modifier = Modifier
){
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
                            model = getImageUrl(student.picture),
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

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${student.firstName ?: ""} ${student.lastName ?: ""}".trim(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "${student.distanceInMeters.toInt()}m od vas",
                        fontSize = 14.sp,
                        color = Color.Gray,
                        maxLines = 1
                    )
                    student.universityName?.let {
                        Text(
                            text = it,
                            fontSize = 12.sp,
                            color = Color.Gray,
                            maxLines = 2
                        )
                    }
                }
            }

            if (student.interests.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Interesovanja:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.Gray
                )
                Spacer(Modifier.height(4.dp))
                // Prikazujemo do 6 interesovanja u 2 reda po 3
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Prvi red - do 3 interesovanja
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        student.interests.take(3).forEach { interest ->
                            SuggestionChip(
                                onClick = {},
                                label = {
                                    Text(
                                        text = interest.name,
                                        fontSize = 11.sp,
                                        maxLines = 1
                                    )
                                },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = PurplePrimary.copy(alpha = 0.1f),
                                    labelColor = PurplePrimary
                                )
                            )
                        }
                    }
                    // Drugi red - sledeća 3 ili +broj
                    if (student.interests.size > 3) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            student.interests.drop(3).take(3).forEach { interest ->
                                SuggestionChip(
                                    onClick = {},
                                    label = {
                                        Text(
                                            text = interest.name,
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    },
                                    colors = SuggestionChipDefaults.suggestionChipColors(
                                        containerColor = PurplePrimary.copy(alpha = 0.1f),
                                        labelColor = PurplePrimary
                                    )
                                )
                            }
                            if (student.interests.size > 6) {
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text("+${student.interests.size - 6}", fontSize = 11.sp) }
                                )
                            }
                        }
                    }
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
                    onClick = onInviteClick,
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