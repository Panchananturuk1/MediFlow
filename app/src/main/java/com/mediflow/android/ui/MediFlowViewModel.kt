package com.mediflow.android.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mediflow.android.Appointment
import com.mediflow.android.Doctor
import com.mediflow.android.HealthProfile
import com.mediflow.android.MediFlowRepository
import com.mediflow.android.SessionUser
import com.mediflow.android.Specialization
import com.mediflow.android.TimeSlot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class MediFlowUiState(
    val ready: Boolean = false,
    val seenOnboarding: Boolean = false,
    val user: SessionUser? = null,
    val profile: HealthProfile = HealthProfile(),
    val specializations: List<Specialization> = emptyList(),
    val allDoctors: List<Doctor> = emptyList(),
    val doctors: List<Doctor> = emptyList(),
    val query: String = "",
    val selectedSpec: String? = null,
    val onlineOnly: Boolean = false,
    val appointments: List<Appointment> = emptyList(),
    val slots: List<TimeSlot> = emptyList(),
    val selectedDateMillis: Long = startOfDay(System.currentTimeMillis()),
    val selectedType: String = "video",
    val selectedSlot: Long? = null,
    val bookingDoctorId: String? = null,
    val error: String? = null,
    val notice: String? = null,
    val busy: Boolean = false,
) {
    val availableNow: List<Doctor> get() = doctors.filter { it.isOnline }
    val upcoming: List<Appointment> get() = appointments.filter { it.status in listOf("PENDING", "UPCOMING", "IN_PROGRESS") && it.endMillis >= System.currentTimeMillis() }
    val past: List<Appointment> get() = appointments.filter { it.id !in upcoming.map { item -> item.id } }
    val nextAppointment: Appointment? get() = upcoming.minByOrNull { it.startMillis }
}

class MediFlowViewModel(private val repository: MediFlowRepository) : ViewModel() {
    private val _state = MutableStateFlow(MediFlowUiState())
    val state: StateFlow<MediFlowUiState> = _state

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            runCatching { repository.hydrate() }
            publish()
            reloadSlots()
        }
    }

    private fun publish(extra: MediFlowUiState.() -> MediFlowUiState = { this }) {
        _state.update {
            extra(
                it.copy(
                    ready = true,
                    seenOnboarding = repository.seenOnboarding(),
                    user = repository.readUser(),
                    profile = repository.readProfile(),
                    specializations = repository.specializations(),
                    allDoctors = repository.doctors(),
                    doctors = repository.searchDoctors(it.query, it.selectedSpec, it.onlineOnly),
                    appointments = repository.readAppointments(),
                ),
            )
        }
    }

    fun finishOnboarding() {
        repository.markOnboardingSeen()
        _state.update { it.copy(seenOnboarding = true) }
    }

    fun onQuery(value: String) {
        _state.update { it.copy(query = value) }
        applyFilters()
    }

    fun onSpec(spec: String?) {
        _state.update { it.copy(selectedSpec = spec) }
        applyFilters()
    }

    fun onOnlineOnly(value: Boolean) {
        _state.update { it.copy(onlineOnly = value) }
        applyFilters()
    }

    private fun applyFilters() {
        _state.update {
            it.copy(doctors = repository.searchDoctors(it.query, it.selectedSpec, it.onlineOnly))
        }
    }

    fun login(email: String, password: String, onDone: () -> Unit) = runAuth {
        repository.login(email, password).also { onDone() }
    }

    fun register(first: String, last: String, email: String, password: String, role: String, onDone: () -> Unit) = runAuth {
        repository.register(first, last, email, password, role).also { onDone() }
    }

    fun logout() {
        repository.logout()
        refresh()
    }

    fun selectDate(millis: Long) {
        _state.update { it.copy(selectedDateMillis = startOfDay(millis), selectedSlot = null) }
        reloadSlots()
    }

    fun selectType(type: String) = _state.update { it.copy(selectedType = type) }
    fun selectSlot(start: Long) = _state.update { it.copy(selectedSlot = start) }

    fun loadSlots(doctorId: String) {
        _state.update { it.copy(bookingDoctorId = doctorId, selectedSlot = null) }
        reloadSlots()
    }

    private fun reloadSlots() {
        val id = _state.value.bookingDoctorId ?: return
        viewModelScope.launch {
            runCatching { repository.slotsFor(id, _state.value.selectedDateMillis) }
                .onSuccess { slots -> _state.update { it.copy(slots = slots) } }
                .onFailure { error ->
                    _state.update { it.copy(slots = emptyList(), error = error.message) }
                }
        }
    }

    fun bookAndPay(doctorId: String, onDone: (String) -> Unit) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            runCatching {
                val doctor = repository.doctor(doctorId) ?: error("Doctor not found.")
                val start = _state.value.selectedSlot ?: error("Select a time slot.")
                val name = _state.value.user?.name ?: "Patient"
                val created = repository.book(doctor, _state.value.selectedType, start, name)
                repository.confirmPayment(created.id)
            }.onSuccess { appointment ->
                refresh()
                _state.update { it.copy(busy = false, notice = "Appointment confirmed") }
                onDone(appointment.id)
            }.onFailure { error ->
                _state.update { it.copy(busy = false, error = error.message ?: "Could not complete booking.") }
            }
        }
    }

    fun cancel(id: String) {
        viewModelScope.launch {
            runCatching { repository.cancel(id) }
                .onSuccess {
                    refresh()
                    _state.update { it.copy(notice = "Appointment cancelled") }
                }
                .onFailure { error ->
                    _state.update { it.copy(error = error.message ?: "Could not cancel appointment.") }
                }
        }
    }

    fun saveProfile(bloodGroup: String, allergies: String, city: String) {
        viewModelScope.launch {
            runCatching { repository.saveProfile(HealthProfile(bloodGroup, allergies, city)) }
                .onSuccess {
                    refresh()
                    _state.update { it.copy(notice = "Profile saved") }
                }
                .onFailure { error ->
                    _state.update { it.copy(error = error.message ?: "Could not save profile.") }
                }
        }
    }

    fun consumeMessages() = _state.update { it.copy(error = null, notice = null) }

    private fun runAuth(block: suspend () -> SessionUser) {
        viewModelScope.launch {
            _state.update { it.copy(busy = true, error = null) }
            runCatching { block() }
                .onSuccess {
                    refresh()
                    _state.update { it.copy(busy = false) }
                }
                .onFailure { error ->
                    _state.update { it.copy(busy = false, error = error.message ?: "Could not sign in.") }
                }
        }
    }

    companion object {
        fun factory(repository: MediFlowRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = MediFlowViewModel(repository) as T
        }
    }
}

fun startOfDay(millis: Long): Long = Calendar.getInstance().apply {
    timeInMillis = millis
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis
