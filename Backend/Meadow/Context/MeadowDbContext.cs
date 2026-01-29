using Meadow.Models.Entities;
using Microsoft.EntityFrameworkCore;

namespace Meadow.Context;

public partial class MeadowDbContext : DbContext
{
    public MeadowDbContext(DbContextOptions<MeadowDbContext> options)
        : base(options)
    {
    }

    public DbSet<User> Users { get; set; } = default!;
    public DbSet<University> Universities { get; set; }
    public DbSet<Faculty> Faculties { get; set; }
    public DbSet<StudyProgram> StudyPrograms { get; set; }
    public DbSet<Interest> Interests { get; set; }
    public DbSet<Chat> Chats { get; set; }
    public DbSet<ChatParticipant> ChatParticipants { get; set; }
    public DbSet<Message> Messages { get; set; }
    public DbSet<MessageReadReceipt> MessageReadReceipts { get; set; }
    public DbSet<UserConnection> UserConnections { get; set; }

    // Meeting entities
    public DbSet<Meeting> Meetings { get; set; }
    public DbSet<MeetingInterest> MeetingInterests { get; set; }
    public DbSet<MeetingParticipant> MeetingParticipants { get; set; }
    public DbSet<MeetingInvitation> MeetingInvitations { get; set; }

    public DbSet<UserDevice> UserDevices { get; set; }
    public virtual DbSet<AllowedEmailDomain> AllowedEmailDomains { get; set; }
    public DbSet<UserInterest> UserInterests { get; set; }
    public DbSet<FacultyStudyProgram> FacultyStudyPrograms { get; set; }
    public DbSet<UserBlock> UserBlocks { get; set; }
    public DbSet<UserReport> UserReports { get; set; }
    public DbSet<UserBan> UserBans { get; set; }
    public DbSet<UnbanRequest> UnbanRequests { get; set; }

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.Entity<UserInterest>()
            .HasKey(ui => new { ui.UserId, ui.InterestId });

        modelBuilder.Entity<AllowedEmailDomain>().HasData(
            new AllowedEmailDomain { Id = 1, Domain = "ac.rs" },
            new AllowedEmailDomain { Id = 2, Domain = "edu.rs" }
        );

        modelBuilder.Entity<UserInterest>()
            .HasOne(ui => ui.User)
            .WithMany(u => u.UserInterests)
            .HasForeignKey(ui => ui.UserId);

        modelBuilder.Entity<UserInterest>()
            .HasOne(ui => ui.Interest)
            .WithMany(i => i.UserInterests)
            .HasForeignKey(ui => ui.InterestId);

        modelBuilder.Entity<FacultyStudyProgram>()
            .HasKey(fsp => fsp.Id);

        modelBuilder.Entity<FacultyStudyProgram>()
            .HasOne(fsp => fsp.Faculty)
            .WithMany(f => f.FacultyStudyPrograms)
            .HasForeignKey(fsp => fsp.FacultyId);

        modelBuilder.Entity<FacultyStudyProgram>()
            .HasOne(fsp => fsp.StudyProgram)
            .WithMany(sp => sp.FacultyStudyPrograms)
            .HasForeignKey(fsp => fsp.StudyProgramId);

        // Meeting configuration
        modelBuilder.Entity<Meeting>(entity =>
        {
            entity.HasKey(m => m.Id);

            entity.HasOne(m => m.Creator)
                .WithMany()
                .HasForeignKey(m => m.CreatorUserId)
                .OnDelete(DeleteBehavior.Restrict);

            entity.HasOne(m => m.FacultyStudyProgram)
                .WithMany()
                .HasForeignKey(m => m.FacultyStudyProgramId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasOne(m => m.Chat)
                .WithMany()
                .HasForeignKey(m => m.ChatId)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(m => m.IsActive);
            entity.HasIndex(m => m.MeetingDate);
            entity.HasIndex(m => m.MeetingVisibility);
        });

        // MeetingInterest configuration
        modelBuilder.Entity<MeetingInterest>()
            .HasKey(mi => new { mi.MeetingId, mi.InterestId });

        modelBuilder.Entity<MeetingInterest>()
            .HasOne(mi => mi.Meeting)
            .WithMany(m => m.MeetingInterests)
            .HasForeignKey(mi => mi.MeetingId)
            .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<MeetingInterest>()
            .HasOne(mi => mi.Interest)
            .WithMany(i => i.MeetingInterests)
            .HasForeignKey(mi => mi.InterestId)
            .OnDelete(DeleteBehavior.Cascade);

        // MeetingParticipant configuration
        modelBuilder.Entity<MeetingParticipant>(entity =>
        {
            entity.HasKey(mp => mp.Id);

            entity.HasOne(mp => mp.Meeting)
                .WithMany(m => m.Participants)
                .HasForeignKey(mp => mp.MeetingId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(mp => mp.User)
                .WithMany()
                .HasForeignKey(mp => mp.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(mp => new { mp.MeetingId, mp.UserId });
        });

        // MeetingInvitation configuration
        modelBuilder.Entity<MeetingInvitation>(entity =>
        {
            entity.HasKey(mi => mi.Id);

            entity.HasOne(mi => mi.Meeting)
                .WithMany(m => m.Invitations)
                .HasForeignKey(mi => mi.MeetingId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(mi => mi.InvitedUser)
                .WithMany()
                .HasForeignKey(mi => mi.InvitedUserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(mi => new { mi.MeetingId, mi.InvitedUserId }).IsUnique();
            entity.HasIndex(mi => mi.Status);
        });

        modelBuilder.Entity<User>()
            .HasOne(u => u.FacultyStudyProgram)
            .WithMany(fsp => fsp.EnrolledUsers)
            .HasForeignKey(u => u.FacultyStudyProgramId);

        modelBuilder.Entity<User>(entity =>
        {
            entity.ToTable("Users");
            entity.HasKey(e => e.Id);
            entity.HasIndex(e => e.Email).IsUnique();
            entity.HasIndex(e => e.IsBanned);
            entity.HasIndex(e => e.ReportCount);
        });

        modelBuilder.Entity<ChatParticipant>()
            .HasIndex(cp => new { cp.ChatId, cp.UserId })
            .IsUnique();

        modelBuilder.Entity<MessageReadReceipt>()
            .HasOne(e => e.Message)
            .WithMany(m => m.ReadReceipts)
            .HasForeignKey(e => e.MessageId)
            .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<MessageReadReceipt>()
            .HasOne(e => e.User)
            .WithMany()
            .HasForeignKey(e => e.UserId)
            .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<Message>()
            .HasOne(e => e.Chat)
            .WithMany(c => c.Messages)
            .HasForeignKey(e => e.ChatId)
            .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<Message>()
            .HasOne(e => e.Sender)
            .WithMany(u => u.Messages)
            .HasForeignKey(e => e.SenderId)
            .OnDelete(DeleteBehavior.Restrict);

        modelBuilder.Entity<Message>()
            .HasOne(e => e.ReplyToMessage)
            .WithMany()
            .HasForeignKey(e => e.ReplyToMessageId)
            .OnDelete(DeleteBehavior.Restrict);

        modelBuilder.Entity<ChatParticipant>()
            .HasOne(e => e.Chat)
            .WithMany(c => c.Participants)
            .HasForeignKey(e => e.ChatId)
            .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<ChatParticipant>()
            .HasOne(e => e.User)
            .WithMany(u => u.ChatParticipants)
            .HasForeignKey(e => e.UserId)
            .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<UserConnection>()
            .HasOne(e => e.User)
            .WithMany(u => u.Connections)
            .HasForeignKey(e => e.UserId)
            .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<UserBlock>(entity =>
        {
            entity.ToTable("UserBlocks");
            entity.HasKey(e => e.BlockId);
            entity.Property(e => e.BlockedAt).IsRequired().HasDefaultValueSql("NOW()");

            entity.HasOne(e => e.Blocker)
                .WithMany(u => u.BlockedUsers)
                .HasForeignKey(e => e.BlockerId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.BlockedUser)
                .WithMany(u => u.BlockedByUsers)
                .HasForeignKey(e => e.BlockedId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => e.BlockerId);
            entity.HasIndex(e => e.BlockedId);
            entity.HasIndex(e => new { e.BlockerId, e.BlockedId }).IsUnique();
        });

        modelBuilder.Entity<UserReport>(entity =>
        {
            entity.ToTable("UserReports");
            entity.HasKey(e => e.ReportId);
            entity.Property(e => e.Reason).IsRequired().HasMaxLength(100);
            entity.Property(e => e.Status).IsRequired().HasMaxLength(50).HasDefaultValue("Pending");
            entity.Property(e => e.ReportedAt).IsRequired().HasDefaultValueSql("NOW()");

            entity.HasOne(e => e.Reporter)
                .WithMany(u => u.ReportsMade)
                .HasForeignKey(e => e.ReporterId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.ReportedUser)
                .WithMany(u => u.ReportsReceived)
                .HasForeignKey(e => e.ReportedUserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.ReviewedByUser)
                .WithMany()
                .HasForeignKey(e => e.ReviewedBy)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => e.ReporterId);
            entity.HasIndex(e => e.ReportedUserId);
            entity.HasIndex(e => e.Status);
            entity.HasIndex(e => e.ReportedAt);
        });

        modelBuilder.Entity<UserBan>(entity =>
        {
            entity.ToTable("UserBans");
            entity.HasKey(e => e.BanId);
            entity.Property(e => e.BanType).IsRequired().HasMaxLength(50);
            entity.Property(e => e.Reason).IsRequired();
            entity.Property(e => e.BannedAt).IsRequired().HasDefaultValueSql("NOW()");
            entity.Property(e => e.IsActive).IsRequired().HasDefaultValue(true);

            entity.HasOne(e => e.User)
                .WithMany(u => u.Bans)
                .HasForeignKey(e => e.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.BannedByUser)
                .WithMany()
                .HasForeignKey(e => e.BannedBy)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasOne(e => e.UnbannedByUser)
                .WithMany()
                .HasForeignKey(e => e.UnbannedBy)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => e.UserId);
            entity.HasIndex(e => e.IsActive);
            entity.HasIndex(e => e.BannedAt);
        });

        modelBuilder.Entity<UserDevice>(entity =>
        {
            entity.HasKey(e => e.DeviceId);
            entity.Property(e => e.FcmToken).IsRequired().HasMaxLength(500);

            entity.HasOne(e => e.User)
                .WithMany()
                .HasForeignKey(e => e.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasIndex(e => new { e.UserId, e.FcmToken }).IsUnique();
        });

        modelBuilder.Entity<UnbanRequest>(entity =>
        {
            entity.ToTable("UnbanRequests");
            entity.HasKey(e => e.RequestId);
            entity.Property(e => e.RequestMessage).IsRequired();
            entity.Property(e => e.Status).IsRequired().HasMaxLength(50).HasDefaultValue("Pending");
            entity.Property(e => e.RequestedAt).IsRequired().HasDefaultValueSql("NOW()");

            entity.HasOne(e => e.User)
                .WithMany(u => u.UnbanRequests)
                .HasForeignKey(e => e.UserId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.Ban)
                .WithMany()
                .HasForeignKey(e => e.BanId)
                .OnDelete(DeleteBehavior.Cascade);

            entity.HasOne(e => e.ReviewedByUser)
                .WithMany()
                .HasForeignKey(e => e.ReviewedBy)
                .OnDelete(DeleteBehavior.SetNull);

            entity.HasIndex(e => e.UserId);
            entity.HasIndex(e => e.Status);
            entity.HasIndex(e => e.RequestedAt);
        });
    }
}