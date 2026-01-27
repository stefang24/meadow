package rs.kg.pmf.bs4s.meadow.models
import com.google.gson.annotations.SerializedName

// ============================================================================
// REQUEST DTOs
// ============================================================================

data class CreateMeetingRequest(
    val title: String,
    val meetingVisibility: String, // "Public" or "Private"
    val meetingFormat: Int, // 0 = OneOnOne, 1 = Group
    val preferredGender: Int?, // 0 = Any, 1 = Male, 2 = Female
    val participantsCount: Int,
    val meetingDate: String, // ISO format: "2025-01-25"
    val startTime: String, // ISO format: "10:00:00"
    val endTime: String, // ISO format: "12:00:00"
    val isOnline: Boolean,
    val location: String?,
    val onlineMeetingLink: String?,
    val facultyStudyProgramId: Long?,
    val interestIds: List<Long>,
    val invitedUserIds: List<Long>? = null // For private meetings
)

data class UpdateMeetingRequest(
    val title: String,
    val preferredGender: Int?,
    val meetingDate: String,
    val participantsCount: Int?,
    val startTime: String,
    val endTime: String,
    val isOnline: Boolean,
    val location: String?,
    val onlineMeetingLink: String?,
    val interestIds: List<Long>
)

data class InviteUsersRequest(
    val userIds: List<Long>
)

data class RespondToInvitationRequest(
    val response: String // "Accepted" or "Declined"
)

// ============================================================================
// RESPONSE DTOs
// ============================================================================

data class MeetingResponse(
    val id: Long,
    val title: String,
    val meetingVisibility: String,
    val meetingFormat: Int,
    val meetingFormatDisplay: String,
    val preferredGender: Int?,
    val preferredGenderDisplay: String,
    val participantsCount: Int,
    val meetingDate: String,
    val startTime: String,
    val endTime: String,
    val isOnline: Boolean,
    val location: String?,
    val onlineMeetingLink: String?,
    val creatorUserId: Long,
    val creatorName: String?,
    val creatorPicture: String?,
    val facultyStudyProgramId: Long?,
    val facultyName: String?,
    val studyProgramName: String?,
    val chatId: Long?,
    val createdAt: String,
    val isCreator: Boolean,
    val isParticipant: Boolean,
    val currentParticipantsCount: Int,
    val isFull: Boolean,
    val interests: List<InterestDto>,
    val participants: List<MeetingParticipantDto>,
    val myInvitationStatus: String? // null, "Pending", "Accepted", "Declined"
)

data class InterestDto(
    val id: Long,
    val name: String,
    val category: String,
    val iconUrl: String?
)

data class MeetingParticipantDto(
    val userId: Long,
    val firstName: String,
    val lastName: String,
    val picture: String?,
    val joinedAt: String
)

data class MatchedUserDto(
    val userId: Long,
    val firstName: String,
    val lastName: String,
    val picture: String?,
    val city: String?,
    val gender: String?,
    val commonInterests: List<InterestDto>,
    val commonInterestCount: Int,
    val isAlreadyInvited: Boolean
)

data class MeetingInvitationDto(
    val id: Long,
    val meetingId: Long,
    val meetingTitle: String,
    val meetingDate: String,
    val startTime: String,
    val invitedByUserId: Long,
    val invitedByName: String,
    val invitedByPicture: String?,
    val invitedAt: String,
    val status: String // "Pending", "Accepted", "Declined"
)

// ============================================================================
// UI STATE MODELS
// ============================================================================

data class MeetingUiState(
    val isLoading: Boolean = false,
    val meetings: List<MeetingResponse> = emptyList(),
    val error: String? = null,
    val success: String? = null
)

data class MeetingDetailsUiState(
    val isLoading: Boolean = false,
    val meeting: MeetingResponse? = null,
    val error: String? = null,
    val actionSuccess: String? = null,
    val deleted: Boolean = false
)

data class CreateMeetingUiState(
    val isLoading: Boolean = false,
    val interests: List<Interest> = emptyList(),
    val matchedUsers: List<MatchedUserDto> = emptyList(),
    val createdMeetingId: Long? = null,
    val error: String? = null,
    val loadingMatches: Boolean = false
)

data class InvitationsUiState(
    val isLoading: Boolean = false,
    val invitations: List<MeetingInvitationDto> = emptyList(),
    val error: String? = null,
    val success: String? = null
)