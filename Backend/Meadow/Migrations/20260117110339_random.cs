using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

namespace Meadow.Migrations
{
    /// <inheritdoc />
    public partial class random : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.AddColumn<double>(
                name: "OffsetLatitude",
                table: "Users",
                type: "double precision",
                nullable: true);

            migrationBuilder.AddColumn<double>(
                name: "OffsetLongitude",
                table: "Users",
                type: "double precision",
                nullable: true);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DropColumn(
                name: "OffsetLatitude",
                table: "Users");

            migrationBuilder.DropColumn(
                name: "OffsetLongitude",
                table: "Users");
        }
    }
}
