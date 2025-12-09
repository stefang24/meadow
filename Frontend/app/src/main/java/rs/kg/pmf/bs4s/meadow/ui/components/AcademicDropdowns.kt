package rs.kg.pmf.bs4s.meadow.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.kg.pmf.bs4s.meadow.Views.University // Pretpostavljeni model

// --- 1. SEARCHABLE DROPDOWN (Za Univerzitet) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchableDropdown(
    label: String,
    placeholder: String,
    items: List<University>,
    selectedItem: University?,
    onQueryChange: (String) -> Unit,
    onItemSelect: (University) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var textState by remember { mutableStateOf("") }

    LaunchedEffect(selectedItem) {
        if (selectedItem != null) {
            textState = selectedItem.name
        } else if (textState.isNotEmpty() && items.isEmpty()) {
            // Zadrži kucani tekst ako je filtriranje vratilo praznu listu
        } else if (textState.isNotEmpty() && selectedItem == null) {
            textState = ""
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(text = label, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 4.dp))

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = {
                expanded = !expanded
                if(expanded) onQueryChange(textState)
            }
        ) {
            OutlinedTextField(
                value = textState,
                onValueChange = {
                    textState = it
                    onQueryChange(it) // Poziva ViewModel za filtriranje
                    expanded = true
                },
                placeholder = { Text(placeholder) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor(),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                )
            )

            if (items.isNotEmpty()) {
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    items.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(text = item.name) },
                            onClick = {
                                onItemSelect(item) // Poziva ViewModel za selekciju
                                expanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

// --- 2. SIMPLE DROPDOWN (Za Fakultet, Program, Grad, itd.) ---
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SimpleDropdown(
    label: String,
    placeholder: String,
    items: List<T>,
    selectedItem: T?,
    isLoading: Boolean = false,
    itemLabel: (T) -> String,
    onItemSelected: (T) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(text = label, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(bottom = 4.dp))

        ExposedDropdownMenuBox(
            expanded = expanded && !isLoading,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = when {
                    isLoading -> "Učitavanje..."
                    selectedItem != null -> itemLabel(selectedItem)
                    else -> ""
                },
                onValueChange = {},
                readOnly = true,
                placeholder = { Text(placeholder) },
                trailingIcon = {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    }
                },
                modifier = Modifier.fillMaxWidth().menuAnchor(),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White
                ),
                enabled = items.isNotEmpty() && !isLoading // Onemogući ako nema stavki za izbor
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(text = itemLabel(item)) },
                        onClick = {
                            onItemSelected(item)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}