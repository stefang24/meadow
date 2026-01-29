import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import rs.kg.pmf.bs4s.meadow.Views.InterestsViewModel
import rs.kg.pmf.bs4s.meadow.Views.InterestsViewModelFactory
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient
import rs.kg.pmf.bs4s.meadow.pages.Login
import rs.kg.pmf.bs4s.meadow.ui.theme.Black
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import rs.kg.pmf.bs4s.meadow.ui.theme.Yellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterestSelectionScreen(
    id : Long,
    onBack: () -> Unit
) {
    val factory = remember {
        InterestsViewModelFactory(RetrofitClient.apiService)
    }
    val viewModel: InterestsViewModel = viewModel(factory = factory)
    val allInterests by viewModel.allInterests.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    // Učitaj interese samo jednom
    androidx.compose.runtime.LaunchedEffect(id) {
        viewModel.getAllInterests(id)
    }

    var expandedAkademski by remember { mutableStateOf(true) }
    var expandedStil by remember { mutableStateOf(false) }
    var expandedAktivnost by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Moji Interesi") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Nazad")
                    }
                }
            )
        },
        bottomBar = {
            Box(modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)) {
                val selectedCount = allInterests?.count { it.isSelected } ?: 0
                Button(
                    onClick = {
                        viewModel.saveInterests(id)
                        onBack()
                    },
                    enabled = !isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Yellow,
                        contentColor = Black
                    ),
                    border = BorderStroke(2.dp, Black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = if (selectedCount > 0)
                            "Sačuvaj Izbore ($selectedCount)"
                        else
                            "Sačuvaj Izbore"
                    )
                }
            }
        }
    ) { paddingValues ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = Yellow)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
            ) {
                item { Spacer(modifier = Modifier.height(16.dp)) }

                // Akademski Interesi Section
                item {
                    AccordionHeader(
                        title = "Akademski Interesi",
                        isExpanded = expandedAkademski,
                        onToggle = { expandedAkademski = !expandedAkademski }
                    )
                }
                item {
                    AnimatedVisibility(
                        visible = expandedAkademski,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        InterestGrid(
                            interests = allInterests?.filter { it.type == InterestType.Akademski } ?: emptyList(),
                            onItemClick = viewModel::toggleInterestSelection
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }

                // Stilovi Učenja Section
                item {
                    AccordionHeader(
                        title = "Stilovi Učenja i Druženja",
                        isExpanded = expandedStil,
                        onToggle = { expandedStil = !expandedStil }
                    )
                }
                item {
                    AnimatedVisibility(
                        visible = expandedStil,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        InterestGrid(
                            interests = allInterests?.filter { it.type == InterestType.Stil } ?: emptyList(),
                            onItemClick = viewModel::toggleInterestSelection
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }

                // Aktivnosti Section
                item {
                    AccordionHeader(
                        title = "Aktivnosti",
                        isExpanded = expandedAktivnost,
                        onToggle = { expandedAktivnost = !expandedAktivnost }
                    )
                }
                item {
                    AnimatedVisibility(
                        visible = expandedAktivnost,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        InterestGrid(
                            interests = allInterests?.filter { it.type == InterestType.Aktivnost } ?: emptyList(),
                            onItemClick = viewModel::toggleInterestSelection
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
fun AccordionHeader(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) PurplePrimary else MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isExpanded) 4.dp else 2.dp),
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = if (isExpanded) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
            Icon(
                imageVector = if (isExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Zatvori" else "Otvori",
                tint = if (isExpanded) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun InterestGrid(interests: List<InterestItem>, onItemClick: (Long) -> Unit) {
    if (interests.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Nema dostupnih interesa u ovoj kategoriji",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.heightIn(max = 800.dp)
        ) {
            items(interests) { item ->
                SelectableInterestCard(item = item) {
                    onItemClick(item.id)
                }
            }
        }
    }
}