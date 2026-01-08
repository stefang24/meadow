namespace Meadow.Models.DTOs
{
    public class EmbeddingStatusDto
    {
        public long UserId { get; set; }
        public bool HasEmbeddings { get; set; }
        public string? EmbeddingVersion { get; set; }
        public DateTime? CreatedAt { get; set; }
        public DateTime? UpdatedAt { get; set; }
        public string? Message { get; set; }
    }
}
