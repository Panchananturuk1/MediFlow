package com.mediflow.android

import kotlinx.serialization.Serializable

@Serializable
data class SessionUser(
    val id: String,
    val name: String,
    val email: String,
    val role: String,
)

@Serializable
data class Specialization(
    val slug: String,
    val name: String,
)

@Serializable
data class Doctor(
    val id: String,
    val firstName: String,
    val lastName: String,
    val specialization: String,
    val qualifications: String,
    val hospital: String,
    val about: String,
    val experienceYears: Int,
    val feeInr: Int,
    val rating: Double,
    val reviewCount: Int,
    val languages: List<String>,
    val isOnline: Boolean,
    val isVerified: Boolean = true,
    val expertise: List<String> = emptyList(),
    val workDays: List<String> = emptyList(),
) {
    val fullName: String get() = "Dr. $firstName $lastName"
}

@Serializable
data class Appointment(
    val id: String,
    val code: String,
    val doctorId: String,
    val patientName: String,
    val type: String,
    val status: String,
    val startMillis: Long,
    val endMillis: Long,
    val feeInr: Int,
)

@Serializable
data class HealthProfile(
    val bloodGroup: String = "",
    val allergies: String = "",
    val city: String = "",
)

@Serializable
data class TimeSlot(
    val startMillis: Long,
    val endMillis: Long,
    val available: Boolean,
)
