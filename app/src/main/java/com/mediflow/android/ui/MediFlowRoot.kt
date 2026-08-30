package com.mediflow.android.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val patientTabs = listOf(
    Tab("home", "Home", Icons.Outlined.Home),
    Tab("doctors", "Doctors", Icons.Outlined.LocalHospital),
    Tab("appointments", "Appointments", Icons.Outlined.CalendarMonth),
    Tab("medicines", "Medicines", Icons.Outlined.Medication),
    Tab("profile", "Profile", Icons.Outlined.Person),
)

@Composable
fun MediFlowRoot(viewModel: MediFlowViewModel) {
    val nav = rememberNavController()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route.orEmpty()
    val showBar = state.user?.role == "patient" && route in patientTabs.map { it.route }

    LaunchedEffect(state.error, state.notice) {
        state.error?.let { snackbar.showSnackbar(it); viewModel.consumeMessages() }
        state.notice?.let { snackbar.showSnackbar(it); viewModel.consumeMessages() }
    }

    LaunchedEffect(state.ready, state.seenOnboarding, state.user?.id, state.user?.role) {
        if (!state.ready) return@LaunchedEffect
        val target = when {
            !state.seenOnboarding -> "onboarding"
            state.user == null -> "signin"
            state.user?.role == "doctor" -> "doctorHome"
            else -> "home"
        }
        if (route != target && route !in listOf("register", "doctor/{id}", "booking/{id}", "appointment/{id}", "health")) {
            if (target == "home" && route in patientTabs.map { it.route }) return@LaunchedEffect
            if (target == "home" && route.startsWith("doctor")) return@LaunchedEffect
            if (target == "home" && route.startsWith("booking")) return@LaunchedEffect
            if (target == "home" && route.startsWith("appointment")) return@LaunchedEffect
            if (target == "home" && route == "health") return@LaunchedEffect
            nav.navigate(target) { popUpTo(0) }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (showBar) {
                NavigationBar {
                    patientTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(navController = nav, startDestination = "splash", modifier = Modifier.padding(padding)) {
            composable("splash") { }
            composable("onboarding") {
                OnboardingScreen(onStart = viewModel::finishOnboarding)
            }
            composable("signin") {
                AuthScreen(
                    title = "Welcome back",
                    subtitle = "Sign in to book a private doctor consultation",
                    isRegister = false,
                    busy = state.busy,
                    onSubmit = { _, email, password, _, _ -> viewModel.login(email, password) {} },
                    onToggle = { nav.navigate("register") },
                )
            }
            composable("register") {
                AuthScreen(
                    title = "Create account",
                    subtitle = "Patients and doctors use the same app, with different homes",
                    isRegister = true,
                    busy = state.busy,
                    onSubmit = { name, email, password, _, role ->
                        val parts = name.trim().split(" ", limit = 2)
                        viewModel.register(parts.getOrElse(0) { "" }, parts.getOrElse(1) { "User" }, email, password, role) {}
                    },
                    onToggle = { nav.popBackStack() },
                )
            }
            composable("home") {
                HomeScreen(
                    state = state,
                    onSearch = { nav.navigate("doctors") },
                    onConsult = { nav.navigate("doctors") },
                    onSpec = {
                        viewModel.onSpec(it)
                        nav.navigate("doctors")
                    },
                    onOpenDoctor = { nav.navigate("doctor/$it") },
                    onOpenAppointment = { nav.navigate("appointment/$it") },
                )
            }
            composable("doctors") {
                DoctorsScreen(
                    state = state,
                    onQuery = viewModel::onQuery,
                    onOnline = viewModel::onOnlineOnly,
                    onOpen = { nav.navigate("doctor/$it") },
                )
            }
            composable("appointments") {
                AppointmentsScreen(
                    state = state,
                    onOpen = { nav.navigate("appointment/$it") },
                    onBrowse = { nav.navigate("doctors") },
                )
            }
            composable("medicines") { MedicinesScreen() }
            composable("profile") {
                ProfileScreen(
                    state = state,
                    onHealth = { nav.navigate("health") },
                    onLogout = viewModel::logout,
                )
            }
            composable("health") {
                HealthProfileScreen(
                    profile = state.profile,
                    onBack = { nav.popBackStack() },
                    onSave = viewModel::saveProfile,
                )
            }
            composable("doctor/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                DoctorProfileScreen(
                    doctor = state.allDoctors.find { it.id == id },
                    fallbackId = id,
                    onBack = { nav.popBackStack() },
                    onBook = {
                        viewModel.loadSlots(id)
                        nav.navigate("booking/$id")
                    },
                )
            }
            composable("booking/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                LaunchedEffect(id) { viewModel.loadSlots(id) }
                BookingScreen(
                    doctorId = id,
                    state = state,
                    onBack = { nav.popBackStack() },
                    onDate = viewModel::selectDate,
                    onType = viewModel::selectType,
                    onSlot = viewModel::selectSlot,
                    onConfirm = {
                        viewModel.bookAndPay(id) { appointmentId ->
                            nav.navigate("appointment/$appointmentId") { popUpTo("home") }
                        }
                    },
                )
            }
            composable("appointment/{id}", arguments = listOf(navArgument("id") { type = NavType.StringType })) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                AppointmentDetailScreen(
                    appointment = state.appointments.find { it.id == id },
                    doctors = state.doctors,
                    onBack = { nav.popBackStack() },
                    onCancel = { viewModel.cancel(id) },
                )
            }
            composable("doctorHome") {
                DoctorHomeScreen(state = state, onLogout = viewModel::logout)
            }
        }
    }
}
