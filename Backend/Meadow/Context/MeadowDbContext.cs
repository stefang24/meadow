using Meadow.Enums;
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
    public DbSet<Meeting> Meetings { get; set; }
    public DbSet<ActivityType> ActivityTypes { get; set; }
    public DbSet<MeetingType> MeetingTypes { get; set; }
    public DbSet<GenderLookup> Genders { get; set; }
    public DbSet<MeetingInterest> MeetingInterests { get; set; }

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
        
        modelBuilder.Entity<MeetingInterest>()
            .HasKey(mi => new { mi.MeetingId, mi.InterestId });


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