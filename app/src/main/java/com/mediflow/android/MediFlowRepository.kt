package com.mediflow.android

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlin.random.Random

class MediFlowRepository(context: Context) {
    private val prefs = context.getSharedPreferences("mediflow", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val api = createApi(context)

    fun seenOnboarding(): Boolean = prefs.getBoolean("onboarding", false)
    fun markOnboardingSeen() = prefs.edit().putBoolean("onboarding", true).apply()

    fun readUser(): SessionUser? {
        val raw = prefs.getString("user", null) ?: return null
        return runCatching { json.decodeFromString<SessionUser>(raw) }.getOrNull()
    }

    fun persistUser(user: SessionUser?) {
        prefs.edit().putString("user", user?.let { json.encodeToString(it) }).apply()
    }

    fun readProfile(): HealthProfile {
        val raw = prefs.getString("profile", null) ?: return HealthProfile(city = "Pune", bloodGroup = "B+")
        return runCatching { json.decodeFromString<HealthProfile>(raw) }.getOrDefault(HealthProfile())
    }

    fun persistProfile(profile: HealthProfile) {
        prefs.edit().putString("profile", json.encodeToString(profile)).apply()
    }

    fun readAppointments(): List<Appointment> {
        val raw = prefs.getString("appointments", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<Appointment>>(raw) }.getOrDefault(emptyList())
    }

    private fun persistAppointments(items: List<Appointment>) {
        prefs.edit().putString("appointments", json.encodeToString(items)).apply()
    }

    fun specializations() = SeedData.specializations
    fun doctors() = SeedData.doctors

    fun doctor(id: String) = SeedData.doctors.find { it.id == id }

    fun searchDoctors(query: String, specialization: String?, onlineOnly: Boolean): List<Doctor> {
        val q = query.trim().lowercase(Locale.US)
        return SeedData.doctors.filter { doctor ->
            val matchesQuery = q.isBlank() ||
                doctor.fullName.lowercase(Locale.US).contains(q) ||
                doctor.specialization.lowercase(Locale.US).contains(q)
            val matchesSpec = specialization.isNullOrBlank() ||
                doctor.specialization.equals(specialization, ignoreCase = true) ||
                SeedData.specializations.any { it.slug == specialization && it.name == doctor.specialization }
            val matchesOnline = !onlineOnly || doctor.isOnline
            matchesQuery && matchesSpec && matchesOnline
        }
    }

    fun slotsFor(doctor: Doctor, dayStartMillis: Long): List<TimeSlot> {
        val cal = Calendar.getInstance().apply { timeInMillis = dayStartMillis }
        val weekday = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.US)
            ?.lowercase(Locale.US)
            .orEmpty()
        if (weekday !in doctor.workDays) return emptyList()
        val booked = readAppointments()
            .filter { it.doctorId == doctor.id && it.status !in listOf("CANCELLED", "REFUNDED", "NO_SHOW") }
            .map { it.startMillis }
            .toSet()
        val now = System.currentTimeMillis()
        return listOf(10 to 13, 17 to 20).flatMap { (startHour, endHour) ->
            generateSequence(startHour * 60) { it + 15 }
                .takeWhile { it + 15 <= endHour * 60 }
                .map { minutes ->
                    val start = Calendar.getInstance().apply {
                        timeInMillis = dayStartMillis
                        set(Calendar.HOUR_OF_DAY, minutes / 60)
                        set(Calendar.MINUTE, minutes % 60)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    TimeSlot(start, start + 15 * 60_000, start > now && start !in booked)
                }
                .toList()
        }
    }

    fun login(email: String, password: String): SessionUser {
        if (password.length < 6) error("Password looks too short.")
        val existing = demoUser(email) ?: readUser()?.takeIf { it.email.equals(email, true) }
        val user = existing ?: error("No account for this email. Create one first.")
        persistUser(user)
        return user
    }

    fun register(firstName: String, lastName: String, email: String, password: String, role: String): SessionUser {
        if (firstName.isBlank() || lastName.isBlank()) error("Please enter your name.")
        if (!email.contains("@")) error("Enter a valid email.")
        if (password.length < 8) error("Use at least 8 characters for the password.")
        val user = SessionUser(UUID.randomUUID().toString(), "$firstName $lastName", email.trim(), role)
        persistUser(user)
        if (role == "patient") persistProfile(HealthProfile())
        return user
    }

    fun logout() = persistUser(null)

    fun book(doctor: Doctor, type: String, startMillis: Long, patientName: String): Appointment {
        val clash = readAppointments().any {
            it.doctorId == doctor.id &&
                it.startMillis == startMillis &&
                it.status !in listOf("CANCELLED", "REFUNDED", "NO_SHOW")
        }
        if (clash) error("This appointment slot is no longer available.")
        val appointment = Appointment(
            id = UUID.randomUUID().toString(),
            code = "MF${Calendar.getInstance().get(Calendar.YEAR) % 100}${Random.nextInt(100000, 999999)}",
            doctorId = doctor.id,
            patientName = patientName,
            type = type,
            status = "PENDING",
            startMillis = startMillis,
            endMillis = startMillis + 15 * 60_000,
            feeInr = doctor.feeInr,
        )
        persistAppointments(readAppointments() + appointment)
        return appointment
    }

    fun confirmPayment(appointmentId: String): Appointment {
        val next = readAppointments().map {
            if (it.id == appointmentId && it.status == "PENDING") it.copy(status = "UPCOMING") else it
        }
        persistAppointments(next)
        return next.find { it.id == appointmentId } ?: error("Appointment not found.")
    }

    fun cancel(appointmentId: String) {
        persistAppointments(
            readAppointments().map {
                if (it.id == appointmentId) it.copy(status = "CANCELLED") else it
            },
        )
    }

    @Suppress("unused")
    fun remoteApi(): MediFlowApi = api

    private fun demoUser(email: String): SessionUser? = when (email.trim().lowercase(Locale.US)) {
        "priya.desai@mediflow.dev" -> SessionUser("pat-priya", "Priya Desai", email, "patient")
        "ananya.sharma@mediflow.dev" -> SessionUser("doc-ananya", "Dr. Ananya Sharma", email, "doctor")
        else -> null
    }
}
