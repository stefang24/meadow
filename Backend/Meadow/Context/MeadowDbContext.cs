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

    }
}