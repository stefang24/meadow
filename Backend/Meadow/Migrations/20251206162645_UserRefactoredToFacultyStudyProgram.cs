using Microsoft.EntityFrameworkCore.Migrations;
using Npgsql.EntityFrameworkCore.PostgreSQL.Metadata;

#nullable disable

namespace Meadow.Migrations
{
    /// <inheritdoc />
    public partial class UserRefactoredToFacultyStudyProgram : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_Users_StudyPrograms_StudyProgramId",
                table: "Users");

            migrationBuilder.DropPrimaryKey(
                name: "PK_FacultyStudyPrograms",
                table: "FacultyStudyPrograms");

            migrationBuilder.RenameColumn(
                name: "StudyProgramId",
                table: "Users",
                newName: "FacultyStudyProgramId");

            migrationBuilder.RenameIndex(
                name: "IX_Users_StudyProgramId",
                table: "Users",
                newName: "IX_Users_FacultyStudyProgramId");

            migrationBuilder.AddColumn<long>(
                name: "Id",
                table: "FacultyStudyPrograms",
                type: "bigint",
                nullable: false,
                defaultValue: 0L)
                .Annotation("Npgsql:ValueGenerationStrategy", NpgsqlValueGenerationStrategy.IdentityByDefaultColumn);

            migrationBuilder.AddPrimaryKey(
                name: "PK_FacultyStudyPrograms",
                table: "FacultyStudyPrograms",
                column: "Id");

            migrationBuilder.CreateIndex(
                name: "IX_FacultyStudyPrograms_FacultyId",
                table: "FacultyStudyPrograms",
                column: "FacultyId");

            migrationBuilder.AddForeignKey(
                name: "FK_Users_FacultyStudyPrograms_FacultyStudyProgramId",
                table: "Users",
                column: "FacultyStudyProgramId",
                principalTable: "FacultyStudyPrograms",
                principalColumn: "Id",
                onDelete: ReferentialAction.Cascade);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_Users_FacultyStudyPrograms_FacultyStudyProgramId",
                table: "Users");

            migrationBuilder.DropPrimaryKey(
                name: "PK_FacultyStudyPrograms",
                table: "FacultyStudyPrograms");

            migrationBuilder.DropIndex(
                name: "IX_FacultyStudyPrograms_FacultyId",
                table: "FacultyStudyPrograms");

            migrationBuilder.DropColumn(
                name: "Id",
                table: "FacultyStudyPrograms");

            migrationBuilder.RenameColumn(
                name: "FacultyStudyProgramId",
                table: "Users",
                newName: "StudyProgramId");

            migrationBuilder.RenameIndex(
                name: "IX_Users_FacultyStudyProgramId",
                table: "Users",
                newName: "IX_Users_StudyProgramId");

            migrationBuilder.AddPrimaryKey(
                name: "PK_FacultyStudyPrograms",
                table: "FacultyStudyPrograms",
                columns: new[] { "FacultyId", "StudyProgramId" });

            migrationBuilder.AddForeignKey(
                name: "FK_Users_StudyPrograms_StudyProgramId",
                table: "Users",
                column: "StudyProgramId",
                principalTable: "StudyPrograms",
                principalColumn: "Id",
                onDelete: ReferentialAction.Cascade);
        }
    }
}
