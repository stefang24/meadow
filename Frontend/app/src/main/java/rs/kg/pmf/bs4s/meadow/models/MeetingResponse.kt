package rs.kg.pmf.bs4s.meadow.models

data class MeetingResponse(
    val id: Long,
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
    val creatorUserId: Long,
    val isCreator: Boolean,
    val isParticipant: Boolean,
    val currentParticipantsCount: Int,
    val isFull: Boolean,
    val createdAt: String
)
