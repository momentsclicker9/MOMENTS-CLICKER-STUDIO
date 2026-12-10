package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutFromStudio
import com.example.data.AppThemeMode
import com.example.data.StudioRepository
import com.example.data.StudioUser
import com.example.data.ThemePreferences
import com.example.ui.AdminViewModel
import com.example.ui.SessionRoute
import com.example.ui.SessionViewModel
import com.example.ui.StaffViewModel
import com.example.ui.screens.AdminHomeShell
import com.example.ui.screens.AuthSignInScreen
import com.example.ui.screens.DisabledAccountScreen
import com.example.ui.screens.OnboardingRegistrationScreen
import com.example.ui.screens.PendingApprovalScreen
import com.example.ui.screens.SplashLoadingScreen
import com.example.ui.screens.StaffHomeShell
import com.example.ui.theme.MomentsClickerTheme
import com.example.ui.theme.StudioTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.remoteconfig.remoteConfig
import android.util.Log
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val themePrefs = ThemePreferences(applicationContext)
        
        val remoteConfig = Firebase.remoteConfig
        remoteConfig.fetchAndActivate()
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val latestVersion = remoteConfig.getString("latest_version")
                    val currentVersion = packageManager.getPackageInfo(packageName, 0).versionName
                    if (latestVersion.isNotEmpty() && latestVersion != currentVersion) {
                        Log.i("MainActivity", "Update available! Current: $currentVersion, Latest: $latestVersion")
                        // In a real app, you would show an update dialog here
                    } else {
                        Log.i("MainActivity", "App is up to date. Current: $currentVersion")
                    }
                } else {
                    Log.w("MainActivity", "Remote config fetch failed.")
                }
            }

        setContent {
            val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle(initialValue = AppThemeMode.DARK)
            val coroutineScope = rememberCoroutineScope()
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            MomentsClickerTheme(darkTheme = darkTheme) {
                MomentsClickerAppRoot(
                    themeMode = themeMode,
                    onThemeModeChange = { next ->
                        coroutineScope.launch { themePrefs.setThemeMode(next) }
                    }
                )
            }
        }
    }
}

@Composable
fun MomentsClickerAppRoot(
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val signedInUser = currentUser
    if (signedInUser == null) {
        AuthSignInScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = signedInUser.uid
        val onSignOut: () -> Unit = {
            signOutFromStudio(
                credentialManager = credentialManager,
                scope = scope,
                onSignOutComplete = { currentUser = null }
            )
        }
        key(uid) {
            AuthenticatedStudioSession(
                uid = uid,
                displayName = signedInUser.displayName.orEmpty(),
                email = signedInUser.email.orEmpty(),
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                onSignOut = onSignOut
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioSession(
    uid: String,
    displayName: String,
    email: String,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val sessionViewModel: SessionViewModel = viewModel(
        key = "session_$uid",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = StudioRepository(app)
                SessionViewModel(repo, uid)
            }
        }
    )

    val route by sessionViewModel.sessionRoute.collectAsStateWithLifecycle()
    val isSubmitting by sessionViewModel.isSubmitting.collectAsStateWithLifecycle()
    val formError by sessionViewModel.formError.collectAsStateWithLifecycle()

    when (val state = route) {
        SessionRoute.Loading -> SplashLoadingScreen()

        is SessionRoute.NeedsOnboarding -> OnboardingRegistrationScreen(
            initialDisplayName = displayName,
            accountEmail = email,
            canSetupAsAdmin = state.canSetupAsAdmin,
            isSubmitting = isSubmitting,
            formError = formError,
            onSubmit = { fullName, phone, specialties, asAdmin ->
                sessionViewModel.submitOnboarding(fullName, phone, specialties, asAdmin)
            },
            onSignOut = onSignOut
        )

        is SessionRoute.PendingApproval -> PendingApprovalScreen(
            user = state.user,
            onSignOut = onSignOut
        )

        is SessionRoute.DisabledAccount -> DisabledAccountScreen(
            user = state.user,
            onSignOut = onSignOut
        )

        is SessionRoute.AdminHome -> AdminSessionEntry(
            adminUser = state.user,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onSignOut = onSignOut
        )

        is SessionRoute.StaffHome -> StaffSessionEntry(
            staffUser = state.user,
            themeMode = themeMode,
            onThemeModeChange = onThemeModeChange,
            onSignOut = onSignOut
        )

        is SessionRoute.Error -> Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Unable to sync studio session", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = state.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTheme.colors.secondaryText,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onSignOut,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioTheme.colors.accentRed,
                        contentColor = Color.White
                    )
                ) {
                    Text("Sign Out & Retry")
                }
            }
        }
    }
}

@Composable
private fun AdminSessionEntry(
    adminUser: StudioUser,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val adminViewModel: AdminViewModel = viewModel(
        key = "admin_${adminUser.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                AdminViewModel(StudioRepository(app), adminUser)
            }
        }
    )
    AdminHomeShell(
        adminUser = adminUser,
        viewModel = adminViewModel,
        themeMode = themeMode,
        onThemeModeChange = onThemeModeChange,
        onSignOut = onSignOut
    )
}

@Composable
private fun StaffSessionEntry(
    staffUser: StudioUser,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val staffViewModel: StaffViewModel = viewModel(
        key = "staff_${staffUser.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                StaffViewModel(StudioRepository(app), staffUser)
            }
        }
    )
    StaffHomeShell(
        staffUser = staffUser,
        viewModel = staffViewModel,
        themeMode = themeMode,
        onThemeModeChange = onThemeModeChange,
        onSignOut = onSignOut
    )
}
