import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import rs.kg.pmf.bs4s.meadow.Services.ApiServiceSingleton
import rs.kg.pmf.bs4s.meadow.Views.InterestsViewModel
import rs.kg.pmf.bs4s.meadow.Views.InterestsViewModelFactory
import rs.kg.pmf.bs4s.meadow.pages.Login
import rs.kg.pmf.bs4s.meadow.ui.theme.Black
import rs.kg.pmf.bs4s.meadow.ui.theme.Yellow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterestSelectionScreen(
    id : Long,
    onBack: () -> Unit
) {
    val factory = remember {
        InterestsViewModelFactory(ApiServiceSingleton.apiService)
    }
    val viewModel: InterestsViewModel = viewModel(factory = factory)

    viewModel.getAllInterests(id)
    val allInterests by viewModel.allInterests.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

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
                Button(
                    onClick = { viewModel.saveInterests(id)
                              onBack()},
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Yellow,
                        contentColor = Black
                    ),
                    border = BorderStroke(2.dp, Black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)

                ) {
                    Text("Sačuvaj Izbore")
                }
            }
        }
    ) { paddingValues ->
        if(!isLoading)
        {
            LazyColumn(
                modifier = Modifier
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
            ) {
                item {
                    Text(
                        "Akademski Interesi",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                    )
                }
                item {
                    InterestGrid(
                        interests = allInterests?.filter { it.type == InterestType.Akademski } ?: emptyList(),
                        onItemClick = viewModel::toggleInterestSelection
                    )
                }
                item {
                    Text(
                        "Stilovi Učenja i Druženja",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
                    )
                }
                item {
                    InterestGrid(
                        interests = allInterests?.filter { it.type == InterestType.Stil } ?: emptyList(),
                        onItemClick = viewModel::toggleInterestSelection
                    )
                }
                item {
                    Text(
                        "Aktivnosti",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)
                    )
                }
                item {
                    InterestGrid(
                        interests = allInterests?.filter { it.type == InterestType.Aktivnost } ?: emptyList(),
                        onItemClick = viewModel::toggleInterestSelection
                    )
                }
            }
        }
    }
}

@Composable
fun InterestGrid(interests: List<InterestItem>, onItemClick: (Long) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(0.dp),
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