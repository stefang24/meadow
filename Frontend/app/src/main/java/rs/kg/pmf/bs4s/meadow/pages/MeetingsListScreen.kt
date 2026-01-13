package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class MeetingUiModel(
    val id: Long,
    val title: String,
    val activity: String,
    val time: String,
    val tags: List<String>
)

private val dummyMeetings = listOf(
    MeetingUiModel(
        id = 1,
        title = "Studiranje za KTS",
        activity = "Učenje",
        time = "Danas • 10:00 – 14:00",
        tags = listOf("PMF", "Učenje")
    ),
    MeetingUiModel(
        id = 2,
        title = "Kafa posle predavanja",
        activity = "Druženje",
        time = "Sutra • 18:00",
        tags = listOf("Kafa", "Opusteno")
    )
)

@Composable
fun MeetingsListScreen(
    onCreateMeetingClick: () -> Unit,
    onMeetingClick: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {

        Text(
            text = "Sastanci",
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(12.dp))

        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = onCreateMeetingClick
        ) {
            Text("Napravi sastanak")
        }

        Spacer(Modifier.height(16.dp))

        dummyMeetings.forEach { meeting ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                onClick = {
                    onMeetingClick(meeting.id)
                }
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(meeting.title, style = MaterialTheme.typography.titleMedium)
                    Text(meeting.activity)
                    Text(meeting.time)

                    Spacer(Modifier.height(6.dp))

                    Row {
                        meeting.tags.forEach {
                            AssistChip(
                                onClick = {},
                                label = { Text(it) }
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                    }
                }
            }
        }
    }
}

