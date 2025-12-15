package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import rs.kg.pmf.bs4s.meadow.models.InterestLookupDto
import rs.kg.pmf.bs4s.meadow.Views.SearchViewModel
import rs.kg.pmf.bs4s.meadow.Views.FilterType
import rs.kg.pmf.bs4s.meadow.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypeaheadFilterCompact(
    viewModel: SearchViewModel,
    label: String,
    selectedItems: Set<String>
) {
    val typeaheadState by viewModel.interestTypeaheadState.collectAsState()

    var localSearchTerm by remember { mutableStateOf("") }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    var searchJob by remember { mutableStateOf<Job?>(null) }

    val listState = rememberLazyListState()

    // Debounced search
    LaunchedEffect(localSearchTerm) {
        if (localSearchTerm.isBlank()) {
            viewModel.clearInterestTypeahead()
            isDropdownExpanded = false
            return@LaunchedEffect
        }

        searchJob?.cancel()
        searchJob = coroutineScope.launch {
            delay(300L)
            viewModel.searchInterests(localSearchTerm, resetPage = true)
            isDropdownExpanded = true
        }
    }

    // Infinite scroll for dropdown
    LaunchedEffect(listState) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .collect { lastIndex ->
                if (typeaheadState.hasMorePages &&
                    !typeaheadState.isLoading &&
                    lastIndex != null &&
                    lastIndex >= typeaheadState.results.size - 2
                ) {
                    viewModel.searchInterests(typeaheadState.searchTerm, resetPage = false)
                }
            }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Selected items as chips above the input
            if (selectedItems.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    selectedItems.forEach { item ->
                        InputChip(
                            selected = true,
                            onClick = {
                                viewModel.updatePendingFilter(FilterType.INTEREST_NAME, item, false)
                            },
                            label = {
                                Text(
                                    text = item,
                                    fontSize = 12.sp
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Ukloni",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = InputChipDefaults.inputChipColors(
                                selectedContainerColor = PurpleSecondary,
                                selectedLabelColor = Black
                            ),
                            border = InputChipDefaults.inputChipBorder(
                                enabled = true,
                                selected = true,
                                borderColor = Black,
                                selectedBorderColor = Black,
                                borderWidth = 2.dp,
                                selectedBorderWidth = 2.dp
                            ),
                            modifier = Modifier.height(26.dp)
                        )
                    }
                }
            }

            // Text field
            OutlinedTextField(
                value = localSearchTerm,
                onValueChange = {
                    localSearchTerm = it
                },
                label = {
                    Text(
                        label,
                        color = Black.copy(alpha = 0.6f),
                        fontSize = 14.sp
                    )
                },
                placeholder = {
                    Text(
                        "Pretraži...",
                        color = Black.copy(alpha = 0.4f),
                        fontSize = 14.sp
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 2.dp,
                        color = Black,
                        shape = RoundedCornerShape(8.dp)
                    ),
                trailingIcon = {
                    if (localSearchTerm.isNotEmpty()) {
                        IconButton(onClick = {
                            localSearchTerm = ""
                            viewModel.clearInterestTypeahead()
                            isDropdownExpanded = false
                        }) {
                            Icon(Icons.Default.Clear, contentDescription = "Obriši")
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedTextColor = Black,
                    unfocusedTextColor = Black,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp)
            )
        }

        // Custom Popup for dropdown with LazyColumn
        if (isDropdownExpanded && typeaheadState.results.isNotEmpty()) {
            Popup(
                onDismissRequest = { isDropdownExpanded = false },
                properties = PopupProperties(focusable = false)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .heightIn(max = 300.dp)
                        .border(
                            width = 2.dp,
                            color = Black,
                            shape = RoundedCornerShape(8.dp)
                        ),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(8.dp)
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(typeaheadState.results) { interest ->
                            if (!selectedItems.contains(interest.name)) {
                                DropdownMenuItem(
                                    text = { InterestDropdownItem(interest) },
                                    onClick = {
                                        viewModel.updatePendingFilter(
                                            FilterType.INTEREST_NAME,
                                            interest.name,
                                            true
                                        )
                                        localSearchTerm = ""
                                        viewModel.clearInterestTypeahead()
                                        isDropdownExpanded = false
                                    }
                                )
                            }
                        }

                        if (typeaheadState.isLoading) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        color = PurplePrimary,
                                        strokeWidth = 3.dp
                                    )
                                }
                            }
                        }

                        if (typeaheadState.hasMorePages && !typeaheadState.isLoading) {
                            item {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InterestDropdownItem(interest: InterestLookupDto) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = interest.name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            color = Black
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            color = PurpleSecondary,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.border(
                width = 2.dp,
                color = Black,
                shape = RoundedCornerShape(4.dp)
            )
        ) {
            Text(
                text = interest.category,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                color = Black
            )
        }
    }
}