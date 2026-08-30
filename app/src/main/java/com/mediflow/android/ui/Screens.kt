package com.mediflow.android.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mediflow.android.Appointment
import com.mediflow.android.Doctor
import com.mediflow.android.HealthProfile
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val inr = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply { maximumFractionDigits = 0 }
private val dayFmt = SimpleDateFormat("EEE d", Locale("en", "IN"))
private val whenFmt = SimpleDateFormat("EEE, d MMM • h:mm a", Locale("en", "IN"))
private val timeFmt = SimpleDateFormat("h:mm a", Locale("en", "IN"))

@Composable
fun OnboardingScreen(onStart: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text("MEDIFLOW", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text("Care that feels calm and close", style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text("A native Android app for finding doctors, booking slots, and private consultation.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(
                "Talk to trusted doctors online",
                "Book a verified slot without double-booking",
                "Keep prescriptions and visits in one place",
            ).forEach {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Text(it, Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
                }
            }
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth()) { Text("Get started") }
        }
    }
}

@Composable
fun AuthScreen(
    title: String,
    subtitle: String,
    isRegister: Boolean,
    busy: Boolean,
    onSubmit: (name: String, email: String, password: String, unused: String, role: String) -> Unit,
    onToggle: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(if (isRegister) "" else "priya.desai@mediflow.dev") }
    var password by remember { mutableStateOf(if (isRegister) "" else "DemoPass@123") }
    var role by remember { mutableStateOf("patient") }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (isRegister) {
            OutlinedTextField(name, { name = it }, label = { Text("Full name") }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = role == "patient", onClick = { role = "patient" }, label = { Text("I am a patient") })
                FilterChip(selected = role == "doctor", onClick = { role = "doctor" }, label = { Text("I am a doctor") })
            }
        }
        OutlinedTextField(email, { email = it }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        OutlinedTextField(password, { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
        Button(onClick = { onSubmit(name, email, password, "", role) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
            Text(if (isRegister) "Create account" else "Sign in")
        }
        OutlinedButton(onClick = onToggle, modifier = Modifier.fillMaxWidth()) {
            Text(if (isRegister) "I already have an account" else "Create an account")
        }
        Text("Demo: priya.desai@mediflow.dev or ananya.sharma@mediflow.dev • DemoPass@123", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun HomeScreen(
    state: MediFlowUiState,
    onSearch: () -> Unit,
    onConsult: () -> Unit,
    onSpec: (String) -> Unit,
    onOpenDoctor: (String) -> Unit,
    onOpenAppointment: (String) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greet = if (hour < 12) "Good morning" else if (hour < 17) "Good afternoon" else "Good evening"
        Text("$greet, ${state.user?.name?.substringBefore(" ") ?: "there"}", style = MaterialTheme.typography.headlineSmall)
        Card(onClick = onSearch, shape = RoundedCornerShape(16.dp)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Search, contentDescription = null)
                Text("  Search doctors, specialists, symptoms...", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary), shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(20.dp)) {
                Text("Talk to a Doctor", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.labelLarge)
                Text("Connect with a qualified doctor online", color = MaterialTheme.colorScheme.onPrimary, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onConsult) { Text("Consult now") }
            }
        }
        state.nextAppointment?.let { appt ->
            val doctor = state.allDoctors.find { it.id == appt.doctorId }
            Card(onClick = { onOpenAppointment(appt.id) }, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("Upcoming appointment", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(doctor?.fullName ?: "Doctor", style = MaterialTheme.typography.titleLarge)
                    Text(whenFmt.format(Date(appt.startMillis)), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text("Find a doctor", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.specializations.forEach { spec ->
                AssistChip(onClick = { onSpec(spec.slug) }, label = { Text(spec.name) })
            }
        }
        Text("Available now", style = MaterialTheme.typography.titleLarge)
        state.availableNow.forEach { DoctorCard(it, onOpen = { onOpenDoctor(it.id) }) }
        Text("MediFlow is a technology platform. It does not replace qualified clinicians or emergency care.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun DoctorsScreen(state: MediFlowUiState, onQuery: (String) -> Unit, onOnline: (Boolean) -> Unit, onOpen: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Find a doctor", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(state.query, onQuery, label = { Text("Search by name or specialist") }, modifier = Modifier.fillMaxWidth(), leadingIcon = { Icon(Icons.Outlined.Search, null) })
        FilterChip(selected = state.onlineOnly, onClick = { onOnline(!state.onlineOnly) }, label = { Text("Online now") })
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (state.doctors.isEmpty()) Text("No doctors match those filters.")
            state.doctors.forEach { DoctorCard(it, onOpen = { onOpen(it.id) }) }
        }
    }
}

@Composable
fun DoctorCard(doctor: Doctor, onOpen: () -> Unit) {
    Card(onClick = onOpen, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(doctor.firstName.take(1) + doctor.lastName.take(1), fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(doctor.fullName, style = MaterialTheme.typography.titleMedium)
                    if (doctor.isVerified) Icon(Icons.Outlined.CheckCircle, contentDescription = "Verified", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 6.dp).size(16.dp))
                }
                Text(doctor.specialization, color = MaterialTheme.colorScheme.primary)
                Text("${doctor.experienceYears} yrs • ${doctor.rating} (${doctor.reviewCount}) • ${inr.format(doctor.feeInr)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun DoctorProfileScreen(doctor: Doctor?, fallbackId: String, onBack: () -> Unit, onBook: () -> Unit) {
    val item = doctor ?: return Column(Modifier.padding(16.dp)) { Text("Doctor $fallbackId not found") }
    Column(Modifier.fillMaxSize()) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(item.fullName, style = MaterialTheme.typography.headlineSmall)
            Text(item.specialization, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
            Text("${item.qualifications} • ${item.experienceYears} years")
            Text(item.hospital, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("${item.rating} (${item.reviewCount} reviews) • ${inr.format(item.feeInr)}")
            Text("About", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
            Text(item.about)
            Text("Languages: ${item.languages.joinToString()}")
            Text("Expertise: ${item.expertise.joinToString(" • ")}")
            Spacer(Modifier.height(12.dp))
            Button(onClick = onBook, modifier = Modifier.fillMaxWidth()) { Text("Book consultation") }
            OutlinedButton(onClick = onBook, modifier = Modifier.fillMaxWidth()) { Text("Consult now") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun BookingScreen(
    doctorId: String,
    state: MediFlowUiState,
    onBack: () -> Unit,
    onDate: (Long) -> Unit,
    onType: (String) -> Unit,
    onSlot: (Long) -> Unit,
    onConfirm: () -> Unit,
) {
    val doctor = state.allDoctors.find { it.id == doctorId }
    LaunchedEffect(doctorId) { /* slots loaded by caller */ }
    Column(Modifier.fillMaxSize()) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Book ${doctor?.fullName ?: "consultation"}", style = MaterialTheme.typography.titleLarge)
            Text("1. Consultation type")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("video", "audio", "chat").forEach { type ->
                    FilterChip(selected = state.selectedType == type, onClick = { onType(type) }, label = { Text(type.replaceFirstChar { it.uppercase() }) })
                }
            }
            Text("2. Select date")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (0..6).forEach { offset ->
                    val day = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }.timeInMillis
                    FilterChip(selected = startOfDay(day) == state.selectedDateMillis, onClick = { onDate(day) }, label = { Text(dayFmt.format(Date(day))) })
                }
            }
            Text("3. Available time")
            if (state.slots.isEmpty()) Text("No slots on this day.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.slots.forEach { slot ->
                    FilterChip(
                        selected = state.selectedSlot == slot.startMillis,
                        enabled = slot.available,
                        onClick = { onSlot(slot.startMillis) },
                        label = { Text(timeFmt.format(Date(slot.startMillis))) },
                    )
                }
            }
            state.selectedSlot?.let { start ->
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Summary", style = MaterialTheme.typography.titleMedium)
                        Text("${doctor?.fullName}")
                        Text("${whenFmt.format(Date(start))} • ${state.selectedType}")
                        Text("Fee ${inr.format(doctor?.feeInr ?: 0)}")
                    }
                }
            }
            Button(onClick = onConfirm, enabled = state.selectedSlot != null && !state.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Pay & confirm")
            }
            Text("Development payment is confirmed on-device. A Razorpay checkout will replace this when keys are added.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun AppointmentsScreen(state: MediFlowUiState, onOpen: (String) -> Unit, onBrowse: () -> Unit) {
    var scope by remember { mutableStateOf("upcoming") }
    val items = if (scope == "upcoming") state.upcoming else state.past
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Appointments", style = MaterialTheme.typography.headlineSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = scope == "upcoming", onClick = { scope = "upcoming" }, label = { Text("Upcoming") })
            FilterChip(selected = scope == "past", onClick = { scope = "past" }, label = { Text("Past") })
        }
        if (items.isEmpty()) {
            Text("No ${scope} visits yet.")
            Button(onClick = onBrowse) { Text("Find a doctor") }
        }
        items.forEach { appt ->
            val doctor = state.allDoctors.find { it.id == appt.doctorId }
            Card(onClick = { onOpen(appt.id) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(appt.status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    Text(doctor?.fullName ?: "Doctor", style = MaterialTheme.typography.titleMedium)
                    Text("${whenFmt.format(Date(appt.startMillis))} • ${appt.type}")
                    Text(appt.code, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun AppointmentDetailScreen(appointment: Appointment?, doctors: List<Doctor>, onBack: () -> Unit, onCancel: () -> Unit) {
    val item = appointment ?: return Column(Modifier.padding(16.dp)) { Text("Appointment not found") }
    val doctor = doctors.find { it.id == item.doctorId }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
        Text(item.status, color = MaterialTheme.colorScheme.primary)
        Text(doctor?.fullName ?: "Doctor", style = MaterialTheme.typography.headlineSmall)
        Text(whenFmt.format(Date(item.startMillis)))
        Text("${item.type} • ${inr.format(item.feeInr)}")
        Text("ID ${item.code}", style = MaterialTheme.typography.titleMedium)
        OutlinedButton(onClick = {}, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Outlined.Videocam, contentDescription = null)
            Text("  Join consultation (video SDK not configured)")
        }
        if (item.status in listOf("PENDING", "UPCOMING")) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("Cancel appointment") }
        }
        Text("Live video rooms will use Daily or Agora. Join is only allowed for the booked patient and doctor.", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun MedicinesScreen() {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Medicines", style = MaterialTheme.typography.headlineSmall)
        Text("Prescriptions from completed consultations will appear here. Pharmacy ordering comes after the core consultation flow.", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ProfileScreen(state: MediFlowUiState, onHealth: () -> Unit, onLogout: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Profile", style = MaterialTheme.typography.headlineSmall)
        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(state.user?.name ?: "", style = MaterialTheme.typography.titleLarge)
                Text(state.user?.email ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Card(onClick = onHealth, modifier = Modifier.fillMaxWidth()) { Text("Medical profile", Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium) }
        Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
    }
}

@Composable
fun HealthProfileScreen(profile: HealthProfile, onBack: () -> Unit, onSave: (String, String, String) -> Unit) {
    var blood by remember { mutableStateOf(profile.bloodGroup) }
    var allergies by remember { mutableStateOf(profile.allergies) }
    var city by remember { mutableStateOf(profile.city) }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back") }
        Text("Health profile", style = MaterialTheme.typography.headlineSmall)
        Text("This helps your doctor during a consult. It is not a diagnosis.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(blood, { blood = it }, label = { Text("Blood group") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(allergies, { allergies = it }, label = { Text("Allergies") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(city, { city = it }, label = { Text("City") }, modifier = Modifier.fillMaxWidth())
        Button(onClick = { onSave(blood, allergies, city) }, modifier = Modifier.fillMaxWidth()) { Text("Save changes") }
    }
}

@Composable
fun DoctorHomeScreen(state: MediFlowUiState, onLogout: () -> Unit) {
    val today = state.appointments.filter {
        it.doctorId == state.user?.id && startOfDay(it.startMillis) == startOfDay(System.currentTimeMillis())
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Doctor dashboard", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        Text(state.user?.name ?: "Doctor", style = MaterialTheme.typography.headlineSmall)
        Text("Today", style = MaterialTheme.typography.titleLarge)
        if (today.isEmpty()) Text("No visits on the schedule yet.")
        today.forEach { appt ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(appt.patientName, style = MaterialTheme.typography.titleMedium)
                    Text("${whenFmt.format(Date(appt.startMillis))} • ${appt.type}")
                    Text(appt.status, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Button(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Sign out") }
    }
}
