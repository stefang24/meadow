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
    public DbSet<Meeting> Meetings { get; set; }
    public DbSet<MeetingInterest> MeetingInterests { get; set; }
    public DbSet<MeetingParticipant> MeetingParticipant { get; set; }

    public DbSet<ActivityType> ActivityTypes { get; set; } = default!;

    public virtual DbSet<AllowedEmailDomain> AllowedEmailDomains { get; set; }// ovde sam stavio virtual zbog lazy loadinga :)


    public DbSet<UserInterest> UserInterests { get; set; }
    public DbSet<FacultyStudyProgram> FacultyStudyPrograms { get; set; }

    protected override void OnModelCreating(ModelBuilder modelBuilder)
    {
        base.OnModelCreating(modelBuilder);

        modelBuilder.Entity<UserInterest>()
            .HasKey(ui => new { ui.UserId, ui.InterestId });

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

        modelBuilder.Entity<MeetingInterest>()
            .HasKey(mi => new { mi.MeetingId, mi.InterestId });
        modelBuilder.Entity<MeetingParticipant>(entity =>
        {
            entity.HasKey(mp => mp.Id);

            entity.HasOne(mp => mp.Meeting)
                .WithMany(m => m.Participants)
                .HasForeignKey(mp => mp.MeetingId);

            entity.HasOne(mp => mp.User)
                .WithMany()
                .HasForeignKey(mp => mp.UserId);
        });


        modelBuilder.Entity<User>()
            .HasOne(u => u.FacultyStudyProgram)
            .WithMany(fsp => fsp.EnrolledUsers)
            .HasForeignKey(u => u.FacultyStudyProgramId);

        modelBuilder.Entity<ChatParticipant>()
            .HasIndex(cp => new { cp.ChatId, cp.UserId })
            .IsUnique();

        modelBuilder.Entity<MessageReadReceipt>().HasOne(e => e.Message)
                    .WithMany(m => m.ReadReceipts)
                    .HasForeignKey(e => e.MessageId)
                    .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<MessageReadReceipt>().HasOne(e => e.User)
            .WithMany()
            .HasForeignKey(e => e.UserId)
            .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<Message>().HasOne(e => e.Chat)
                    .WithMany(c => c.Messages)
                    .HasForeignKey(e => e.ChatId)
                    .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<Message>().HasOne(e => e.Sender)
            .WithMany(u => u.Messages)
            .HasForeignKey(e => e.SenderId)
            .OnDelete(DeleteBehavior.Restrict); 

        modelBuilder.Entity<Message>().HasOne(e => e.ReplyToMessage)
            .WithMany()
            .HasForeignKey(e => e.ReplyToMessageId)
            .OnDelete(DeleteBehavior.Restrict);

        modelBuilder.Entity<ChatParticipant>().HasOne(e => e.Chat)
                    .WithMany(c => c.Participants)
                    .HasForeignKey(e => e.ChatId)
                    .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<ChatParticipant>().HasOne(e => e.User)
            .WithMany(u => u.ChatParticipants)
            .HasForeignKey(e => e.UserId)
            .OnDelete(DeleteBehavior.Cascade);

        modelBuilder.Entity<UserConnection>().HasOne(e => e.User)
                    .WithMany(u => u.Connections)
                    .HasForeignKey(e => e.UserId)
                    .OnDelete(DeleteBehavior.Cascade);
        
    }
}