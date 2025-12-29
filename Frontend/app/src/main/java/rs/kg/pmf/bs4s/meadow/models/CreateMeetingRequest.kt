package rs.kg.pmf.bs4s.meadow.models

data class CreateMeetingRequest(
    val title: String,
    val activityTypeId: Long,
    val meetingType: Int,          // 0 = 1na1, 1 = grupa
    val preferredGender: Int?,     // 0 = svi, 1 = muško, 2 = žensko
    val participantsCount: Int,
    val startTime: String,         // "10:00"
    val endTime: String,           // "14:00"
    val isOnline: Boolean,
    val location: String?,
    val facultyStudyProgramId: Long?,
    val interestIds: List<Long>
)
