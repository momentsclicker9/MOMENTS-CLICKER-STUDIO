package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AckStatus
import com.example.data.AppThemeMode
import com.example.data.ExternalIntents
import com.example.data.StaffAssignment
import com.example.data.StudioPresets
import com.example.data.StudioUser
import com.example.data.UiState
import com.example.ui.StaffViewModel
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HairlineCard
import com.example.ui.components.MonthlyCalendarGrid
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioDateUtils
import com.example.ui.components.StudioWordmark
import com.example.ui.components.YoutubeFilterPill
import com.example.ui.theme.StudioTheme

private enum class StaffTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    MY_DATES("My Dates", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "staff_tab_my_dates"),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.PersonOutline, "staff_tab_profile")
}

private enum class StaffDateFilter(val label: String) {
    ALL("All Shifts"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    COMPLETED("Completed")
}

@Composable
fun StaffHomeShell(
    staffUser: StudioUser,
    viewModel: StaffViewModel,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val assignmentsState by viewModel.assignmentsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val confirmingIds by viewModel.confirmingIds.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val assignments = (assignmentsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = remember(notifications) { notifications.count { it.unread() } }

    var currentTab by remember { mutableStateOf(StaffTab.MY_DATES) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback!!)
            viewModel.consumeFeedback()
        }
    }

    if (currentTab != StaffTab.MY_DATES) {
        BackHandler { currentTab = StaffTab.MY_DATES }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    Column {
                        HorizontalDivider(color = StudioTheme.colors.hairline)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.background,
                            tonalElevation = 0.dp
                        ) {
                            StaffTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = StudioTheme.colors.accentRed,
                                        selectedTextColor = StudioTheme.colors.accentRed,
                                        unselectedIconColor = StudioTheme.colors.secondaryText,
                                        unselectedTextColor = StudioTheme.colors.secondaryText,
                                        indicatorColor = StudioTheme.colors.accentSoft
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        StaffTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = StudioTheme.colors.accentRed,
                                    selectedTextColor = StudioTheme.colors.accentRed,
                                    unselectedIconColor = StudioTheme.colors.secondaryText,
                                    unselectedTextColor = StudioTheme.colors.secondaryText,
                                    indicatorColor = StudioTheme.colors.accentSoft
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                    VerticalDivider(color = StudioTheme.colors.hairline)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    when (currentTab) {
                        StaffTab.MY_DATES -> StaffMyDatesTab(
                            assignmentsState = assignmentsState,
                            confirmingIds = confirmingIds,
                            unreadNotifications = unreadCount,
                            onOpenNotifications = { showNotificationsSheet = true },
                            onConfirmShift = { viewModel.confirmShift(it) }
                        )

                        StaffTab.PROFILE -> StaffProfileTab(
                            user = staffUser,
                            assignments = assignments,
                            themeMode = themeMode,
                            onThemeModeChange = onThemeModeChange,
                            onUpdateProfile = { name, phone, spec, onDone ->
                                viewModel.updateProfile(name, phone, spec, onDone)
                            },
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        NotificationsSheet(
            notifications = notifications,
            onMarkAllRead = { viewModel.markAllNotificationsRead(notifications) },
            onMarkSingleRead = { viewModel.markNotificationRead(it) },
            onDismiss = { showNotificationsSheet = false }
        )
    }
}

@Composable
private fun StaffMyDatesTab(
    assignmentsState: UiState<List<StaffAssignment>>,
    confirmingIds: Set<String>,
    unreadNotifications: Int,
    onOpenNotifications: () -> Unit,
    onConfirmShift: (StaffAssignment) -> Unit
) {
    val context = LocalContext.current
    val today = remember { StudioDateUtils.todayIso() }
    var filter by remember { mutableStateOf(StaffDateFilter.ALL) }
    var calendarMode by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf<String?>(null) }

    val assignments = (assignmentsState as? UiState.Success)?.data.orEmpty()
    val markedDates = remember(assignments) { assignments.map { it.eventDate }.toSet() }

    val filtered = remember(assignments, filter, selectedDate, today) {
        assignments.filter { shift ->
            val matchesBucket = when (filter) {
                StaffDateFilter.ALL -> true
                StaffDateFilter.TODAY -> shift.eventDate == today
                StaffDateFilter.UPCOMING -> shift.eventDate > today
                StaffDateFilter.COMPLETED -> shift.eventDate < today
            }
            val matchesDate = selectedDate == null || shift.eventDate == selectedDate
            matchesBucket && matchesDate
        }
    }

    val todayShifts = remember(filtered, today) { filtered.filter { it.eventDate == today } }
    val upcomingShifts = remember(filtered, today) { filtered.filter { it.eventDate > today } }
    val completedShifts = remember(filtered, today) { filtered.filter { it.eventDate < today }.reversed() }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            StudioWordmark(compact = true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { calendarMode = !calendarMode },
                    modifier = Modifier.testTag("staff_toggle_calendar_button")
                ) {
                    Icon(
                        imageVector = if (calendarMode) Icons.Filled.ViewAgenda else Icons.Filled.CalendarMonth,
                        contentDescription = if (calendarMode) "Switch to list view" else "Switch to calendar view",
                        tint = if (calendarMode) StudioTheme.colors.accentRed else MaterialTheme.colorScheme.onBackground
                    )
                }
                NotificationBellButton(
                    unreadCount = unreadNotifications,
                    onClick = onOpenNotifications
                )
            }
        }

        HorizontalDivider(color = StudioTheme.colors.hairline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StaffDateFilter.entries.forEach { item ->
                YoutubeFilterPill(
                    label = item.label,
                    selected = filter == item,
                    onClick = { filter = item },
                    modifier = Modifier.testTag("staff_filter_${item.name.lowercase()}")
                )
            }
        }

        when (assignmentsState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = StudioTheme.colors.accentRed)
                }
            }
            is UiState.Error -> {
                EmptyStateView(
                    icon = Icons.Filled.EventAvailable,
                    title = "Unable to load your shifts",
                    subtitle = assignmentsState.message
                )
            }
            is UiState.Success -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (calendarMode) {
                        item(key = "staff_calendar") {
                            MonthlyCalendarGrid(
                                markedDates = markedDates,
                                selectedDate = selectedDate,
                                onSelectDate = { selectedDate = it }
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        item(key = "staff_empty") {
                            EmptyStateView(
                                icon = Icons.Filled.EventAvailable,
                                title = "No assigned shifts",
                                subtitle = "When the Studio Admin assigns you to a shoot date, it will sync right here in real time."
                            )
                        }
                    } else {
                        if (todayShifts.isNotEmpty()) {
                            item(key = "section_today") {
                                Text("Today", style = MaterialTheme.typography.titleMedium, color = StudioTheme.colors.accentRed)
                            }
                            items(todayShifts, key = { it.id }) { shift ->
                                StaffShiftCard(
                                    assignment = shift,
                                    isConfirming = shift.id in confirmingIds,
                                    onMapsClick = {
                                        ExternalIntents.openGoogleMaps(context, shift.mapsUrl, shift.venueName)
                                    },
                                    onConfirmClick = { onConfirmShift(shift) }
                                )
                            }
                        }

                        if (upcomingShifts.isNotEmpty()) {
                            item(key = "section_upcoming") {
                                Text(
                                    "Upcoming",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(top = if (todayShifts.isNotEmpty()) 6.dp else 0.dp)
                                )
                            }
                            items(upcomingShifts, key = { it.id }) { shift ->
                                StaffShiftCard(
                                    assignment = shift,
                                    isConfirming = shift.id in confirmingIds,
                                    onMapsClick = {
                                        ExternalIntents.openGoogleMaps(context, shift.mapsUrl, shift.venueName)
                                    },
                                    onConfirmClick = { onConfirmShift(shift) }
                                )
                            }
                        }

                        if (completedShifts.isNotEmpty()) {
                            item(key = "section_completed") {
                                Text(
                                    "Completed",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = StudioTheme.colors.secondaryText,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(completedShifts, key = { it.id }) { shift ->
                                StaffShiftCard(
                                    assignment = shift,
                                    isConfirming = shift.id in confirmingIds,
                                    onMapsClick = {
                                        ExternalIntents.openGoogleMaps(context, shift.mapsUrl, shift.venueName)
                                    },
                                    onConfirmClick = { onConfirmShift(shift) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffShiftCard(
    assignment: StaffAssignment,
    isConfirming: Boolean,
    onMapsClick: () -> Unit,
    onConfirmClick: () -> Unit
) {
    val isConfirmed = assignment.ackStatusEnum() == AckStatus.CONFIRMED
    HairlineCard(
        modifier = Modifier.testTag("staff_shift_card_${assignment.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 1: Date & Day + Duty Role pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = StudioDateUtils.formatDisplayDate(assignment.eventDate),
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioTheme.colors.accentRed
                )
                StatusPill(
                    text = assignment.dutyRole.uppercase(),
                    containerColor = StudioTheme.colors.chipFill,
                    contentColor = MaterialTheme.colorScheme.onBackground
                )
            }

            // Row 2: Event & Client Name
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = assignment.eventName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Client: ${assignment.clientName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.secondaryText
                )
            }

            // Row 3: Reporting Time & Co-Crew
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = StudioTheme.colors.secondaryText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Report at ${assignment.reportingTime}  •  Shoot ${assignment.startTime} – ${assignment.endTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.secondaryText
                )
            }

            if (assignment.coCrewNames.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Groups,
                        contentDescription = null,
                        tint = StudioTheme.colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Co-Crew: ${assignment.coCrewNames.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.secondaryText
                    )
                }
            }

            // Row 4: Venue + Maps button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = StudioTheme.colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = assignment.venueName,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.secondaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    onClick = onMapsClick,
                    shape = RoundedCornerShape(8.dp),
                    color = StudioTheme.colors.chipFill,
                    modifier = Modifier.testTag("staff_maps_button_${assignment.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text("Maps", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (assignment.notes.isNotBlank()) {
                Text(
                    text = "Notes: ${assignment.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.secondaryText
                )
            }

            // Row 5: Confirm Shift button or Confirmed ✓ outlined pill
            if (isConfirmed) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = StudioTheme.colors.successSoft,
                    border = BorderStroke(1.dp, StudioTheme.colors.success),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("shift_confirmed_pill_${assignment.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Confirmed",
                            tint = StudioTheme.colors.success,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Confirmed ✓",
                            style = MaterialTheme.typography.labelLarge,
                            color = StudioTheme.colors.success
                        )
                    }
                }
            } else {
                Button(
                    onClick = onConfirmClick,
                    enabled = !isConfirming,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioTheme.colors.accentRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_shift_button_${assignment.id}")
                ) {
                    if (isConfirming) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Confirm Shift", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun StaffProfileTab(
    user: StudioUser,
    assignments: List<StaffAssignment>,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onUpdateProfile: (String, String, String, () -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val today = remember { StudioDateUtils.todayIso() }
    val completedCount = remember(assignments, today) { assignments.count { it.eventDate < today } }
    val upcomingCount = remember(assignments, today) { assignments.count { it.eventDate >= today } }
    var showEditSheet by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Profile", style = MaterialTheme.typography.headlineLarge)
            IconButton(
                onClick = { showEditSheet = true },
                modifier = Modifier.testTag("staff_edit_profile_button")
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit profile")
            }
        }

        HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(StudioTheme.colors.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = user.fullName.firstOrNull()?.uppercase() ?: "S",
                        style = MaterialTheme.typography.headlineLarge,
                        color = StudioTheme.colors.accentRed
                    )
                }
                Text(user.fullName, style = MaterialTheme.typography.headlineMedium)
                Text("@${user.username}", style = MaterialTheme.typography.bodyMedium, color = StudioTheme.colors.secondaryText)
                StatusPill(
                    text = user.specialty.uppercase(),
                    containerColor = StudioTheme.colors.successSoft,
                    contentColor = StudioTheme.colors.success
                )
                Text(user.phone, style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.secondaryText)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HairlineCard(
                modifier = Modifier.weight(1f),
                backgroundColor = StudioTheme.colors.cardFill
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(upcomingCount.toString(), style = MaterialTheme.typography.headlineLarge, color = StudioTheme.colors.accentRed)
                    Text("Upcoming Shoots", style = MaterialTheme.typography.labelMedium, color = StudioTheme.colors.secondaryText)
                }
            }
            HairlineCard(
                modifier = Modifier.weight(1f),
                backgroundColor = StudioTheme.colors.cardFill
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(completedCount.toString(), style = MaterialTheme.typography.headlineLarge, color = StudioTheme.colors.success)
                    Text("Shoots Completed", style = MaterialTheme.typography.labelMedium, color = StudioTheme.colors.secondaryText)
                }
            }
        }

        HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("Theme Mode", style = MaterialTheme.typography.titleMedium)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        YoutubeFilterPill(
                            label = mode.label,
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onSignOut,
            border = BorderStroke(1.dp, StudioTheme.colors.hairline),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("staff_sign_out_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Sign Out", style = MaterialTheme.typography.labelLarge)
        }
    }

    if (showEditSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var fullName by remember(user) { mutableStateOf(user.fullName) }
        var phone by remember(user) { mutableStateOf(user.phone) }
        var specialty by remember(user) { mutableStateOf(user.specialty) }

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = StudioTheme.colors.accentRed,
            unfocusedBorderColor = StudioTheme.colors.hairline,
            focusedLabelColor = StudioTheme.colors.accentRed
        )

        ModalBottomSheet(
            onDismissRequest = { showEditSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Edit Profile", style = MaterialTheme.typography.headlineMedium)
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Mobile Number") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Primary Role", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioPresets.staffSpecialties.filter { it != "Studio Owner" }.forEach { spec ->
                        YoutubeFilterPill(
                            label = spec,
                            selected = specialty == spec,
                            onClick = { specialty = spec }
                        )
                    }
                }
                Button(
                    onClick = {
                        onUpdateProfile(fullName, phone, specialty) {
                            showEditSheet = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioTheme.colors.accentRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Save Changes", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
