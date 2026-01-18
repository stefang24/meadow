using Microsoft.EntityFrameworkCore.Migrations;

#nullable disable

#pragma warning disable CA1814 // Prefer jagged arrays over multidimensional

namespace Meadow.Migrations
{
    /// <inheritdoc />
    public partial class test : Migration
    {
        /// <inheritdoc />
        protected override void Up(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 1);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 2);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 3);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 4);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 5);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 6);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 7);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 8);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 9);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 10);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 11);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 12);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 13);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 14);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 15);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 16);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 17);

            migrationBuilder.DeleteData(
                table: "AllowedEmailDomains",
                keyColumn: "Id",
                keyValue: 18);
        }

        /// <inheritdoc />
        protected override void Down(MigrationBuilder migrationBuilder)
        {
            migrationBuilder.InsertData(
                table: "AllowedEmailDomains",
                columns: new[] { "Id", "Domain" },
                values: new object[,]
                {
                    { 1, "bg.ac.rs" },
                    { 2, "arts.bg.ac.rs" },
                    { 3, "uns.ac.rs" },
                    { 4, "ni.ac.rs" },
                    { 5, "kg.ac.rs" },
                    { 6, "np.ac.rs" },
                    { 7, "pr.ac.rs" },
                    { 8, "kpu.edu.rs" },
                    { 9, "singidunum.ac.rs" },
                    { 10, "metropolitan.ac.rs" },
                    { 11, "educons.edu.rs" },
                    { 12, "alfa.edu.rs" },
                    { 13, "union.edu.rs" },
                    { 14, "unionnikolatesla.edu.rs" },
                    { 15, "unt.edu.rs" },
                    { 16, "privrednaakademija.edu.rs" },
                    { 17, "mbuniverzitet.edu.rs" },
                    { 18, "uninp.edu.rs" }
                });
        }
    }
}
