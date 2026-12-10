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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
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
import com.example.data.StudioUser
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
            .background(
                Brush.verticalGradient(
                    listOf(
                        StudioTheme.colors.accentSoft.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.background
                    )
                )
            )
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
                color = StudioTheme.colors.accentGlow,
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
        kotlinx.coroutines.delay(950L)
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
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        StudioTheme.colors.accentSoft.copy(alpha = 0.35f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background
                    )
                )
            )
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
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            StudioWordmark(compact = false)

            // Futuristic purple-trimmed Log In / Sign Up switcher
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = StudioTheme.colors.cardFill,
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
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) StudioTheme.colors.accentSoft else Color.Transparent,
                            border = if (active) BorderStroke(1.dp, StudioTheme.colors.accentRed.copy(alpha = 0.65f)) else null,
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
                                        StudioTheme.colors.accentGlow
                                    } else {
                                        StudioTheme.colors.secondaryText
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Focused obsidian glass card
            HairlineCard(
                backgroundColor = StudioTheme.colors.cardFill,
                borderColor = StudioTheme.colors.accentRed.copy(alpha = 0.3f)
            ) {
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
                                text = if (tab == AuthTab.LOGIN) "Welcome back" else "Crew Sign Up",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (tab == AuthTab.LOGIN) {
                                    "Sign in to access your studio schedule, direct messages, and payouts."
                                } else {
                                    "Join Moments Clicker, pick your shoot roles, and request Admin approval."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = StudioTheme.colors.secondaryText,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (tab == AuthTab.SIGN_UP) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = StudioTheme.colors.chipFill,
                                border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MinimalStepRow("1", "Continue with your Google account")
                                    MinimalStepRow("2", "Select your shoot roles (multi-role supported)")
                                    MinimalStepRow("3", "Get approved & receive schedules and UPI payouts")
                                }
                            }
                        }

                        if (errorMessage != null) {
                            Surface(
                                color = StudioTheme.colors.dangerSoft,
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
                                        tint = StudioTheme.colors.danger,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = errorMessage ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioTheme.colors.danger
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = triggerGoogleAuth,
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(12.dp),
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
                                    "New crew member? Sign up"
                                } else {
                                    "Already registered? Log in"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = StudioTheme.colors.accentGlow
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
                color = StudioTheme.colors.accentGlow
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
    isSubmitting: Boolean,
    formError: String?,
    onSubmit: (fullName: String, phone: String, specialties: List<String>, asAdmin: Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var phone by remember { mutableStateOf("") }
    var selectedRoles by remember(canSetupAsAdmin) {
        mutableStateOf(
            if (canSetupAsAdmin) listOf("Studio Owner")
            else listOf(StudioPresets.staffSpecialties.first())
        )
    }
    var customRoleInput by remember { mutableStateOf("") }

    val availableRoles = remember(canSetupAsAdmin, selectedRoles) {
        val base = if (canSetupAsAdmin) {
            StudioPresets.staffSpecialties
        } else {
            StudioPresets.staffSpecialties.filter { it != "Studio Owner" }
        }
        (base + selectedRoles).distinct()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioTheme.colors.accentRed,
        unfocusedBorderColor = StudioTheme.colors.hairline,
        focusedLabelColor = StudioTheme.colors.accentGlow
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
                    contentColor = StudioTheme.colors.accentGlow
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
                    "Signed in as $accountEmail. Enter your details and pick all roles you handle — you can update them anytime after approval."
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your Studio Roles",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${selectedRoles.size} selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTheme.colors.accentGlow
                    )
                }
                Text(
                    text = "Tap multiple roles if you work across departments.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.secondaryText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableRoles.forEach { roleOption ->
                        val isSelected = selectedRoles.any { it.equals(roleOption, ignoreCase = true) }
                        YoutubeFilterPill(
                            label = roleOption,
                            selected = isSelected,
                            onClick = {
                                selectedRoles = if (isSelected) {
                                    if (selectedRoles.size > 1) {
                                        selectedRoles.filterNot { it.equals(roleOption, ignoreCase = true) }
                                    } else {
                                        selectedRoles
                                    }
                                } else {
                                    (selectedRoles + roleOption).distinct().take(12)
                                }
                            },
                            modifier = Modifier.testTag("onboarding_role_${roleOption.lowercase().replace(" ", "_")}")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customRoleInput,
                        onValueChange = { customRoleInput = it },
                        label = { Text("Add custom role (optional)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val trimmed = customRoleInput.trim()
                            if (trimmed.length >= 2) {
                                if (selectedRoles.none { it.equals(trimmed, ignoreCase = true) }) {
                                    selectedRoles = (selectedRoles + trimmed).take(12)
                                }
                                customRoleInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioTheme.colors.accentSoft)
                            .testTag("add_custom_onboarding_role_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add custom role",
                            tint = StudioTheme.colors.accentGlow
                        )
                    }
                }
            }

            if (formError != null) {
                Surface(
                    color = StudioTheme.colors.dangerSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = formError,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.danger,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = {
                    onSubmit(fullName, phone, selectedRoles, canSetupAsAdmin)
                },
                enabled = !isSubmitting && selectedRoles.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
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
                    tint = StudioTheme.colors.accentGlow,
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
                text = "Your staff account is in the studio review queue. As soon as the Studio Admin approves your access, your assigned shoot dates, messages, and payouts will unlock automatically.",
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
                            contentColor = StudioTheme.colors.accentGlow
                        )
                    }
                    Text(
                        text = user.rolesSummary(),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.accentGlow
                    )
                    Text(
                        text = listOf(user.phone, user.email).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.secondaryText
                    )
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
                    .background(StudioTheme.colors.dangerSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Block,
                    contentDescription = "Account disabled",
                    tint = StudioTheme.colors.danger,
                    modifier = Modifier.size(34.dp)
                )
            }

            Text(
                text = "Account Access Paused",
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center
            )

            Text(
                text = "${user.fullName}, your studio access has been disabled by the Studio Admin. Contact the studio owner if you believe this is a mistake.",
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
