using System.Text.Json.Serialization;

namespace Meadow.Models.DTOs
{
    public class EmbeddingStatusDto
    {
        [JsonPropertyName("user_id")]
        public long UserId { get; set; }
        
        [JsonPropertyName("has_embeddings")]
        public bool HasEmbeddings { get; set; }
        
        [JsonPropertyName("embedding_version")]
        public string? EmbeddingVersion { get; set; }
        
        [JsonPropertyName("created_at")]
        public DateTime? CreatedAt { get; set; }
        
        [JsonPropertyName("updated_at")]
        public DateTime? UpdatedAt { get; set; }
        
        public string? Message { get; set; }
    }
}