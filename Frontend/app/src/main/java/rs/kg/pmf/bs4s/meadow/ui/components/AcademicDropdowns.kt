package rs.kg.pmf.bs4s.meadow.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.kg.pmf.bs4s.meadow.Views.University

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
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(selectedItem, expanded) {
        if (!expanded) {
            textState = selectedItem?.name ?: ""
        }
    }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = Color(0xFF1F1F1F),
            modifier = Modifier.padding(bottom = 4.dp)
        )

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { newExpanded ->
                if (newExpanded) {
                    textState = ""
                    onQueryChange("")
                }
                expanded = newExpanded
            }
        ) {
            OutlinedTextField(
                value = textState,
                onValueChange = { newValue ->
                    textState = newValue
                    onQueryChange(newValue)
                    if (!expanded) expanded = true
                },
                placeholder = {
                    Text(
                        placeholder,
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (textState.isNotEmpty() && expanded) {
                            IconButton(
                                onClick = {
                                    textState = ""
                                    onQueryChange("")
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Clear",
                                    tint = Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
                    .focusRequester(focusRequester),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = Color.White,
                    focusedContainerColor = Color.White,
                    unfocusedBorderColor = Color(0xFFE0E0E0),
                    focusedBorderColor = Color(0xFF6200EE)
                ),
                singleLine = true
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = {
                    expanded = false
                },
                modifier = Modifier
                    .heightIn(max = 300.dp)
                    .background(Color.White)
            ) {
                if (items.isEmpty() && textState.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Nema rezultata",
                            color = Color.Gray,
                            fontSize = 14.sp
                        )
                    }
                } else if (items.isNotEmpty()) {
                    items.forEach { item ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = item.name,
                                    fontSize = 14.sp,
                                    color = if (selectedItem?.id == item.id) {
                                        Color(0xFF6200EE)
                                    } else {
                                        Color.Black
                                    }
                                )
                            },
                            onClick = {
                                onItemSelect(item)
                                expanded = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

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
    val rotationAngle by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "rotation"
    )

    val isEnabled = items.isNotEmpty() && !isLoading

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(
            text = label,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = Color(0xFF1F1F1F),
            modifier = Modifier.padding(bottom = 4.dp)
        )

        ExposedDropdownMenuBox(
            expanded = expanded && isEnabled,
            onExpandedChange = {
                if (isEnabled) {
                    expanded = !expanded
                }
            }
        ) {
            OutlinedTextField(
                value = when {
                    isLoading -> "Učitavanje..."
                    selectedItem != null -> itemLabel(selectedItem)
                    else -> ""
                },
                onValueChange = {},
                readOnly = true,
                placeholder = {
                    Text(
                        placeholder,
                        color = if (isEnabled) Color.Gray else Color.LightGray,
                        fontSize = 14.sp
                    )
                },
                trailingIcon = {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color(0xFF6200EE)
                        )
                    } else {
                        Icon(
                            Icons.Default.ArrowDropDown,
                            contentDescription = if (expanded) "Zatvori" else "Otvori",
                            tint = if (isEnabled) Color.Gray else Color.LightGray,
                            modifier = Modifier.rotate(rotationAngle)
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(),
                shape = RoundedCornerShape(8.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = if (isEnabled) Color.White else Color(0xFFF5F5F5),
                    focusedContainerColor = Color.White,
                    disabledContainerColor = Color(0xFFF5F5F5),
                    unfocusedBorderColor = Color(0xFFE0E0E0),
                    focusedBorderColor = Color(0xFF6200EE),
                    disabledBorderColor = Color(0xFFE0E0E0)
                ),
                enabled = isEnabled,
                singleLine = true
            )

            ExposedDropdownMenu(
                expanded = expanded && isEnabled,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .heightIn(max = 300.dp)
                    .background(Color.White)
            ) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = itemLabel(item),
                                fontSize = 14.sp,
                                color = if (selectedItem == item) {
                                    Color(0xFF6200EE)
                                } else {
                                    Color.Black
                                }
                            )
                        },
                        onClick = {
                            onItemSelected(item)
                            expanded = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (!isEnabled && !isLoading && items.isEmpty()) {
            Text(
                text = when (label) {
                    "Fakultet *" -> "Prvo izaberite univerzitet"
                    "Program *" -> "Prvo izaberite fakultet"
                    else -> ""
                },
                fontSize = 12.sp,
                color = Color.Gray,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }
    }
}