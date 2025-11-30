package rs.kg.pmf.bs4s.meadow.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import rs.kg.pmf.bs4s.meadow.ui.theme.Black

@Composable
fun InterestChip(
    text: String,
    textColor: Color = Color.White,
    backgroundColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
) {
    Text(
        text = text,
        color = textColor,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .border(
                border = BorderStroke(2.dp, Black),
                shape = RoundedCornerShape(16.dp)
            )
            .background(
                color = backgroundColor,
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}