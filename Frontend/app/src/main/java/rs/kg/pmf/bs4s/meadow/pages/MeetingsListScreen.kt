package rs.kg.pmf.bs4s.meadow.pages

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi
import rs.kg.pmf.bs4s.meadow.networking.RetrofitClient

data class MeetingUiModel(
    val id: Long,
    val title: String,
    val activity: String,
    val time: String,
    val tags: List<String>
)

@Composable
fun MeetingsListScreen(
    meetings: List<MeetingUiModel>,
    onCreateMeetingClick: () -> Unit,
    onMeetingClick: (Long) -> Unit
) {

    var meetingsApi : MeetingsApi = RetrofitClient.meetingsApi
    var meetings2 by remember { mutableStateOf<List<MeetingUiModel>>(emptyList()) }

    LaunchedEffect(key1 = Unit) {
        try {
            val response = meetingsApi.getMeetings()
            if (response.isSuccessful && response.body() != null) {
                meetings2 = response.body()!!.map { meeting ->
                    MeetingUiModel(
                        id = meeting.id,
                        title = meeting.title,
                        activity = meeting.activityTypeId.toString(),
                        time = "${meeting.startTime} – ${meeting.endTime}",
                        tags = emptyList()
                    )
                }
            }
        } catch (e: Exception) {
        }
    }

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

        if (meetings2.isEmpty()) {
            Text("Nema dostupnih sastanaka")
        } else {
            meetings2.forEach { meeting ->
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
}
