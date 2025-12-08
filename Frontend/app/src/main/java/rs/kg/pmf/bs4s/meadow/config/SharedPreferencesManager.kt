package rs.kg.pmf.bs4s.meadow.config
import android.content.Context
import android.content.SharedPreferences

class SharedPreferencesManager(context: Context) {
    private val PREFS_NAME = "MeadowAppPrefs"
    private val USER_ID_KEY = "user_id"

    private val sharedPrefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveUserId(userId: Long) {
        sharedPrefs.edit().putLong(USER_ID_KEY, userId).apply()
    }

    fun getUserId(): Long {
        return sharedPrefs.getLong(USER_ID_KEY, -1L)
    }

    fun clearUserId() {
        sharedPrefs.edit().remove(USER_ID_KEY).apply()
    }
}