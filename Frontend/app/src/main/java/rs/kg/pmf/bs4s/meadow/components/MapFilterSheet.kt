package rs.kg.pmf.bs4s.meadow.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.kg.pmf.bs4s.meadow.models.*
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import kotlin.math.roundToInt
import androidx.compose.ui.unit.dp
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapFilterSheet(
    metadata: NearbyUsersFilterMetadata,
    filterState: MapFilterState,
    onFilterChange: (MapFilterState) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(FilterTab.BASICS) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Filteri",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (filterState.isActive()) {
                        TextButton(onClick = { onFilterChange(filterState.reset()) }) {
                            Text("Resetuj", color = PurplePrimary, fontWeight = FontWeight.Medium)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Zatvori")
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Tab selector
            ScrollableTabRow(
                selectedTabIndex = selectedTab.ordinal,
                edgePadding = 0.dp,
                indicator = {},
                divider = {}
            ) {
                FilterTab.entries.forEach { tab ->
                    FilterTabItem(
                        tab = tab,
                        selected = selectedTab == tab,
                        filterState = filterState,
                        onClick = { selectedTab = tab }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Filter content
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(450.dp)
            ) {
                when (selectedTab) {
                    FilterTab.BASICS -> BasicFilters(
                        metadata = metadata,
                        filterState = filterState,
                        onFilterChange = onFilterChange
                    )
                    FilterTab.ACADEMIC -> AcademicFilters(
                        metadata = metadata,
                        filterState = filterState,
                        onFilterChange = onFilterChange
                    )
                    FilterTab.INTERESTS -> InterestsFilters(
                        metadata = metadata,
                        filterState = filterState,
                        onFilterChange = onFilterChange
                    )
                    FilterTab.DISTANCE -> DistanceFilter(
                        filterState = filterState,
                        onFilterChange = onFilterChange
                    )
                }
            }
        }
    }
}

enum class FilterTab(val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    BASICS("Osnovno", Icons.Default.Person),
    ACADEMIC("Akademsko", Icons.Default.School),
    INTERESTS("Interesovanja", Icons.Default.Favorite),
    DISTANCE("Distanca", Icons.Default.NearMe)
}

@Composable
fun FilterTabItem(
    tab: FilterTab,
    selected: Boolean,
    filterState: MapFilterState,
    onClick: () -> Unit
) {
    val hasActiveFilters = when (tab) {
        FilterTab.BASICS -> filterState.cities.isNotEmpty() || filterState.genders.isNotEmpty() || filterState.studyLevels.isNotEmpty()
        FilterTab.ACADEMIC -> filterState.universityIds.isNotEmpty() || filterState.facultyIds.isNotEmpty()
        FilterTab.INTERESTS -> filterState.interestIds.isNotEmpty()
        FilterTab.DISTANCE -> filterState.maxDistance < 1000.0
    }

    Tab(
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .background(
                color = if (selected) PurplePrimary else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = if (selected) Color.White else Color.Gray
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = tab.title,
                color = if (selected) Color.White else Color.Gray,
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
            )
            if (hasActiveFilters) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = if (selected) Color.White else PurplePrimary,
                            shape = RoundedCornerShape(50)
                        )
                )
            }
        }
    }
}

@Composable
fun BasicFilters(
    metadata: NearbyUsersFilterMetadata,
    filterState: MapFilterState,
    onFilterChange: (MapFilterState) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // City
        if (metadata.availableCities.isNotEmpty()) {
            item {
                FilterSectionHeader("Grad", filterState.cities.size)
            }
            items(metadata.availableCities) { city ->
                FilterCheckboxItem(
                    label = city,
                    checked = city in filterState.cities,
                    onCheckedChange = { onFilterChange(filterState.toggleCity(city)) }
                )
            }
        }

        // Gender
        if (metadata.availableGenders.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(12.dp))
                FilterSectionHeader("Pol", filterState.genders.size)
            }
            items(metadata.availableGenders) { gender ->
                FilterCheckboxItem(
                    label = gender,
                    checked = gender in filterState.genders,
                    onCheckedChange = { onFilterChange(filterState.toggleGender(gender)) }
                )
            }
        }

        // Study Level
        if (metadata.availableStudyLevels.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(12.dp))
                FilterSectionHeader("Nivo studija", filterState.studyLevels.size)
            }
            items(metadata.availableStudyLevels) { level ->
                FilterCheckboxItem(
                    label = level,
                    checked = level in filterState.studyLevels,
                    onCheckedChange = { onFilterChange(filterState.toggleStudyLevel(level)) }
                )
            }
        }
    }
}

@Composable
fun AcademicFilters(
    metadata: NearbyUsersFilterMetadata,
    filterState: MapFilterState,
    onFilterChange: (MapFilterState) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Universities
        if (metadata.availableUniversities.isNotEmpty()) {
            item {
                FilterSectionHeader("Univerzitet", filterState.universityIds.size)
            }
            items(metadata.availableUniversities) { university ->
                FilterCheckboxItem(
                    label = "${university.name} (${university.userCount})",
                    checked = university.id in filterState.universityIds,
                    onCheckedChange = { onFilterChange(filterState.toggleUniversity(university.id)) }
                )
            }
        }

        // Faculties
        if (metadata.availableFaculties.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(12.dp))
                FilterSectionHeader("Fakultet", filterState.facultyIds.size)
            }
            items(metadata.availableFaculties) { faculty ->
                FilterCheckboxItem(
                    label = "${faculty.name} (${faculty.userCount})",
                    checked = faculty.id in filterState.facultyIds,
                    onCheckedChange = { onFilterChange(filterState.toggleFaculty(faculty.id)) }
                )
            }
        }
    }
}

@Composable
fun InterestsFilters(
    metadata: NearbyUsersFilterMetadata,
    filterState: MapFilterState,
    onFilterChange: (MapFilterState) -> Unit
) {
    val groupedInterests = metadata.availableInterests.groupBy { it.category }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        groupedInterests.forEach { (category, interests) ->
            item {
                val categoryCount = interests.count { it.id in filterState.interestIds }
                if (category != groupedInterests.keys.first()) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
                FilterSectionHeader(category, categoryCount)
            }
            items(interests) { interest ->
                FilterCheckboxItem(
                    label = "${interest.name} (${interest.userCount})",
                    checked = interest.id in filterState.interestIds,
                    onCheckedChange = { onFilterChange(filterState.toggleInterest(interest.id)) }
                )
            }
        }
    }
}

@Composable
fun DistanceFilter(
    filterState: MapFilterState,
    onFilterChange: (MapFilterState) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "Maksimalna distanca",
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp
        )

        Text(
            text = if (filterState.maxDistance >= 1000) {
                "${(filterState.maxDistance / 1000).roundToInt()} km"
            } else {
                "${filterState.maxDistance.roundToInt()} m"
            },
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            color = PurplePrimary
        )

        Slider(
            value = filterState.maxDistance.toFloat(),
            onValueChange = { onFilterChange(filterState.updateMaxDistance(it.toDouble())) },
            valueRange = 100f..1000f,
            steps = 48,
            colors = SliderDefaults.colors(
                thumbColor = PurplePrimary,
                activeTrackColor = PurplePrimary,
                inactiveTrackColor = PurplePrimary.copy(alpha = 0.3f)
            )
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("100m", fontSize = 12.sp, color = Color.Gray)
            Text("1km", fontSize = 12.sp, color = Color.Gray)
        }

        HorizontalDivider()

        Text(
            text = "Brzi izbor",
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = Color.Gray
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(100.0, 250.0, 500.0, 1000.0).forEach { distance ->
                FilterChip(
                    selected = filterState.maxDistance == distance,
                    onClick = { onFilterChange(filterState.updateMaxDistance(distance)) },
                    label = {
                        Text(
                            text = if (distance >= 1000) "${(distance / 1000).toInt()} km" else "${distance.toInt()} m",
                            fontSize = 14.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PurplePrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }
    }
}

@Composable
fun FilterSectionHeader(title: String, activeCount: Int = 0) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
        if (activeCount > 0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PurplePrimary.copy(alpha = 0.15f)
            ) {
                Text(
                    text = "$activeCount",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = PurplePrimary
                )
            }
        }
    }
}

@Composable
fun FilterCheckboxItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = PurplePrimary,
                uncheckedColor = Color.Gray
            )
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f)
        )
    }
}