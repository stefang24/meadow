//package rs.kg.pmf.bs4s.meadow.repository
//
//import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi
//import rs.kg.pmf.bs4s.meadow.pages.MeetingUiModel
//
//class MeetingsRepository(
//    private val meetingsApi: MeetingsApi
//) {
//
//    suspend fun getMeetings(): List<MeetingUiModel> {
//        val response = meetingsApi.getMeetings()
//
//        if (!response.isSuccessful || response.body() == null) {
//            return emptyList()
//        }
//
//        return response.body()!!.map { meeting ->
//            MeetingUiModel(
//                id = meeting.id,
//                title = meeting.title,
//                activity = meeting.activityTypeId.toString(),
//                time = "${meeting.startTime} – ${meeting.endTime}",
//                tags = emptyList()
//            )
//        }
//    }
//}
