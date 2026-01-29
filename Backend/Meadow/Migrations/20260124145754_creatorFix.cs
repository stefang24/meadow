using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace Meadow.Migrations
{
    /// <inheritdoc />
    public partial class creatorFix : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_Meetings_FacultyStudyPrograms_FacultyStudyProgramId",
                table: "Meetings");

            migrationBuilder.DropForeignKey(
                name: "FK_Meetings_Users_CreatorId",
                table: "Meetings");

            migrationBuilder.DropIndex(
                name: "IX_Meetings_CreatorId",
                table: "Meetings");

            migrationBuilder.DropColumn(
                name: "CreatorId",
                table: "Meetings");

            migrationBuilder.AddColumn<int>(
                name: "ActivityTypeId",
                table: "Meetings",
                type: "integer",
                nullable: false,
                defaultValue: 0);

            migrationBuilder.CreateIndex(
                name: "IX_Meetings_CreatorUserId",
                table: "Meetings",
                column: "CreatorUserId");

            migrationBuilder.AddForeignKey(
                name: "FK_Meetings_FacultyStudyPrograms_FacultyStudyProgramId",
                table: "Meetings",
                column: "FacultyStudyProgramId",
                principalTable: "FacultyStudyPrograms",
                principalColumn: "Id",
                onDelete: ReferentialAction.SetNull);

            migrationBuilder.AddForeignKey(
                name: "FK_Meetings_Users_CreatorUserId",
                table: "Meetings",
                column: "CreatorUserId",
                principalTable: "Users",
                principalColumn: "Id",
                onDelete: ReferentialAction.Restrict);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_Meetings_FacultyStudyPrograms_FacultyStudyProgramId",
                table: "Meetings");

            migrationBuilder.DropForeignKey(
                name: "FK_Meetings_Users_CreatorUserId",
                table: "Meetings");

            migrationBuilder.DropIndex(
                name: "IX_Meetings_CreatorUserId",
                table: "Meetings");

            migrationBuilder.DropColumn(
                name: "ActivityTypeId",
                table: "Meetings");

            migrationBuilder.AddColumn<long>(
                name: "CreatorId",
                table: "Meetings",
                type: "bigint",
                nullable: false,
                defaultValue: 0L);

            migrationBuilder.CreateIndex(
                name: "IX_Meetings_CreatorId",
                table: "Meetings",
                column: "CreatorId");

            migrationBuilder.AddForeignKey(
                name: "FK_Meetings_FacultyStudyPrograms_FacultyStudyProgramId",
                table: "Meetings",
                column: "FacultyStudyProgramId",
                principalTable: "FacultyStudyPrograms",
                principalColumn: "Id");

            migrationBuilder.AddForeignKey(
                name: "FK_Meetings_Users_CreatorId",
                table: "Meetings",
                column: "CreatorId",
                principalTable: "Users",
                principalColumn: "Id",
                onDelete: ReferentialAction.Cascade);
        }
    }
}
