package com.mediflow.android

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

@Serializable
data class LoginBody(val email: String, val password: String)

@Serializable
data class RegisterBody(
    val firstName: String,
    val lastName: String,
    val email: String,
    val password: String,
    val role: String,
)

@Serializable
data class AuthResponse(val token: String, val user: SessionUser)

@Serializable
data class BookBody(
    val doctorId: String,
    val type: String,
    val startMillis: Long,
    val patientName: String,
)

@Serializable
data class ApiError(val error: String = "Something went wrong.")

interface MediFlowApi {
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginBody): AuthResponse

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterBody): AuthResponse

    @GET("api/specializations")
    suspend fun specializations(): List<Specialization>

    @GET("api/doctors")
    suspend fun doctors(
        @Query("q") query: String? = null,
        @Query("specialization") specialization: String? = null,
        @Query("onlineOnly") onlineOnly: Boolean? = null,
    ): List<Doctor>

    @GET("api/doctors/{id}")
    suspend fun doctor(@Path("id") id: String): Doctor

    @GET("api/doctors/{id}/slots")
    suspend fun slots(
        @Path("id") id: String,
        @Query("date") date: String,
    ): List<TimeSlot>

    @GET("api/appointments")
    suspend fun appointments(): List<Appointment>

    @POST("api/appointments")
    suspend fun book(@Body body: BookBody): Appointment

    @POST("api/appointments/{id}/pay")
    suspend fun pay(@Path("id") id: String): Appointment

    @POST("api/appointments/{id}/cancel")
    suspend fun cancel(@Path("id") id: String): Appointment

    @GET("api/profile")
    suspend fun profile(): HealthProfile

    @PUT("api/profile")
    suspend fun saveProfile(@Body profile: HealthProfile): HealthProfile
}

fun createApi(context: Context): MediFlowApi {
    val prefs = context.applicationContext.getSharedPreferences("mediflow", Context.MODE_PRIVATE)
    val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }
    val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
    val auth = Interceptor { chain ->
        val token = prefs.getString("token", null)
        val request = chain.request().newBuilder()
            .header("Accept", "application/json")
            .header("User-Agent", "MediFlow-Android/${BuildConfig.VERSION_NAME}")
        if (!token.isNullOrBlank()) {
            request.header("Authorization", "Bearer $token")
        }
        chain.proceed(request.build())
    }
    val client = OkHttpClient.Builder()
        .addInterceptor(auth)
        .addInterceptor(logging)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    return Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL.trimEnd('/') + "/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(MediFlowApi::class.java)
}

suspend fun <T> apiCall(json: Json, block: suspend () -> T): T {
    return try {
        block()
    } catch (error: HttpException) {
        val raw = error.response()?.errorBody()?.string().orEmpty()
        val message = runCatching { json.decodeFromString<ApiError>(raw).error }.getOrNull()
        error(message?.ifBlank { null } ?: "Request failed (${error.code()}).")
    } catch (_: IOException) {
        error("Could not reach MediFlow. Check your internet connection.")
    }
}
