package rs.kg.pmf.bs4s.meadow.networking

import android.util.Log
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import rs.kg.pmf.bs4s.meadow.Services.UserService
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import rs.kg.pmf.bs4s.meadow.models.RefreshJwtRequestDto
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

private const val TAG = "TokenAuthenticator"

class TokenAuthenticator(
    private val prefs: SharedPreferencesManager,
    private val userService: UserService
) : Authenticator {

    private val lock = ReentrantLock()

    override fun authenticate(route: Route?, response: Response): Request? {
        Log.d(TAG, "🚨 authenticate() pozvan")
        Log.d(TAG, "🔁 Response code: ${response.code}")
        Log.d(TAG, "🌐 Request URL: ${response.request.url}")

        // 1. Spreči beskonačni loop ako refresh ne uspe
        if (responseCount(response) >= 2) {
            Log.e(TAG, "Refresh token nevažeći. Logout.")
            prefs.clearAll()
            return null
        }
        if (responseCount(response) >= 2) {
            Log.e(TAG, "🛑 Previše pokušaja refresh-a. Logout.")
            prefs.clearAll()
            return null
        }

        val originalRequest = response.request
        val tokenInRequest = originalRequest.header("Authorization")?.removePrefix("Bearer ")?.trim()

        return lock.withLock {
            val currentStoredJwt = prefs.getJwtToken()
            val currentRefreshToken = prefs.getRefreshToken()

            Log.d(TAG, "🔐 tokenInRequest: ${tokenInRequest ?: "null"}")
            Log.d(TAG, "📦 currentStoredJwt: ${if (currentStoredJwt != null) "present" else "null"}")
            Log.d(TAG, "🔁 currentRefreshToken: ${if (currentRefreshToken != null) "present" else "null"}")

            // 2. Ako je neko drugi već osvežio token dok smo čekali lock
            if (currentStoredJwt != null && currentStoredJwt != tokenInRequest) {
                Log.d(TAG, "Token je već osvežen od strane drugog threada, koristim novi token iz prefs.")
                return@withLock originalRequest.newBuilder()
                    .header("Authorization", "Bearer $currentStoredJwt")
                    .build()
            }

            if (currentRefreshToken.isNullOrEmpty()) {
                Log.e(TAG, "Nema refresh tokena u prefs — logout.")
                prefs.clearAll()
                return@withLock null
            }

            try {
                Log.d(TAG, "Pozivam backend za refresh token...")
                val refreshResponse = runBlocking {
                    userService.refreshJwtToken(RefreshJwtRequestDto(currentRefreshToken))
                }

                Log.d(TAG, "Refresh response code: ${refreshResponse.code()}")

                if (refreshResponse.isSuccessful && refreshResponse.body() != null) {
                    val body = refreshResponse.body()!!

                    // Sačuvaj nove tokene
                    prefs.saveJwtToken(body.jwtToken)
                    prefs.saveRefreshToken(body.refreshToken)

                    Log.d(TAG, "Tokeni uspešno osveženi.")
                    Log.d(TAG, "🆕 New jwtToken present: ${if (body.jwtToken != null) "yes" else "no"}")
                    Log.d(TAG, "🆕 New refreshToken present: ${if (body.refreshToken != null) "yes" else "no"}")

                    // Ponovi originalni zahtev sa novim tokenom
                    return@withLock originalRequest.newBuilder()
                        .header("Authorization", "Bearer ${body.jwtToken}")
                        .build()
                } else {
                    Log.e(TAG, "Backend odbio refresh token: ${refreshResponse.code()}")
                    prefs.clearAll()
                    return@withLock null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Greška pri mrežnom pozivu za refresh", e)
                return@withLock null
            }
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
