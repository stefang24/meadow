package rs.kg.pmf.bs4s.meadow.networking

import ApiService
import android.content.Context
import android.util.Log
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import rs.kg.pmf.bs4s.meadow.BASE_URL
import rs.kg.pmf.bs4s.meadow.Services.ChatApiService
import rs.kg.pmf.bs4s.meadow.Services.UserService
import rs.kg.pmf.bs4s.meadow.Services.LocationService
import rs.kg.pmf.bs4s.meadow.Services.AcademicService
import rs.kg.pmf.bs4s.meadow.Services.NotificationApiService
import rs.kg.pmf.bs4s.meadow.config.SharedPreferencesManager
import java.util.concurrent.TimeUnit
import rs.kg.pmf.bs4s.meadow.Services.MeetingsApi
import rs.kg.pmf.bs4s.meadow.Services.LookupApi
import rs.kg.pmf.bs4s.meadow.Services.RecommendationApi
import rs.kg.pmf.bs4s.meadow.Services.SecurityApiService
import rs.kg.pmf.bs4s.meadow.Services.UserSearchApi

object RetrofitClient {

    private const val TAG = "RetrofitClient"

    private lateinit var prefs: SharedPreferencesManager
    private lateinit var userServiceImpl: UserService

    private lateinit var userSearchImpl: UserSearchApi
    private lateinit var authUserServiceImpl: UserService
    private lateinit var academicServiceImpl: AcademicService
    private lateinit var chatApiService : ChatApiService
    private lateinit var lookupApiImpl: LookupApi

    private lateinit var apiServiceImpl: ApiService

    private lateinit var meetingsApiImpl: MeetingsApi
    private lateinit var locationServiceImpl: LocationService

    private lateinit var securityApiService : SecurityApiService

    private lateinit var recommendationApiService: RecommendationApi

    private lateinit var notificationApiService: NotificationApiService

    @Synchronized
    fun init(context: Context) {
        if (::userServiceImpl.isInitialized) {
            Log.d(TAG, "RetrofitClient je već inicijalizovan")
            return
        }

        prefs = SharedPreferencesManager(context.applicationContext)

        // --- 1. Instanca ZA LOGIN/REFRESH (Bez presretača) ---
        val authRetrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        authUserServiceImpl = authRetrofit.create(UserService::class.java)
        academicServiceImpl = authRetrofit.create(AcademicService::class.java)

        // --- 2. OkHttpClient ZA SVE OSTALO (Sa tokenima i refresh-om) ---
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(prefs))
            .authenticator(TokenAuthenticator(prefs, authUserServiceImpl))
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()

        // --- 3. Glavna Retrofit instanca ---
        val mainRetrofit = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        userServiceImpl = mainRetrofit.create(UserService::class.java)
        chatApiService = mainRetrofit.create(ChatApiService::class.java)
        apiServiceImpl = mainRetrofit.create(ApiService::class.java)
        meetingsApiImpl = mainRetrofit.create(MeetingsApi::class.java)
        lookupApiImpl = mainRetrofit.create(LookupApi::class.java)
        userSearchImpl = mainRetrofit.create(UserSearchApi::class.java)

        recommendationApiService = mainRetrofit.create(RecommendationApi::class.java)
        securityApiService = mainRetrofit.create(SecurityApiService::class.java)
        locationServiceImpl = mainRetrofit.create(LocationService::class.java)
        notificationApiService = mainRetrofit.create(NotificationApiService::class.java)

        Log.d(TAG, "RetrofitClient inicijalizovan sa svim servisima")
    }

//    dodaje authorized
    val service: UserService
        get() = if (::userServiceImpl.isInitialized) userServiceImpl
        else throw IllegalStateException("RetrofitClient nije inicijalizovan. Pozovi RetrofitClient.init(context)")

    val apiService: ApiService
        get() = if (::apiServiceImpl.isInitialized) apiServiceImpl
        else throw IllegalStateException("RetrofitClient nije inicijalizovan. Pozovi RetrofitClient.init(context)")

    val userSearchApi: UserSearchApi
        get() = if (::userSearchImpl.isInitialized) userSearchImpl
        else throw IllegalStateException("RetrofitClient nije inicijalizovan. Pozovi RetrofitClient.init(context)")


    val chatService: ChatApiService
        get() = if (::chatApiService.isInitialized) chatApiService
        else throw IllegalStateException("RetrofitClient nije inicijalizovan. Pozovi RetrofitClient.init(context)")

    val securityService: SecurityApiService
        get() = if (::securityApiService.isInitialized) securityApiService
        else throw IllegalStateException("RetrofitClient nije inicijalizovan. Pozovi RetrofitClient.init(context)")

    val notificationService: NotificationApiService
        get() = if (::notificationApiService.isInitialized) notificationApiService
        else throw IllegalStateException("RetrofitClient nije inicijalizovan. Pozovi RetrofitClient.init(context)")

    val meetingsApi: MeetingsApi
        get() = if (::meetingsApiImpl.isInitialized) meetingsApiImpl
        else throw IllegalStateException("RetrofitClient nije inicijalizovan. Pozovi RetrofitClient.init(context)")

    /**
      Location Service za slanje lokacije
     */
    val locationService: LocationService
        get() = if (::locationServiceImpl.isInitialized) locationServiceImpl
        else throw IllegalStateException("RetrofitClient nije inicijalizovan. Pozovi RetrofitClient.init(context)")

    /**
     * bez autorized
     */
    val serviceWithoutAuth: UserService
        get() = if (::authUserServiceImpl.isInitialized) authUserServiceImpl
        else throw IllegalStateException("RetrofitClient nije inicijalizovan.")

    val academicService: AcademicService
        get() = if (::academicServiceImpl.isInitialized) academicServiceImpl
        else throw IllegalStateException("RetrofitClient nije inicijalizovan. Pozovi RetrofitClient.init(context)")
    val lookupApi: LookupApi
        get() = if (::lookupApiImpl.isInitialized) lookupApiImpl
        else throw IllegalStateException("RetrofitClient nije inicijalizovan. Pozovi RetrofitClient.init(context)")

    val recommendationService: RecommendationApi
        get() = if (::recommendationApiService.isInitialized) recommendationApiService
        else throw IllegalStateException("RetrofitClient nije inicijalizovan. Pozovi RetrofitClient.init(context)")
}