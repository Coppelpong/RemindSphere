package org.umn.group03_remindsphere.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.umn.group03_remindsphere.ui.screens.account.AccountScreen
import org.umn.group03_remindsphere.ui.screens.dashboard.DashboardScreen
import org.umn.group03_remindsphere.ui.screens.geofence.GeofenceMockScreen
import org.umn.group03_remindsphere.ui.screens.login.LoginScreen
import org.umn.group03_remindsphere.ui.screens.login.RegisterScreen
import org.umn.group03_remindsphere.ui.screens.note.NoteDetailScreen
import org.umn.group03_remindsphere.ui.screens.note.NoteEditorScreen
import org.umn.group03_remindsphere.ui.screens.scheduler.SchedulerScreen
import org.umn.group03_remindsphere.ui.screens.settings.SettingsScreen
import org.umn.group03_remindsphere.viewmodel.DashboardViewModel
import org.umn.group03_remindsphere.viewmodel.SchedulerViewModel

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val dashboardViewModel: DashboardViewModel = viewModel()

    NavHost(navController = navController, startDestination = "login") {

        // 1. LOGIN
        composable("login") {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate("dashboard") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onNavigateToRegister = { navController.navigate("register") }
            )
        }

        // 2. REGISTER
        composable("register") {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate("dashboard") {
                        popUpTo("login") { inclusive = true }
                    }
                },
                onBackToLogin = { navController.popBackStack() }
            )
        }

        // 3. DASHBOARD
        composable("dashboard") {
            DashboardScreen(
                viewModel = dashboardViewModel,
                onNoteClick = { id -> navController.navigate("detail/$id") },
                onAddNoteClick = { navController.navigate("note_editor") },
                onNavigateToAccount = { navController.navigate("account") },
                onNavigateToSettings = { navController.navigate("settings") }
            )
        }

        // 4. NOTE EDITOR (create baru)
        composable("note_editor") {
            NoteEditorScreen(
                onSave = { title, desc ->
                    dashboardViewModel.addNote(title, desc)
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }

        // 5. NOTE EDIT (edit existing)
        composable(
            route = "note_edit/{noteId}",
            arguments = listOf(navArgument("noteId") { type = NavType.LongType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("noteId") ?: 0L
            val note = dashboardViewModel.reminders.firstOrNull { it.id == id }

            if (note == null) {
                // Kembali ke dashboard jika note tidak ditemukan
                LaunchedEffect(Unit) {
                    navController.popBackStack("dashboard", inclusive = false)
                }
            } else {
                NoteEditorScreen(
                    initialTitle = note.title,
                    initialContent = note.description,
                    isEditMode = true,
                    onSave = { newTitle, newContent ->
                        dashboardViewModel.updateNoteContent(id, newTitle, newContent)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // 6. NOTE DETAIL
        composable(
            route = "detail/{noteId}",
            arguments = listOf(navArgument("noteId") { type = NavType.LongType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("noteId") ?: 0L
            val note = dashboardViewModel.reminders.firstOrNull { it.id == id }

            NoteDetailScreen(
                reminder = note,
                onBack = { navController.popBackStack() },
                onEditClick = { noteId ->
                    navController.navigate("note_edit/$noteId")
                },
                onDeleteClick = { noteId ->
                    // 1. Kembali ke dashboard (sekali saja)
                    val popped = navController.popBackStack()
                    // Fallback: jika back stack kosong, langsung ke dashboard
                    if (!popped) {
                        navController.navigate("dashboard") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                    // 2. Hapus di database + list lokal
                    dashboardViewModel.deleteNote(noteId)
                },
                onAddAlarmClick = { navController.navigate("scheduler/$id") },
                onAddLocationClick = { navController.navigate("geofence/$id") }
            )
        }

        // 7. SCHEDULER
        composable(
            route = "scheduler/{noteId}",
            arguments = listOf(navArgument("noteId") { type = NavType.LongType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("noteId") ?: 0L
            val schedulerViewModel: SchedulerViewModel = viewModel()

            SchedulerScreen(
                noteId = id,
                viewModel = schedulerViewModel,
                onSaveAlarm = { time ->
                    dashboardViewModel.updateNoteAlarm(id, time)
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }

        // 8. GEOFENCE
        composable(
            route = "geofence/{noteId}",
            arguments = listOf(navArgument("noteId") { type = NavType.LongType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("noteId") ?: 0L

            GeofenceMockScreen(
                onSave = { locationName, radius ->
                    dashboardViewModel.updateNoteLocation(id, locationName, radius)
                    navController.popBackStack()
                },
                onBack = { navController.popBackStack() }
            )
        }

        // 9. ACCOUNT
        composable("account") {
            AccountScreen(
                onBack = { navController.popBackStack() },
                onLogout = {
                    dashboardViewModel.clearData()
                    navController.navigate("login") {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // 10. SETTINGS
        composable("settings") {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}