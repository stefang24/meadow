package rs.kg.pmf.bs4s.meadow.networking

import android.util.Log
import okhttp3.Interceptor
import okhttp3.Response
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager

private const val TAG = "AuthInterceptor"

class AuthInterceptor(
    private val prefs: SharedPreferencesManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = prefs.getJwtToken()
        val request = chain.request().newBuilder().apply {
            if (!token.isNullOrEmpty()) {
                addHeader("Authorization", "Bearer $token")
            }
        }.build()

        // Loguj URL i token za svaki zahtev
        Log.d(TAG, "🌐 Request URL: ${request.url}")
        Log.d(TAG, "🔐 JWT: ${token ?: "N/A"}")

        val response = chain.proceed(request)

        // Loguj response code
        Log.d(TAG, "🔁 Response code: ${response.code}")

        // Opcionalno: loguj body ako je JSON (samo za debug, ne u produkciji)
        val responseBody = response.peekBody(Long.MAX_VALUE).string()
        Log.d(TAG, "📦 Response body: $responseBody")

        return response
    }
}
