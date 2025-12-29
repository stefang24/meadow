package rs.kg.pmf.bs4s.meadow.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.*
import androidx.compose.runtime.*
import rs.kg.pmf.bs4s.meadow.models.LookupDto
@Composable
fun DropdownMenuBox(
    items: List<LookupDto>,
    selectedId: Long?,
    onSelected: (Long) -> Unit,
    placeholder: String = "Odaberi"
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        OutlinedButton(onClick = { expanded = true }) {
            Text(
                items.firstOrNull { it.id == selectedId }?.name
                    ?: placeholder
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.name) },
                    onClick = {
                        onSelected(item.id)
                        expanded = false
                    }
                )
            }
        }
    }
}
