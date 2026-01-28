package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.kg.pmf.bs4s.meadow.Views.FilterType
import rs.kg.pmf.bs4s.meadow.Views.SearchViewModel
import rs.kg.pmf.bs4s.meadow.ui.theme.*

@Composable
fun FilterSection(
    viewModel: SearchViewModel,
    onFiltersApplied: () -> Unit = {}
) {
    val lookups by viewModel.lookupsState.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val filters = uiState.pendingFilters

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Search by Name TextField
        OutlinedTextField(
            value = filters.searchTerm,
            onValueChange = { newValue ->
                // Dozvoli samo slova (latinična i ćirilična) i razmake
                val filteredValue = newValue.filter { char ->
                    char.isLetter() || char.isWhitespace()
                }
                viewModel.updateSearchTerm(filteredValue)
            },
            label = { Text("Pretraži po imenu", fontSize = 14.sp) },
            placeholder = { Text("Unesite ime ili prezime", fontSize = 14.sp) },
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 2.dp,
                    color = Black,
                    shape = RoundedCornerShape(8.dp)
                ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = Black,
                unfocusedTextColor = Black,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedLabelColor = Black.copy(alpha = 0.6f),
                unfocusedLabelColor = Black.copy(alpha = 0.6f)
            ),
            shape = RoundedCornerShape(8.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Univerzitet Dropdown
        FilterDropdown(
            label = "Univerzitet",
            options = lookups.universities.map { it.name },
            selectedOptions = filters.universityIds.mapNotNull { id ->
                lookups.universities.firstOrNull { it.id == id }?.name
            },
            onOptionToggle = { name, isSelected ->
                val id = lookups.universities.firstOrNull { it.name == name }?.id
                if (id != null) {
                    viewModel.updatePendingFilter(FilterType.UNIVERSITY, id, isSelected)
                }
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Pol Dropdown
        FilterDropdown(
            label = "Pol",
            options = lookups.genders,
            selectedOptions = filters.genders.toList(),
            onOptionToggle = { gender, isSelected ->
                viewModel.updatePendingFilter(FilterType.GENDER, gender, isSelected)
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Fakultet Dropdown
        FilterDropdown(
            label = "Fakultet",
            options = lookups.faculties.map { it.name },
            selectedOptions = filters.facultyNames.toList(),
            onOptionToggle = { name, isSelected ->
                viewModel.updatePendingFilter(FilterType.FACULTY, name, isSelected)
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Grad Dropdown
        FilterDropdown(
            label = "Grad",
            options = lookups.cities,
            selectedOptions = filters.cities.toList(),
            onOptionToggle = { city, isSelected ->
                viewModel.updatePendingFilter(FilterType.CITY, city, isSelected)
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Nivo Studija Dropdown
        FilterDropdown(
            label = "Nivo studija",
            options = lookups.studyLevels,
            selectedOptions = filters.studyLevels.toList(),
            onOptionToggle = { level, isSelected ->
                viewModel.updatePendingFilter(FilterType.STUDY_LEVEL, level, isSelected)
            }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Interesovanja Typeahead
        TypeaheadFilterCompact(
            viewModel = viewModel,
            label = "Interesovanja",
            selectedItems = filters.interestNames
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Buttons Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Clear Filters Button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .border(
                        width = 2.dp,
                        color = Black,
                        shape = RoundedCornerShape(8.dp)
                    )
            ) {
                Button(
                    onClick = {
                        viewModel.clearFilters()
                        onFiltersApplied()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !uiState.isLoading,
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        text = "Obriši filtere",
                        color = Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }

            // Apply Filters Button
            Box(
                modifier = Modifier
                    .weight(1f)
                    .border(
                        width = 2.dp,
                        color = Black,
                        shape = RoundedCornerShape(8.dp)
                    )
            ) {
                Button(
                    onClick = {
                        viewModel.applyFilters()
                        onFiltersApplied()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = YellowAccent
                    ),
                    shape = RoundedCornerShape(8.dp),
                    enabled = !uiState.isLoading,
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        text = "Primeni filtere",
                        color = Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterDropdown(
    label: String,
    options: List<String>,
    selectedOptions: List<String>,
    onOptionToggle: (String, Boolean) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    val displayText = when {
        selectedOptions.isEmpty() -> ""
        selectedOptions.size == 1 -> selectedOptions[0]
        else -> "${selectedOptions[0]} (+${selectedOptions.size - 1})"
    }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it }
    ) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = {
                Text(
                    label,
                    color = Black.copy(alpha = 0.6f),
                    fontSize = 14.sp
                )
            },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
                .border(
                    width = 2.dp,
                    color = Black,
                    shape = RoundedCornerShape(8.dp)
                ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedTextColor = Black,
                unfocusedTextColor = Black,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            ),
            shape = RoundedCornerShape(8.dp),
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp)
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 250.dp)
        ) {
            options.forEach { option ->
                val isSelected = selectedOptions.contains(option)
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                option,
                                color = Black,
                                fontSize = 14.sp
                            )
                            if (isSelected) {
                                Checkbox(
                                    checked = true,
                                    onCheckedChange = null,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = PurplePrimary
                                    )
                                )
                            }
                        }
                    },
                    onClick = {
                        onOptionToggle(option, !isSelected)
                    }
                )
            }
        }
    }
}