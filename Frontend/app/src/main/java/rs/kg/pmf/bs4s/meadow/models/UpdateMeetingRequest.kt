package rs.kg.pmf.bs4s.meadow.models

data class UpdateMeetingRequest(
    val title: String,
    val activityTypeId: Long,
    val meetingType: Int,
    val preferredGender: Int,
    val participantsCount: Int,
    val startTime: String,
    val endTime: String,
    val isOnline: Boolean,
    val location: String?,
    val onlineMeetingLink: String?,
    val facultyStudyProgramId: Long?,
    val interestIds: List<Long>
)