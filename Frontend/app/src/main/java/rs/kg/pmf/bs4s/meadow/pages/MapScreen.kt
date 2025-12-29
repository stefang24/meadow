package rs.kg.pmf.bs4s.meadow.pages

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.provider.Settings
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
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.navigation.NavController
import coil.compose.AsyncImage
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import kotlin.math.*

data class NearbyStudent(
    val id: Int,
    val firstName: String,
    val lastName: String,
    val faculty: String,
    val program: String,
    val year: String,
    val profileImageUrl: String?,
    val approximateLatitude: Double,
    val approximateLongitude: Double,
    val approximateDistance: String,
    val interests: List<String>
)

@SuppressLint("MissingPermission")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    navController: NavController
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showFilters by remember { mutableStateOf(false) }
    var selectedStudent by remember { mutableStateOf<NearbyStudent?>(null) }

    var filterActivityType by remember { mutableStateOf<String?>(null) }
    var filterSameFaculty by remember { mutableStateOf(false) }
    var filterSameYear by remember { mutableStateOf(false) }

    var userLocation by remember { mutableStateOf<GeoPoint?>(null) }
    var locationPermissionGranted by remember { mutableStateOf(false) }
    var isLoadingLocation by remember { mutableStateOf(true) }
    var locationError by remember { mutableStateOf<String?>(null) }
    var shouldRetry by remember { mutableStateOf(0) }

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

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (locationError != null || userLocation == null) {
                    shouldRetry++
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val allStudents = remember {
        listOf(
            NearbyStudent(
                id = 1,
                firstName = "Marko",
                lastName = "Petrović",
                faculty = "Prirodno-matematički fakultet",
                program = "Informatika",
                year = "3",
                profileImageUrl = null,
                approximateLatitude = 44.0175,
                approximateLongitude = 20.9124,
                approximateDistance = "~500m",
                interests = listOf("Programiranje", "Učenje", "Kafa")
            ),
            NearbyStudent(
                id = 2,
                firstName = "Ana",
                lastName = "Jovanović",
                faculty = "Prirodno-matematički fakultet",
                program = "Matematika",
                year = "2",
                profileImageUrl = null,
                approximateLatitude = 44.0155,
                approximateLongitude = 20.9104,
                approximateDistance = "~800m",
                interests = listOf("Matematika", "Učenje", "Sport")
            ),
            NearbyStudent(
                id = 3,
                firstName = "Stefan",
                lastName = "Nikolić",
                faculty = "Ekonomski fakultet",
                program = "Ekonomija",
                year = "4",
                profileImageUrl = null,
                approximateLatitude = 44.0185,
                approximateLongitude = 20.9094,
                approximateDistance = "~1.2km",
                interests = listOf("Projekti", "Kafa", "Bioskop")
            ),
            NearbyStudent(
                id = 4,
                firstName = "Jelena",
                lastName = "Đorđević",
                faculty = "Medicinski fakultet",
                program = "Medicina",
                year = "5",
                profileImageUrl = null,
                approximateLatitude = 44.0145,
                approximateLongitude = 20.9134,
                approximateDistance = "~900m",
                interests = listOf("Učenje", "Kafa", "Planinarenje")
            ),
            NearbyStudent(
                id = 5,
                firstName = "Nikola",
                lastName = "Stojanović",
                faculty = "Prirodno-matematički fakultet",
                program = "Elektrotehnički inženjering",
                year = "3",
                profileImageUrl = null,
                approximateLatitude = 44.0195,
                approximateLongitude = 20.9114,
                approximateDistance = "~650m",
                interests = listOf("Projekti", "Učenje", "Sport")
            )
        )
    }

    val filteredStudents = remember(filterActivityType, filterSameFaculty, filterSameYear) {
        allStudents.filter { student ->
            val matchesActivity = filterActivityType == null || student.interests.contains(filterActivityType)
            val matchesFaculty = !filterSameFaculty || student.faculty == "Prirodno-matematički fakultet"
            val matchesYear = !filterSameYear || student.year == "3"

            matchesActivity && matchesFaculty && matchesYear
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

        if (hasFineLocation || hasCoarseLocation) {
            locationPermissionGranted = true
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    LaunchedEffect(locationPermissionGranted, shouldRetry) {
        if (!locationPermissionGranted && shouldRetry == 0) return@LaunchedEffect

        val hasFineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val hasCoarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasFineLocation && !hasCoarseLocation) {
            locationError = "Dozvola za lokaciju nije odobrena"
            isLoadingLocation = false
            return@LaunchedEffect
        }

        locationPermissionGranted = true
        isLoadingLocation = true
        locationError = null

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager

        if (!LocationManagerCompat.isLocationEnabled(locationManager)) {
            locationError = "GPS je isključen"
            isLoadingLocation = false
            return@LaunchedEffect
        }

        try {
            val lastKnownLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                ?: locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)

            if (lastKnownLocation != null) {
                userLocation = GeoPoint(lastKnownLocation.latitude, lastKnownLocation.longitude)
                locationError = null
                isLoadingLocation = false
            } else {
                val locationListener = object : android.location.LocationListener {
                    override fun onLocationChanged(location: Location) {
                        userLocation = GeoPoint(location.latitude, location.longitude)
                        locationError = null
                        isLoadingLocation = false
                        locationManager.removeUpdates(this)
                    }

                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {
                        locationError = "GPS je isključen"
                        isLoadingLocation = false
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) {}
                }

                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locationManager.requestLocationUpdates(
                        LocationManager.GPS_PROVIDER,
                        0L,
                        0f,
                        locationListener,
                        Looper.getMainLooper()
                    )
                } else if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    locationManager.requestLocationUpdates(
                        LocationManager.NETWORK_PROVIDER,
                        0L,
                        0f,
                        locationListener,
                        Looper.getMainLooper()
                    )
                } else {
                    locationError = "Nema dostupnih location providera"
                    isLoadingLocation = false
                }

                kotlinx.coroutines.delay(10000)
                if (userLocation == null) {
                    locationManager.removeUpdates(locationListener)
                    locationError = "Timeout - ne mogu da pronađem lokaciju"
                    isLoadingLocation = false
                }
            }
        } catch (e: Exception) {
            locationError = "Greška: ${e.message}"
            isLoadingLocation = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Studenti u blizini",
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = PurplePrimary,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = { navController.navigateUp() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Nazad",
                            tint = Color.White
                        )
                    }
                },
                actions = {
                    if (userLocation != null) {
                        IconButton(onClick = { showFilters = !showFilters }) {
                            Badge(
                                containerColor = if (filterActivityType != null || filterSameFaculty || filterSameYear)
                                    Color.Red else Color.Transparent
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = "Filteri",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                isLoadingLocation -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            CircularProgressIndicator(color = PurplePrimary)
                            Text(
                                text = "Učitavanje lokacije...",
                                color = Color.Gray,
                                fontSize = 16.sp
                            )
                        }
                    }
                }

                locationError != null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOff,
                                    contentDescription = null,
                                    tint = PurplePrimary,
                                    modifier = Modifier.size(64.dp)
                                )

                                Text(
                                    text = "Lokacija nije dostupna",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )

                                Text(
                                    text = when (locationError) {
                                        "Dozvola za lokaciju nije odobrena" ->
                                            "Aplikacija ne može da prikaže studente u blizini bez dozvole za pristup lokaciji."
                                        "GPS je isključen" ->
                                            "GPS je trenutno isključen na vašem uređaju. Molimo vas uključite lokacijske servise u podešavanjima."
                                        else -> locationError ?: "Nepoznata greška"
                                    },
                                    fontSize = 14.sp,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(Modifier.height(8.dp))

                                when (locationError) {
                                    "Dozvola za lokaciju nije odobrena" -> {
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
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Lock,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Dozvoli pristup lokaciji")
                                        }
                                    }

                                    "GPS je isključen" -> {
                                        Button(
                                            onClick = {
                                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PurplePrimary
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Settings,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Otvori podešavanja")
                                        }
                                    }

                                    else -> {
                                        Button(
                                            onClick = {
                                                shouldRetry++
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PurplePrimary
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text("Pokušaj ponovo")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                userLocation != null -> {
                    OpenStreetMapView(
                        userLocation = userLocation!!,
                        nearbyStudents = filteredStudents,
                        onStudentClick = { student ->
                            selectedStudent = student
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    AnimatedVisibility(
                        visible = showFilters,
                        enter = fadeIn() + slideInVertically(),
                        exit = fadeOut() + slideOutVertically(),
                        modifier = Modifier.align(Alignment.TopCenter)
                    ) {
                        FilterSection(
                            selectedActivityType = filterActivityType,
                            onActivityTypeChange = { filterActivityType = it },
                            sameFacultyEnabled = filterSameFaculty,
                            onSameFacultyChange = { filterSameFaculty = it },
                            sameYearEnabled = filterSameYear,
                            onSameYearChange = { filterSameYear = it },
                            onClearFilters = {
                                filterActivityType = null
                                filterSameFaculty = false
                                filterSameYear = false
                            }
                        )
                    }

                    if (!showFilters) {
                        Card(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White.copy(alpha = 0.95f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = PurplePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = "Zona prikaza: 2km radijus",
                                        fontSize = 13.sp,
                                        color = Color.DarkGray,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        text = "${filteredStudents.size} studenata pronađeno",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }
                    }

                    selectedStudent?.let { student ->
                        StudentDetailCard(
                            student = student,
                            onDismiss = { selectedStudent = null },
                            onViewProfile = {
                                selectedStudent = null
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OpenStreetMapView(
    userLocation: GeoPoint,
    nearbyStudents: List<NearbyStudent>,
    onStudentClick: (NearbyStudent) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    AndroidView(
        factory = { ctx ->
            MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(14.0)
                controller.setCenter(userLocation)

                minZoomLevel = 12.0
                maxZoomLevel = 18.0
                setBuiltInZoomControls(false)

                val circlePoints = createCirclePoints(userLocation, 2000.0)
                val circle = Polygon(this).apply {
                    points = circlePoints
                    fillColor = android.graphics.Color.argb(30, 124, 77, 255)
                    strokeColor = android.graphics.Color.argb(200, 124, 77, 255)
                    strokeWidth = 4f
                    isEnabled = false
                    infoWindow = null
                }
                overlays.add(circle)

                val userMarker = Marker(this).apply {
                    position = userLocation
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    icon = ContextCompat.getDrawable(context, android.R.drawable.ic_menu_mylocation)
                    infoWindow = null
                    setOnMarkerClickListener { _, _ -> false }
                }
                overlays.add(userMarker)

                nearbyStudents.forEach { student ->
                    val markerIcon = createStudentMarkerIcon(student.firstName, student.lastName, context)
                    val marker = Marker(this).apply {
                        position = GeoPoint(student.approximateLatitude, student.approximateLongitude)
                        icon = markerIcon
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                        infoWindow = null
                        setOnMarkerClickListener { _, _ ->
                            onStudentClick(student)
                            true
                        }
                    }
                    overlays.add(marker)
                }
            }
        },
        modifier = modifier,
        update = { mapView ->
            mapView.overlays.clear()

            val circlePoints = createCirclePoints(userLocation, 2000.0)
            val circle = Polygon(mapView).apply {
                points = circlePoints
                fillColor = android.graphics.Color.argb(30, 124, 77, 255)
                strokeColor = android.graphics.Color.argb(200, 124, 77, 255)
                strokeWidth = 4f
                isEnabled = false
                infoWindow = null
            }
            mapView.overlays.add(circle)

            val userMarker = Marker(mapView).apply {
                position = userLocation
                icon = ContextCompat.getDrawable(context, android.R.drawable.ic_menu_mylocation)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                infoWindow = null
                setOnMarkerClickListener { _, _ -> false }
            }
            mapView.overlays.add(userMarker)

            nearbyStudents.forEach { student ->
                val markerIcon = createStudentMarkerIcon(student.firstName, student.lastName, context)
                val marker = Marker(mapView).apply {
                    position = GeoPoint(student.approximateLatitude, student.approximateLongitude)
                    icon = markerIcon
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    infoWindow = null
                    setOnMarkerClickListener { _, _ ->
                        onStudentClick(student)
                        true
                    }
                }
                mapView.overlays.add(marker)
            }
            mapView.invalidate()
        }
    )
}

fun createStudentMarkerIcon(
    firstName: String,
    lastName: String,
    context: android.content.Context
): android.graphics.drawable.BitmapDrawable {
    val size = 120
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    paint.color = PurplePrimary.toArgb()
    canvas.drawCircle(size / 2f, size / 2.5f, size / 3f, paint)

    paint.color = android.graphics.Color.WHITE
    paint.textSize = size / 3.5f
    paint.textAlign = Paint.Align.CENTER
    paint.typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)

    val initials = "${firstName.first()}${lastName.first()}"
    val textBounds = Rect()
    paint.getTextBounds(initials, 0, initials.length, textBounds)

    canvas.drawText(
        initials,
        size / 2f,
        size / 2.5f - textBounds.exactCenterY(),
        paint
    )

    paint.color = PurplePrimary.toArgb()
    val path = android.graphics.Path()
    path.moveTo(size / 2f, size.toFloat())
    path.lineTo(size / 2f - size / 6f, size / 2f + size / 12f)
    path.lineTo(size / 2f + size / 6f, size / 2f + size / 12f)
    path.close()
    canvas.drawPath(path, paint)

    return android.graphics.drawable.BitmapDrawable(context.resources, bitmap)
}

fun createCirclePoints(center: GeoPoint, radiusMeters: Double): List<GeoPoint> {
    val points = mutableListOf<GeoPoint>()
    val earthRadius = 6378137.0
    val numPoints = 64

    for (i in 0 until numPoints) {
        val angle = 2 * PI * i / numPoints
        val dx = radiusMeters * cos(angle)
        val dy = radiusMeters * sin(angle)

        val deltaLat = dy / earthRadius
        val deltaLon = dx / (earthRadius * cos(center.latitude * PI / 180))

        val lat = center.latitude + (deltaLat * 180 / PI)
        val lon = center.longitude + (deltaLon * 180 / PI)

        points.add(GeoPoint(lat, lon))
    }

    return points
}

@Composable
fun FilterSection(
    selectedActivityType: String?,
    onActivityTypeChange: (String?) -> Unit,
    sameFacultyEnabled: Boolean,
    onSameFacultyChange: (Boolean) -> Unit,
    sameYearEnabled: Boolean,
    onSameYearChange: (Boolean) -> Unit,
    onClearFilters: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Filteri pretrage",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                TextButton(onClick = onClearFilters) {
                    Text("Očisti sve", color = PurplePrimary)
                }
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Tip aktivnosti",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedActivityType == "Učenje",
                    onClick = {
                        onActivityTypeChange(if (selectedActivityType == "Učenje") null else "Učenje")
                    },
                    label = { Text("Učenje") },
                    leadingIcon = if (selectedActivityType == "Učenje") {
                        { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                    } else null
                )
                FilterChip(
                    selected = selectedActivityType == "Projekti",
                    onClick = {
                        onActivityTypeChange(if (selectedActivityType == "Projekti") null else "Projekti")
                    },
                    label = { Text("Projekti") },
                    leadingIcon = if (selectedActivityType == "Projekti") {
                        { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                    } else null
                )
                FilterChip(
                    selected = selectedActivityType == "Kafa",
                    onClick = {
                        onActivityTypeChange(if (selectedActivityType == "Kafa") null else "Kafa")
                    },
                    label = { Text("Druženje") },
                    leadingIcon = if (selectedActivityType == "Kafa") {
                        { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                    } else null
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = "Dodatni filteri",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = sameFacultyEnabled,
                    onClick = { onSameFacultyChange(!sameFacultyEnabled) },
                    label = { Text("Isti fakultet") },
                    leadingIcon = if (sameFacultyEnabled) {
                        { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                    } else null
                )
                FilterChip(
                    selected = sameYearEnabled,
                    onClick = { onSameYearChange(!sameYearEnabled) },
                    label = { Text("Ista godina") },
                    leadingIcon = if (sameYearEnabled) {
                        { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) }
                    } else null
                )
            }
        }
    }
}

@Composable
fun StudentDetailCard(
    student: NearbyStudent,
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
                    if (student.profileImageUrl != null) {
                        AsyncImage(
                            model = student.profileImageUrl,
                            contentDescription = "Profilna slika",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Text(
                            text = "${student.firstName.first()}${student.lastName.first()}",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = PurplePrimary
                        )
                    }
                }

                Spacer(Modifier.width(16.dp))

                Column {
                    Text(
                        text = "${student.firstName} ${student.lastName}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = student.faculty,
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "${student.program} • ${student.year}. godina",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = PurplePrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${student.approximateDistance} od vas",
                    fontSize = 14.sp,
                    color = Color.DarkGray
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Interesovanja:",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                student.interests.forEach { interest ->
                    AssistChip(
                        onClick = { },
                        label = { Text(interest, fontSize = 12.sp) }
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