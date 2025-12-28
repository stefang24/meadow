namespace Meadow.Models.DTOs
{
    public class CreateGroupChatRequest
    {
        public string GroupName { get; set; }
        public List<long> ParticipantUserIds { get; set; }
    }
}
