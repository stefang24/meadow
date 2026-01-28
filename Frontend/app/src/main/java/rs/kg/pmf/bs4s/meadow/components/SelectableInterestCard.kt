import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import rs.kg.pmf.bs4s.meadow.ui.theme.Black
import rs.kg.pmf.bs4s.meadow.ui.theme.PurplePrimary
import rs.kg.pmf.bs4s.meadow.ui.theme.Yellow

@Composable
fun SelectableInterestCard(item: InterestItem, onClick: () -> Unit) {
    val cardShape = RoundedCornerShape(16.dp)

    Card(
        shape = cardShape,
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (item.isSelected) 4.dp else 2.dp
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = if (item.isSelected)
            BorderStroke(5.dp, PurplePrimary)
        else
            BorderStroke(1.5.dp, Black.copy(alpha = 0.2f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Check badge u gornjem levom uglu - samo kad je selektovano
            if (item.isSelected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(28.dp)
                        .background(
                            color = Yellow,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selektovano",
                        tint = Black,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Tag kategorije u gornjem desnom uglu
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        color = if (item.isSelected) {
                            Yellow
                        } else {
                            Black.copy(alpha = 0.08f)
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = item.type.name,
                    color = if (item.isSelected) Black else Black.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = if (item.isSelected) FontWeight.Bold else FontWeight.Medium
                )
            }

            // Centralni sadržaj
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // ✅ UPDATED: Show image from URL if available, otherwise fallback to icon
                if (item.iconUrl != null) {
                    coil.compose.AsyncImage(
                        model = item.iconUrl,
                        contentDescription = item.label,
                        modifier = Modifier.size(48.dp),
                        colorFilter = if (item.isSelected)
                            androidx.compose.ui.graphics.ColorFilter.tint(PurplePrimary)
                        else
                            androidx.compose.ui.graphics.ColorFilter.tint(Black.copy(alpha = 0.8f))
                    )
                } else {
                    // Fallback to Material Icon if no URL
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label,
                        modifier = Modifier.size(48.dp),
                        tint = if (item.isSelected) PurplePrimary else Black.copy(alpha = 0.8f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tekst label - FIKSNO 3 reda maksimalno
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 15.sp,
                    color = if (item.isSelected) PurplePrimary else Black,
                    fontWeight = if (item.isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                )
            }
        }
    }
}