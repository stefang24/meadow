using Google;
using System.Security.Claims;
using Microsoft.AspNetCore.Http;
using Microsoft.EntityFrameworkCore;
using System.Linq;
using System.Threading.Tasks;
using System.Security.Claims;
using Meadow.Context;

namespace Meadow.Middlewares
{
    public class BanCheckMiddleware
    {
        private readonly RequestDelegate _next;

        public BanCheckMiddleware(RequestDelegate next)
        {
            _next = next;
        }

        public async Task InvokeAsync(HttpContext context, MeadowDbContext dbContext)
        {
            var path = context.Request.Path;
            Console.WriteLine(path);

            // ✅ DEFINIŠI IZUZETKE
            // Ovde dodaj rute koje želiš da dozvoliš banovanim korisnicima
            if (path.StartsWithSegments("/api/reporting/request-unban"))
            {
                Console.WriteLine("USO");
                await _next(context);
                return;
            }


            // ✅ Proveri samo ako je korisnik autentifikovan
            if (context.User?.Identity?.IsAuthenticated == true)
            {
                var userIdClaim = context.User.FindFirst(ClaimTypes.NameIdentifier)?.Value
                    ?? context.User.FindFirst("userId")?.Value;

                if (long.TryParse(userIdClaim, out var userId))
                {
                    // ✅ Proveri da li je korisnik banovan
                    var isBanned = await dbContext.UserBans
                        .AnyAsync(b => b.UserId == userId &&
                                      b.IsActive &&
                                      (b.ExpiresAt == null || b.ExpiresAt > DateTime.UtcNow));

                    if (isBanned)
                    {
                        // ✅ Vrati 403 Forbidden sa custom response
                        context.Response.StatusCode = 403;
                        context.Response.ContentType = "application/json";

                        await context.Response.WriteAsJsonAsync(new
                        {
                            success = false,
                            message = "Your account has been banned.",
                            banned = true,
                            statusCode = 403
                        });

                        return; // ✅ STOP - ne nastavlja dalje
                    }
                }
            }

            // ✅ Ako nije banovan, nastavi sa request-om
            await _next(context);
        }
    }
}
