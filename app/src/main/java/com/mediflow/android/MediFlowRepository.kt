package com.mediflow.android

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar
import java.util.Locale

class MediFlowRepository(context: Context) {
    private val prefs = context.getSharedPreferences("mediflow", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val api = createApi(context)

    private var doctorsCache: List<Doctor> = SeedData.doctors
    private var specializationsCache: List<Specialization> = SeedData.specializations
    private var appointmentsCache: List<Appointment> = emptyList()

    fun seenOnboarding(): Boolean = prefs.getBoolean("onboarding", false)
    fun markOnboardingSeen() = prefs.edit().putBoolean("onboarding", true).apply()

    fun readUser(): SessionUser? {
        val raw = prefs.getString("user", null) ?: return null
        return runCatching { json.decodeFromString<SessionUser>(raw) }.getOrNull()
    }

    fun persistUser(user: SessionUser?) {
        prefs.edit().putString("user", user?.let { json.encodeToString(it) }).apply()
    }

    fun readToken(): String? = prefs.getString("token", null)

    private fun persistToken(token: String?) {
        prefs.edit().putString("token", token).apply()
    }

    fun readProfile(): HealthProfile {
        val raw = prefs.getString("profile", null) ?: return HealthProfile(city = "Pune", bloodGroup = "B+")
        return runCatching { json.decodeFromString<HealthProfile>(raw) }.getOrDefault(HealthProfile())
    }

    fun persistProfile(profile: HealthProfile) {
        prefs.edit().putString("profile", json.encodeToString(profile)).apply()
    }

    fun specializations() = specializationsCache
    fun doctors() = doctorsCache
    fun doctor(id: String) = doctorsCache.find { it.id == id }
    fun readAppointments() = appointmentsCache

    fun searchDoctors(query: String, specialization: String?, onlineOnly: Boolean): List<Doctor> {
        val q = query.trim().lowercase(Locale.US)
        return doctorsCache.filter { doctor ->
            val matchesQuery = q.isBlank() ||
                doctor.fullName.lowercase(Locale.US).contains(q) ||
                doctor.specialization.lowercase(Locale.US).contains(q)
            val matchesSpec = specialization.isNullOrBlank() ||
                doctor.specialization.equals(specialization, ignoreCase = true) ||
                specializationsCache.any { it.slug == specialization && it.name == doctor.specialization }
            val matchesOnline = !onlineOnly || doctor.isOnline
            matchesQuery && matchesSpec && matchesOnline
        }
    }

    suspend fun hydrate() {
        appointmentsCache = readCachedAppointments()
        runCatching { specializationsCache = apiCall(json) { api.specializations() } }
        runCatching { doctorsCache = apiCall(json) { api.doctors() } }
        if (readToken() != null) {
            runCatching { persistProfile(apiCall(json) { api.profile() }) }
            runCatching {
                appointmentsCache = apiCall(json) { api.appointments() }
                persistAppointments(appointmentsCache)
            }
        }
    }

    suspend fun login(email: String, password: String): SessionUser {
        if (password.length < 6) error("Password looks too short.")
        val result = apiCall(json) { api.login(LoginBody(email.trim(), password)) }
        persistSession(result)
        hydrate()
        return result.user
    }

    suspend fun register(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        role: String,
    ): SessionUser {
        if (firstName.isBlank() || lastName.isBlank()) error("Please enter your name.")
        if (!email.contains("@")) error("Enter a valid email.")
        if (password.length < 8) error("Use at least 8 characters for the password.")
        val result = apiCall(json) {
            api.register(RegisterBody(firstName.trim(), lastName.trim(), email.trim(), password, role))
        }
        persistSession(result)
        if (role == "patient") persistProfile(HealthProfile())
        hydrate()
        return result.user
    }

    fun logout() {
        persistUser(null)
        persistToken(null)
        appointmentsCache = emptyList()
        persistAppointments(emptyList())
    }

    suspend fun slotsFor(doctorId: String, dayStartMillis: Long): List<TimeSlot> {
        return apiCall(json) { api.slots(doctorId, dateKey(dayStartMillis)) }
    }

    suspend fun book(doctor: Doctor, type: String, startMillis: Long, patientName: String): Appointment {
        return apiCall(json) {
            api.book(BookBody(doctor.id, type, startMillis, patientName))
        }
    }

    suspend fun confirmPayment(appointmentId: String): Appointment {
        return apiCall(json) { api.pay(appointmentId) }
    }

    suspend fun cancel(appointmentId: String) {
        apiCall(json) { api.cancel(appointmentId) }
    }

    suspend fun saveProfile(profile: HealthProfile): HealthProfile {
        val saved = apiCall(json) { api.saveProfile(profile) }
        persistProfile(saved)
        return saved
    }

    private fun persistSession(result: AuthResponse) {
        persistToken(result.token)
        persistUser(result.user)
    }

    private fun readCachedAppointments(): List<Appointment> {
        val raw = prefs.getString("appointments", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<Appointment>>(raw) }.getOrDefault(emptyList())
    }

    private fun persistAppointments(items: List<Appointment>) {
        prefs.edit().putString("appointments", json.encodeToString(items)).apply()
    }

    private fun dateKey(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return "%04d-%02d-%02d".format(
            Locale.US,
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }
}
