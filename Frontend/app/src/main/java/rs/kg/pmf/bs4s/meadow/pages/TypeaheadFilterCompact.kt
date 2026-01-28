package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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

    var showDialog by remember { mutableStateOf(false) }
    var localSearchTerm by remember { mutableStateOf("") }
    var hasSearched by remember { mutableStateOf(false) }
    var isDebouncing by remember { mutableStateOf(false) }
    var isInitialLoad by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    var searchJob by remember { mutableStateOf<Job?>(null) }

    val listState = rememberLazyListState()

    // Automatski učitaj sve interese kada se dialog otvori
    LaunchedEffect(showDialog) {
        if (showDialog && !isInitialLoad) {
            isInitialLoad = true
            isDebouncing = true
            // Pokreni search sa "a" da učita većinu interesa
            delay(100L)
            viewModel.searchInterests("a", resetPage = true)
            isDebouncing = false
            hasSearched = true
        }
    }

    // Debounced search
    LaunchedEffect(localSearchTerm) {
        if (localSearchTerm.isBlank()) {
            // Ne clearuj rezultate ako je ovo inicijalni load
            if (!isInitialLoad) {
                // Ako je korisnik već pretraživao i sada obrisao tekst,
                // ponovo učitaj sve interese
                if (hasSearched) {
                    isDebouncing = true
                    delay(300L)
                    viewModel.searchInterests("a", resetPage = true)
                    isDebouncing = false
                } else {
                    viewModel.clearInterestTypeahead()
                    hasSearched = false
                }
            }
            isDebouncing = false
            return@LaunchedEffect
        }

        // Ako korisnik počne da piše, više nije initial load
        isInitialLoad = false

        // Označavamo da čekamo debounce
        isDebouncing = true

        searchJob?.cancel()
        searchJob = coroutineScope.launch {
            delay(300L)
            isDebouncing = false
            viewModel.searchInterests(localSearchTerm, resetPage = true)
            hasSearched = true
        }
    }

    // Infinite scroll for dropdown
    LaunchedEffect(listState, showDialog) {
        if (showDialog) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
                .collect { lastIndex ->
                    if (typeaheadState.hasMorePages &&
                        !typeaheadState.isLoading &&
                        lastIndex != null &&
                        lastIndex >= typeaheadState.results.size - 2 &&
                        localSearchTerm.isNotBlank()
                    ) {
                        viewModel.searchInterests(typeaheadState.searchTerm, resetPage = false)
                    }
                }
        }
    }

    val displayText = when {
        selectedItems.isEmpty() -> ""
        selectedItems.size == 1 -> selectedItems.first()
        else -> "${selectedItems.first()} (+${selectedItems.size - 1})"
    }

    // Main clickable field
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
            IconButton(onClick = { showDialog = true }) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Pretraži $label",
                    tint = Black
                )
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDialog = true }
            .border(
                width = 2.dp,
                color = Black,
                shape = RoundedCornerShape(8.dp)
            ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            disabledBorderColor = Color.Transparent,
            focusedTextColor = Black,
            unfocusedTextColor = Black,
            disabledTextColor = Black,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            disabledContainerColor = Color.White
        ),
        shape = RoundedCornerShape(8.dp),
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
        enabled = false
    )

    // Dialog for selection
    if (showDialog) {
        Dialog(
            onDismissRequest = {
                showDialog = false
                localSearchTerm = ""
                hasSearched = false
                isDebouncing = false
                isInitialLoad = false
                viewModel.clearInterestTypeahead()
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = true,
                dismissOnClickOutside = true
            )
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .fillMaxHeight(0.85f)
                    .border(
                        width = 2.dp,
                        color = Black,
                        shape = RoundedCornerShape(16.dp)
                    ),
                shape = RoundedCornerShape(16.dp),
                color = Color.White
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Izaberi $label",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = Black
                        )

                        IconButton(
                            onClick = {
                                showDialog = false
                                localSearchTerm = ""
                                hasSearched = false
                                isDebouncing = false
                                isInitialLoad = false
                                viewModel.clearInterestTypeahead()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Zatvori",
                                tint = Black
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Search Box
                    OutlinedTextField(
                        value = localSearchTerm,
                        onValueChange = { newValue ->
                            localSearchTerm = newValue
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 2.dp,
                                color = Black,
                                shape = RoundedCornerShape(8.dp)
                            ),
                        placeholder = {
                            Text(
                                "Pretraži...",
                                color = Black.copy(alpha = 0.4f),
                                fontSize = 14.sp
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Pretraži",
                                tint = Black.copy(alpha = 0.6f)
                            )
                        },
                        trailingIcon = {
                            if (localSearchTerm.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        localSearchTerm = ""
                                        hasSearched = false
                                        isDebouncing = false
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Obriši",
                                        tint = Black.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = Black,
                            unfocusedTextColor = Black,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            cursorColor = PurplePrimary
                        ),
                        shape = RoundedCornerShape(8.dp),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Selected Tags
                    if (selectedItems.isNotEmpty()) {
                        Text(
                            text = "Izabrano (${selectedItems.size})",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            ),
                            color = Black
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 150.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selectedItems.forEach { itemName ->
                                    SelectedItemChip(
                                        text = itemName,
                                        onRemove = {
                                            viewModel.updatePendingFilter(
                                                FilterType.INTEREST_NAME,
                                                itemName,
                                                false
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = Black.copy(alpha = 0.2f))
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Search results or empty state
                    if (localSearchTerm.isBlank() && !isInitialLoad && !hasSearched) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                            }
                        }
                    } else {
                        // Filtriraj rezultate pre nego što ih prikaže LazyColumn
                        val filteredResults = typeaheadState.results.filter { interest ->
                            !selectedItems.contains(interest.name)
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(
                                items = filteredResults,
                                key = { it.id }
                            ) { interest ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.updatePendingFilter(
                                                FilterType.INTEREST_NAME,
                                                interest.name,
                                                true
                                            )
                                        }
                                        .border(
                                            width = 1.dp,
                                            color = Black.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(8.dp)
                                        ),
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White
                                ) {
                                    InterestDropdownItem(interest)
                                }
                            }

                            // Loading indicator
                            if (typeaheadState.isLoading || isDebouncing) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = PurplePrimary,
                                            modifier = Modifier.size(32.dp),
                                            strokeWidth = 3.dp
                                        )
                                    }
                                }
                            }

                            // End of results
                            if (!typeaheadState.hasMorePages &&
                                filteredResults.isNotEmpty() &&
                                !typeaheadState.isLoading &&
                                !isDebouncing
                            ) {
                                item {
                                    Text(
                                        text = "Kraj rezultata",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Black.copy(alpha = 0.5f),
                                        fontSize = 12.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }

                            // Empty results - PRIKAZUJE SE SAMO NAKON ŠTO JE PRETRAGA ZAVRŠENA
                            if (typeaheadState.results.isEmpty() &&
                                !typeaheadState.isLoading &&
                                !isDebouncing &&
                                hasSearched &&
                                localSearchTerm.isNotBlank()
                            ) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Nema rezultata",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Black.copy(alpha = 0.5f),
                                            fontSize = 14.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            // Svi rezultati su već selektovani
                            if (filteredResults.isEmpty() &&
                                typeaheadState.results.isNotEmpty() &&
                                !typeaheadState.isLoading &&
                                !isDebouncing &&
                                hasSearched
                            ) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(32.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Svi rezultati su već izabrani",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Black.copy(alpha = 0.5f),
                                            fontSize = 14.sp,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Done button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 2.dp,
                                color = Black,
                                shape = RoundedCornerShape(8.dp)
                            )
                    ) {
                        Button(
                            onClick = {
                                showDialog = false
                                localSearchTerm = ""
                                hasSearched = false
                                isDebouncing = false
                                isInitialLoad = false
                                viewModel.clearInterestTypeahead()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PurplePrimary
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Gotovo",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SelectedItemChip(
    text: String,
    onRemove: () -> Unit
) {
    Surface(
        color = PurpleSecondary,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.border(
            width = 2.dp,
            color = Black,
            shape = RoundedCornerShape(16.dp)
        )
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = Black,
                fontWeight = FontWeight.Medium
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Ukloni",
                    tint = Black,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun InterestDropdownItem(interest: InterestLookupDto) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 12.dp),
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