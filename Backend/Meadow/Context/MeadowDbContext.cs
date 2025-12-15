using Meadow.Models.Entities;
using Microsoft.EntityFrameworkCore;

namespace Meadow.Context;

public partial class MeadowDbContext : DbContext
{
    public MeadowDbContext(DbContextOptions<MeadowDbContext> options)
        : base(options)
    {

    }

    public DbSet<User> Users { get; set; }
    public DbSet<University> Universities { get; set; }
    public DbSet<Faculty> Faculties { get; set; }
    public DbSet<StudyProgram> StudyPrograms { get; set; }
    public DbSet<Interest> Interests { get; set; }
    public DbSet<Chat> Chats { get; set; }
    public DbSet<ChatParticipant> ChatParticipants { get; set; }
    public DbSet<Message> Messages { get; set; }
    public DbSet<MessageReadReceipt> MessageReadReceipts { get; set; }
    public DbSet<UserConnection> UserConnections { get; set; }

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

        modelBuilder.Entity<AllowedEmailDomain>().HasData(
            new AllowedEmailDomain { Id = 1, Domain = "bg.ac.rs" },
            new AllowedEmailDomain { Id = 2, Domain = "arts.bg.ac.rs" },
            new AllowedEmailDomain { Id = 3, Domain = "uns.ac.rs" },
            new AllowedEmailDomain { Id = 4, Domain = "ni.ac.rs" },
            new AllowedEmailDomain { Id = 5, Domain = "kg.ac.rs" },
            new AllowedEmailDomain { Id = 6, Domain = "np.ac.rs" },
            new AllowedEmailDomain { Id = 7, Domain = "pr.ac.rs" },
            new AllowedEmailDomain { Id = 8, Domain = "kpu.edu.rs" },
            new AllowedEmailDomain { Id = 9, Domain = "singidunum.ac.rs" },
            new AllowedEmailDomain { Id = 10, Domain = "metropolitan.ac.rs" },
            new AllowedEmailDomain { Id = 11, Domain = "educons.edu.rs" },
            new AllowedEmailDomain { Id = 12, Domain = "alfa.edu.rs" },
            new AllowedEmailDomain { Id = 13, Domain = "union.edu.rs" },
            new AllowedEmailDomain { Id = 14, Domain = "unionnikolatesla.edu.rs" },
            new AllowedEmailDomain { Id = 15, Domain = "unt.edu.rs" },
            new AllowedEmailDomain { Id = 16, Domain = "privrednaakademija.edu.rs" },
            new AllowedEmailDomain { Id = 17, Domain = "mbuniverzitet.edu.rs" },
            new AllowedEmailDomain { Id = 18, Domain = "uninp.edu.rs" }
        );
    }
}