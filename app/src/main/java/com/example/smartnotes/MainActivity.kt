package com.example.smartnotes

import android.Manifest
import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.smartnotes.ui.LoginScreenRoute
import com.example.smartnotes.ui.NoteScreenRoute
import com.example.smartnotes.ui.NotesListRoute
import com.example.smartnotes.ui.SettingsScreen
import com.example.smartnotes.ui.SignupScreenRoute
import com.example.smartnotes.data.UserRepository
import com.example.smartnotes.ui.components.BottomBarScreen
import com.example.smartnotes.ui.state.SettingsViewModel
import com.example.smartnotes.ui.theme.SmartNotesTheme
import kotlinx.coroutines.flow.firstOrNull

class MainActivity : ComponentActivity() {
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        // Permissions granted or denied - we don't need to do anything specific
        // LocationService will handle the case when permissions are not available
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        EnvReader.loadEnv(this)
        SessionManager.initialize(this)
        
        // Request location permissions on first launch
        requestLocationPermissionsIfNeeded()

        setContent {
            SmartNotesApp()
        }
    }
    
    private fun requestLocationPermissionsIfNeeded() {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val hasRequestedPermissions = prefs.getBoolean("location_permissions_requested", false)
        
        if (!hasRequestedPermissions) {
            val fineLocationGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            val coarseLocationGranted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            if (!fineLocationGranted || !coarseLocationGranted) {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
            
            // Mark that we've requested permissions
            prefs.edit().putBoolean("location_permissions_requested", true).apply()
        }
    }
}

@Composable
fun SmartNotesApp() {
    val settingsViewModel: SettingsViewModel = viewModel();
    val isDarkMode = settingsViewModel.isDarkMode.collectAsState();
    val context = LocalContext.current

    SmartNotesTheme(isDarkMode.value) {
        val navController = rememberNavController()
        
        // Validate user exists in database on startup
        LaunchedEffect(Unit) {
            val userId = SessionManager.getCurrentUserId()
            if (userId != null) {
                val userRepository = UserRepository.getInstance(context)
                val user = userRepository.getUserById(userId).firstOrNull()
                if (user == null) {
                    // User doesn't exist in database - clear invalid session
                    SessionManager.clearSession()
                }
            }
        }
        
        // Check if user is logged in to determine start destination
        val startDestination = if (SessionManager.isLoggedIn()) "notes" else "login"

        Surface(color = MaterialTheme.colorScheme.background) {
            NavHost(
                navController = navController,
                startDestination = startDestination
            ) {
                composable("login" ) {
                    LoginScreenRoute(
                        onLoginSuccess = {
                            navController.navigate("notes") {
                                popUpTo("login") { inclusive = true }
                            }
                        },
                        onSignupRequest = {
                            navController.navigate("signup")
                        }
                    )
                }
                composable("signup") {
                    SignupScreenRoute(
                        onSignupSuccess = {
                            navController.navigate("login") {
                                popUpTo("signup") { inclusive = true }
                            }
                        }
                    )
                }
                composable("settings") {
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onBack = {
                            navController.navigate("notes")
                        },
                        onLogout = {
                            navController.navigate("login") {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }
                composable("notes") {
                    NotesListRoute(
                        onOpenNote = { noteId ->
                            navController.navigate("editor/$noteId")
                        },
                        onSettingsClick = {
                            navController.navigate("settings")
                        }
                    )
                }
                composable(
                    route = "editor/{noteId}",
                    arguments = listOf(navArgument("noteId") { type = NavType.LongType })
                ) { backStackEntry ->
                    val noteId = backStackEntry.arguments?.getLong("noteId") ?: 0L
                    NoteScreenRoute(
                        noteId = noteId,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
