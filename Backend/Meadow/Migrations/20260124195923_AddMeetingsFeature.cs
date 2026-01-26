using System;
using Microsoft.EntityFrameworkCore.Migrations;
using Npgsql.EntityFrameworkCore.PostgreSQL.Metadata;

#nullable disable

namespace Meadow.Migrations
{
    /// <inheritdoc />
    public partial class AddMeetingsFeature : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_MeetingParticipant_Meetings_MeetingId",
                table: "MeetingParticipant");

            migrationBuilder.DropForeignKey(
                name: "FK_MeetingParticipant_Users_UserId",
                table: "MeetingParticipant");

            migrationBuilder.DropPrimaryKey(
                name: "PK_MeetingParticipant",
                table: "MeetingParticipant");

            migrationBuilder.DropIndex(
                name: "IX_MeetingParticipant_MeetingId",
                table: "MeetingParticipant");

            migrationBuilder.DropColumn(
                name: "ActivityTypeId",
                table: "Meetings");

            migrationBuilder.RenameTable(
                name: "MeetingParticipant",
                newName: "MeetingParticipants");

            migrationBuilder.RenameColumn(
                name: "MeetingType",
                table: "Meetings",
                newName: "MeetingFormat");

            migrationBuilder.RenameIndex(
                name: "IX_MeetingParticipant_UserId",
                table: "MeetingParticipants",
                newName: "IX_MeetingParticipants_UserId");

            migrationBuilder.AlterColumn<int>(
                name: "PreferredGender",
                table: "Meetings",
                type: "integer",
                nullable: true,
                oldClrType: typeof(int),
                oldType: "integer");

            migrationBuilder.AddColumn<long>(
                name: "ChatId",
                table: "Meetings",
                type: "bigint",
                nullable: true);

            migrationBuilder.AddColumn<DateTime>(
                name: "MeetingDate",
                table: "Meetings",
                type: "timestamp with time zone",
                nullable: false,
                defaultValue: new DateTime(1, 1, 1, 0, 0, 0, 0, DateTimeKind.Unspecified));

            migrationBuilder.AddColumn<string>(
                name: "MeetingVisibility",
                table: "Meetings",
                type: "text",
                nullable: false,
                defaultValue: "");

            migrationBuilder.AddColumn<string>(
                name: "IconUrl",
                table: "Interests",
                type: "text",
                nullable: true);

            migrationBuilder.AddPrimaryKey(
                name: "PK_MeetingParticipants",
                table: "MeetingParticipants",
                column: "Id");

            migrationBuilder.CreateTable(
                name: "MeetingInvitations",
                columns: table => new
                {
                    Id = table.Column<long>(type: "bigint", nullable: false)
                        .Annotation("Npgsql:ValueGenerationStrategy", NpgsqlValueGenerationStrategy.IdentityByDefaultColumn),
                    MeetingId = table.Column<long>(type: "bigint", nullable: false),
                    InvitedUserId = table.Column<long>(type: "bigint", nullable: false),
                    InvitedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: false),
                    Status = table.Column<string>(type: "text", nullable: false),
                    RespondedAt = table.Column<DateTime>(type: "timestamp with time zone", nullable: true)
                },
                constraints: table =>
                {
                    table.PrimaryKey("PK_MeetingInvitations", x => x.Id);
                    table.ForeignKey(
                        name: "FK_MeetingInvitations_Meetings_MeetingId",
                        column: x => x.MeetingId,
                        principalTable: "Meetings",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                    table.ForeignKey(
                        name: "FK_MeetingInvitations_Users_InvitedUserId",
                        column: x => x.InvitedUserId,
                        principalTable: "Users",
                        principalColumn: "Id",
                        onDelete: ReferentialAction.Cascade);
                });

            migrationBuilder.CreateIndex(
                name: "IX_Meetings_ChatId",
                table: "Meetings",
                column: "ChatId");

            migrationBuilder.CreateIndex(
                name: "IX_Meetings_IsActive",
                table: "Meetings",
                column: "IsActive");

            migrationBuilder.CreateIndex(
                name: "IX_Meetings_MeetingDate",
                table: "Meetings",
                column: "MeetingDate");

            migrationBuilder.CreateIndex(
                name: "IX_Meetings_MeetingVisibility",
                table: "Meetings",
                column: "MeetingVisibility");

            migrationBuilder.CreateIndex(
                name: "IX_MeetingParticipants_MeetingId_UserId",
                table: "MeetingParticipants",
                columns: new[] { "MeetingId", "UserId" });

            migrationBuilder.CreateIndex(
                name: "IX_MeetingInvitations_InvitedUserId",
                table: "MeetingInvitations",
                column: "InvitedUserId");

            migrationBuilder.CreateIndex(
                name: "IX_MeetingInvitations_MeetingId_InvitedUserId",
                table: "MeetingInvitations",
                columns: new[] { "MeetingId", "InvitedUserId" },
                unique: true);

            migrationBuilder.CreateIndex(
                name: "IX_MeetingInvitations_Status",
                table: "MeetingInvitations",
                column: "Status");

            migrationBuilder.AddForeignKey(
                name: "FK_MeetingParticipants_Meetings_MeetingId",
                table: "MeetingParticipants",
                column: "MeetingId",
                principalTable: "Meetings",
                principalColumn: "Id",
                onDelete: ReferentialAction.Cascade);

            migrationBuilder.AddForeignKey(
                name: "FK_MeetingParticipants_Users_UserId",
                table: "MeetingParticipants",
                column: "UserId",
                principalTable: "Users",
                principalColumn: "Id",
                onDelete: ReferentialAction.Cascade);

            migrationBuilder.AddForeignKey(
                name: "FK_Meetings_Chats_ChatId",
                table: "Meetings",
                column: "ChatId",
                principalTable: "Chats",
                principalColumn: "ChatId",
                onDelete: ReferentialAction.SetNull);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropForeignKey(
                name: "FK_MeetingParticipants_Meetings_MeetingId",
                table: "MeetingParticipants");

            migrationBuilder.DropForeignKey(
                name: "FK_MeetingParticipants_Users_UserId",
                table: "MeetingParticipants");

            migrationBuilder.DropForeignKey(
                name: "FK_Meetings_Chats_ChatId",
                table: "Meetings");

            migrationBuilder.DropTable(
                name: "MeetingInvitations");

            migrationBuilder.DropIndex(
                name: "IX_Meetings_ChatId",
                table: "Meetings");

            migrationBuilder.DropIndex(
                name: "IX_Meetings_IsActive",
                table: "Meetings");

            migrationBuilder.DropIndex(
                name: "IX_Meetings_MeetingDate",
                table: "Meetings");

            migrationBuilder.DropIndex(
                name: "IX_Meetings_MeetingVisibility",
                table: "Meetings");

            migrationBuilder.DropPrimaryKey(
                name: "PK_MeetingParticipants",
                table: "MeetingParticipants");

            migrationBuilder.DropIndex(
                name: "IX_MeetingParticipants_MeetingId_UserId",
                table: "MeetingParticipants");

            migrationBuilder.DropColumn(
                name: "ChatId",
                table: "Meetings");

            migrationBuilder.DropColumn(
                name: "MeetingDate",
                table: "Meetings");

            migrationBuilder.DropColumn(
                name: "MeetingVisibility",
                table: "Meetings");

            migrationBuilder.DropColumn(
                name: "IconUrl",
                table: "Interests");

            migrationBuilder.RenameTable(
                name: "MeetingParticipants",
                newName: "MeetingParticipant");

            migrationBuilder.RenameColumn(
                name: "MeetingFormat",
                table: "Meetings",
                newName: "MeetingType");

            migrationBuilder.RenameIndex(
                name: "IX_MeetingParticipants_UserId",
                table: "MeetingParticipant",
                newName: "IX_MeetingParticipant_UserId");

            migrationBuilder.AlterColumn<int>(
                name: "PreferredGender",
                table: "Meetings",
                type: "integer",
                nullable: false,
                defaultValue: 0,
                oldClrType: typeof(int),
                oldType: "integer",
                oldNullable: true);

            migrationBuilder.AddColumn<int>(
                name: "ActivityTypeId",
                table: "Meetings",
                type: "integer",
                nullable: false,
                defaultValue: 0);

            migrationBuilder.AddPrimaryKey(
                name: "PK_MeetingParticipant",
                table: "MeetingParticipant",
                column: "Id");

            migrationBuilder.CreateIndex(
                name: "IX_MeetingParticipant_MeetingId",
                table: "MeetingParticipant",
                column: "MeetingId");

            migrationBuilder.AddForeignKey(
                name: "FK_MeetingParticipant_Meetings_MeetingId",
                table: "MeetingParticipant",
                column: "MeetingId",
                principalTable: "Meetings",
                principalColumn: "Id",
                onDelete: ReferentialAction.Cascade);

            migrationBuilder.AddForeignKey(
                name: "FK_MeetingParticipant_Users_UserId",
                table: "MeetingParticipant",
                column: "UserId",
                principalTable: "Users",
                principalColumn: "Id",
                onDelete: ReferentialAction.Cascade);
        }
    }
}
