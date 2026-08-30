package com.mediflow.android

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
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

interface MediFlowApi {
    @POST("/api/auth/login")
    suspend fun login(@Body body: LoginBody): SessionUser

    @POST("/api/auth/register")
    suspend fun register(@Body body: RegisterBody): SessionUser

    @GET("/api/doctors")
    suspend fun doctors(
        @Query("q") query: String? = null,
        @Query("specialization") specialization: String? = null,
    ): List<Doctor>

    @GET("/api/doctors/{id}")
    suspend fun doctor(@Path("id") id: String): Doctor

    @GET("/api/appointments")
    suspend fun appointments(): List<Appointment>
}

@Suppress("UNUSED_PARAMETER")
fun createApi(context: Context): MediFlowApi {
    val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
    val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "MediFlow-Android/${BuildConfig.VERSION_NAME}")
                    .build(),
            )
        }
        .addInterceptor(logging)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    val json = Json { ignoreUnknownKeys = true; isLenient = true; encodeDefaults = true }
    return Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL.trimEnd('/') + "/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(MediFlowApi::class.java)
}
