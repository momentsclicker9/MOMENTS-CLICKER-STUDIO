package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.data.StudioPresets
import com.example.data.StudioRepository
import com.example.data.StudioUser
import com.example.ui.UsernameAvailability
import com.example.ui.components.HairlineCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioWordmark
import com.example.ui.components.YoutubeFilterPill
import com.example.ui.theme.StudioTheme

@Composable
fun SplashLoadingScreen(message: String = "Syncing studio workspace…") {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            StudioWordmark(compact = false)
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                color = StudioTheme.colors.accentRed,
                strokeWidth = 2.5.dp
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = StudioTheme.colors.secondaryText
            )
        }
    }
}

private enum class AuthTab(val label: String, val testTag: String) {
    LOGIN("Log In", "auth_tab_login"),
    SIGN_UP("Sign Up", "auth_tab_signup")
}

@Composable
fun AuthSignInScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var selectedTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(450L)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    val triggerGoogleAuth = {
        errorMessage = null
        isSigningIn = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isSigningIn = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isSigningIn = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isSigningIn = false
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            StudioWordmark(compact = false)

            // Minimal segmented Log In / Sign Up switcher
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StudioTheme.colors.chipFill,
                border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AuthTab.entries.forEach { tab ->
                        val active = selectedTab == tab
                        Surface(
                            onClick = {
                                selectedTab = tab
                                errorMessage = null
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = if (active) MaterialTheme.colorScheme.background else Color.Transparent,
                            border = if (active) BorderStroke(1.dp, StudioTheme.colors.hairline) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag(tab.testTag)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (active) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        StudioTheme.colors.secondaryText
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Focused, minimalist auth card
            HairlineCard(backgroundColor = MaterialTheme.colorScheme.background) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                    label = "auth_tab_content"
                ) { tab ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (tab == AuthTab.LOGIN) "Welcome back" else "Staff Sign Up",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (tab == AuthTab.LOGIN) {
                                    "Sign in to access your studio schedule and bookings."
                                } else {
                                    "Join Moments Clicker as crew and request Admin approval."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioTheme.colors.secondaryText,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (tab == AuthTab.SIGN_UP) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = StudioTheme.colors.cardFill,
                                border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MinimalStepRow("1", "Continue with your Google account")
                                    MinimalStepRow("2", "Pick your @username & primary shoot role")
                                    MinimalStepRow("3", "Wait for Studio Admin approval")
                                }
                            }
                        }

                        if (errorMessage != null) {
                            Surface(
                                color = StudioTheme.colors.accentSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = null,
                                        tint = StudioTheme.colors.accentRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = errorMessage ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioTheme.colors.accentRed
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = triggerGoogleAuth,
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioTheme.colors.accentRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag(
                                    if (tab == AuthTab.LOGIN) "google_sign_in_button"
                                    else "google_sign_up_button"
                                )
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (tab == AuthTab.LOGIN) "Signing in…" else "Creating account…",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            } else {
                                Icon(
                                    imageVector = if (tab == AuthTab.LOGIN) {
                                        Icons.AutoMirrored.Filled.Login
                                    } else {
                                        Icons.Filled.PersonAddAlt1
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (tab == AuthTab.LOGIN) {
                                        "Continue with Google"
                                    } else {
                                        "Sign up with Google"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        TextButton(
                            onClick = {
                                selectedTab = if (tab == AuthTab.LOGIN) AuthTab.SIGN_UP else AuthTab.LOGIN
                                errorMessage = null
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("switch_auth_tab_button")
                        ) {
                            Text(
                                text = if (tab == AuthTab.LOGIN) {
                                    "New staff member? Sign up"
                                } else {
                                    "Already registered? Log in"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = StudioTheme.colors.secondaryText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalStepRow(stepNumber: String, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(StudioTheme.colors.accentSoft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelSmall,
                color = StudioTheme.colors.accentRed
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingRegistrationScreen(
    initialDisplayName: String,
    accountEmail: String,
    canSetupAsAdmin: Boolean,
    usernameAvailability: UsernameAvailability,
    isSubmitting: Boolean,
    formError: String?,
    onUsernameChanged: (String) -> Unit,
    onSubmit: (fullName: String, username: String, phone: String, specialty: String, asAdmin: Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var username by remember {
        mutableStateOf(
            StudioRepository.normalizeUsername(
                initialDisplayName.ifBlank { accountEmail.substringBefore("@") }
            ).take(20)
        )
    }
    var phone by remember { mutableStateOf("") }
    var specialty by remember {
        mutableStateOf(if (canSetupAsAdmin) "Studio Owner" else StudioPresets.staffSpecialties.first())
    }

    LaunchedEffect(username) {
        if (username.isNotBlank()) onUsernameChanged(username)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioTheme.colors.accentRed,
        unfocusedBorderColor = StudioTheme.colors.hairline,
        focusedLabelColor = StudioTheme.colors.accentRed
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioWordmark(compact = true)
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                    modifier = Modifier.testTag("onboarding_sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign out",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (canSetupAsAdmin) {
                StatusPill(
                    text = "STUDIO OWNER (ADMIN) VERIFIED",
                    containerColor = StudioTheme.colors.successSoft,
                    contentColor = StudioTheme.colors.success
                )
            } else {
                StatusPill(
                    text = "NEW CREW REGISTRATION",
                    containerColor = StudioTheme.colors.accentSoft,
                    contentColor = StudioTheme.colors.accentRed
                )
            }

            Text(
                text = if (canSetupAsAdmin) "Set Up Studio Owner Profile" else "Create Staff Account",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = if (canSetupAsAdmin) {
                    "Signed in as $accountEmail. Finish your profile to unlock the Studio Admin dashboard."
                } else {
                    "Signed in as $accountEmail. Complete your crew details below — the Studio Admin will approve your access."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = StudioTheme.colors.secondaryText
            )

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_fullname_input")
            )

            OutlinedTextField(
                value = username,
                onValueChange = { raw ->
                    val cleaned = StudioRepository.normalizeUsername(raw)
                    username = cleaned
                    onUsernameChanged(cleaned)
                },
                label = { Text("Unique Username") },
                prefix = { Text("@") },
                singleLine = true,
                colors = fieldColors,
                supportingText = {
                    when (usernameAvailability) {
                        UsernameAvailability.Idle -> Text("3–30 lowercase letters, numbers, or underscores")
                        UsernameAvailability.Checking -> Text("Checking availability…")
                        UsernameAvailability.Available -> Text(
                            "@$username is available",
                            color = StudioTheme.colors.success
                        )
                        is UsernameAvailability.Unavailable -> Text(
                            usernameAvailability.reason,
                            color = StudioTheme.colors.accentRed
                        )
                    }
                },
                trailingIcon = {
                    when (usernameAvailability) {
                        UsernameAvailability.Checking -> CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        UsernameAvailability.Available -> Icon(
                            Icons.Filled.CheckCircle,
                            contentDescription = "Available",
                            tint = StudioTheme.colors.success
                        )
                        is UsernameAvailability.Unavailable -> Icon(
                            Icons.Filled.ErrorOutline,
                            contentDescription = "Unavailable",
                            tint = StudioTheme.colors.accentRed
                        )
                        UsernameAvailability.Idle -> Unit
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_username_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Mobile / WhatsApp Number") },
                placeholder = { Text("+91 98765 43210") },
                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_phone_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Primary Role",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val options = if (canSetupAsAdmin) {
                        StudioPresets.staffSpecialties
                    } else {
                        StudioPresets.staffSpecialties.filter { it != "Studio Owner" }
                    }
                    options.forEach { roleOption ->
                        YoutubeFilterPill(
                            label = roleOption,
                            selected = specialty == roleOption,
                            onClick = { specialty = roleOption }
                        )
                    }
                }
            }

            if (formError != null) {
                Surface(
                    color = StudioTheme.colors.accentSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formError,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.accentRed,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    onSubmit(fullName, username, phone, specialty, canSetupAsAdmin)
                },
                enabled = !isSubmitting && usernameAvailability !is UsernameAvailability.Unavailable,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioTheme.colors.accentRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_registration_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (canSetupAsAdmin) "Launch Studio Admin" else "Submit for Admin Approval",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun PendingApprovalScreen(
    user: StudioUser,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(StudioTheme.colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.HourglassTop,
                    contentDescription = "Awaiting approval",
                    tint = StudioTheme.colors.accentRed,
                    modifier = Modifier.size(34.dp)
                )
            }

            Text(
                text = "Awaiting Admin Approval",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Your staff account is in the studio review queue. As soon as the Studio Admin approves your access, your assigned shoot dates will appear here automatically.",
                style = MaterialTheme.typography.bodyMedium,
                color = StudioTheme.colors.secondaryText,
                textAlign = TextAlign.Center
            )

            HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(user.fullName, style = MaterialTheme.typography.titleMedium)
                        StatusPill(
                            text = "PENDING",
                            containerColor = StudioTheme.colors.accentSoft,
                            contentColor = StudioTheme.colors.accentRed
                        )
                    }
                    Text("@${user.username} • ${user.specialty}", style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.secondaryText)
                    Text(user.phone, style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.secondaryText)
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = StudioTheme.colors.success,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Listening live for approval updates…",
                    style = MaterialTheme.typography.labelMedium,
                    color = StudioTheme.colors.secondaryText
                )
            }

            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pending_sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun DisabledAccountScreen(
    user: StudioUser,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(StudioTheme.colors.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = "Account disabled",
                    tint = StudioTheme.colors.accentRed,
                    modifier = Modifier.size(34.dp)
                )
            }

            Text(
                text = "Account Access Paused",
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center
            )

            Text(
                text = "${user.fullName} (@${user.username}), your studio access has been disabled by the Studio Admin. Contact the studio owner if you believe this is a mistake.",
                style = MaterialTheme.typography.bodyMedium,
                color = StudioTheme.colors.secondaryText,
                textAlign = TextAlign.Center
            )

            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioTheme.colors.accentRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("disabled_sign_out_button")
            ) {
                Text("Sign Out", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
