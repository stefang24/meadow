package rs.kg.pmf.bs4s.meadow.config

import android.content.Context
import android.content.SharedPreferences

class SharedPreferencesManager(context: Context) {

    private val PREFS_NAME = "MeadowAppPrefs"

    private val USER_ID_KEY = "user_id"
    private val JWT_TOKEN_KEY = "jwt_token"
    private val REFRESH_TOKEN_KEY = "refresh_token"

    private val sharedPrefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** USER ID **/
    fun saveUserId(userId: Long) {
        sharedPrefs.edit().putLong(USER_ID_KEY, userId).apply()
    }

    fun getUserId(): Long {
        return sharedPrefs.getLong(USER_ID_KEY, -1L)
    }

    fun clearUserId() {
        sharedPrefs.edit().remove(USER_ID_KEY).apply()
    }

    /** ROLE **/

    fun saveUserRole(role: String) {
        sharedPrefs.edit().putString("user_role", role).apply()
    }

    fun getUserRole(): String {
        return sharedPrefs.getString("user_role", "User") ?: "User"
    }

    /** JWT TOKEN **/
    fun saveJwtToken(token: String) {
        sharedPrefs.edit().putString(JWT_TOKEN_KEY, token).apply()
    }

    fun getJwtToken(): String? {
        return sharedPrefs.getString(JWT_TOKEN_KEY, null)
    }

    fun clearJwtToken() {
        sharedPrefs.edit().remove(JWT_TOKEN_KEY).apply()
    }

    /** REFRESH TOKEN **/
    fun saveRefreshToken(token: String) {
        sharedPrefs.edit().putString(REFRESH_TOKEN_KEY, token).apply()
    }

    fun getRefreshToken(): String? {
        return sharedPrefs.getString(REFRESH_TOKEN_KEY, null)
    }

    fun clearRefreshToken() {
        sharedPrefs.edit().remove(REFRESH_TOKEN_KEY).apply()
    }

    /** CLEAR ALL (logout) **/
    fun clearAll() {
        sharedPrefs.edit()
            .remove(USER_ID_KEY)
            .remove(JWT_TOKEN_KEY)
            .remove(REFRESH_TOKEN_KEY)
            .apply()
    }
}
