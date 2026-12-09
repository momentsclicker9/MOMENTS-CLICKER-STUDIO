package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AckStatus
import com.example.data.AppThemeMode
import com.example.data.ExternalIntents
import com.example.data.PaymentStatus
import com.example.data.QrImageHelper
import com.example.data.StaffAssignment
import com.example.data.StaffPayment
import com.example.data.StudioMessage
import com.example.data.StudioNotificationHelper
import com.example.data.StudioPresets
import com.example.data.StudioSystemNotificationBridge
import com.example.data.StudioUser
import com.example.data.UiState
import com.example.data.UserRole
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
    MESSAGES("Messages", Icons.Filled.Forum, Icons.Outlined.Forum, "staff_tab_messages"),
    PAYMENTS("Payments", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "staff_tab_payments"),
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
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
    val studioProfile by viewModel.studioProfileState.collectAsStateWithLifecycle()
    val confirmingIds by viewModel.confirmingIds.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val assignments = (assignmentsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()

    val unreadCount = remember(notifications) { notifications.count { it.unread() } }
    val unreadMessagesCount = remember(messages) {
        messages.count { it.unread() && it.senderRole == UserRole.ADMIN.name }
    }

    var currentTab by remember { mutableStateOf(StaffTab.MY_DATES) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showStudioDetailsSheet by remember { mutableStateOf(false) }
    var showUpiSetupSheet by remember { mutableStateOf(false) }

    val appContext = LocalContext.current
    StudioSystemNotificationBridge(
        userUid = staffUser.uid,
        notificationsState = notificationsState
    )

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
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            StaffTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        StaffTabIcon(
                                            tab = tab,
                                            selected = selected,
                                            badgeCount = if (tab == StaffTab.MESSAGES) unreadMessagesCount else 0
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = StudioTheme.colors.accentGlow,
                                        selectedTextColor = StudioTheme.colors.accentGlow,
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
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        StaffTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    StaffTabIcon(
                                        tab = tab,
                                        selected = selected,
                                        badgeCount = if (tab == StaffTab.MESSAGES) unreadMessagesCount else 0
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = StudioTheme.colors.accentGlow,
                                    selectedTextColor = StudioTheme.colors.accentGlow,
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
                            studioName = studioProfile.displayStudioName(),
                            assignmentsState = assignmentsState,
                            confirmingIds = confirmingIds,
                            unreadNotifications = unreadCount,
                            onOpenStudioDetails = { showStudioDetailsSheet = true },
                            onOpenNotifications = { showNotificationsSheet = true },
                            onConfirmShift = { viewModel.confirmShift(it) }
                        )

                        StaffTab.MESSAGES -> StaffMessagesTab(
                            messagesState = messagesState,
                            busy = busy,
                            unreadNotifications = unreadCount,
                            onOpenNotifications = { showNotificationsSheet = true },
                            onMarkRead = { viewModel.markMessagesRead(messages) },
                            onSendMessage = { body, onSent -> viewModel.sendReplyToAdmin(body, onSent) }
                        )

                        StaffTab.PAYMENTS -> StaffPaymentsTab(
                            user = staffUser,
                            paymentsState = paymentsState,
                            unreadNotifications = unreadCount,
                            onOpenNotifications = { showNotificationsSheet = true },
                            onOpenUpiSetup = { showUpiSetupSheet = true }
                        )

                        StaffTab.PROFILE -> StaffProfileTab(
                            user = staffUser,
                            assignments = assignments,
                            payments = payments,
                            themeMode = themeMode,
                            busy = busy,
                            onThemeModeChange = onThemeModeChange,
                            onOpenUpiSetup = { showUpiSetupSheet = true },
                            onUpdateProfile = { name, phone, roles, onDone ->
                                viewModel.updateProfile(name, phone, roles, onDone)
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
            onMarkAllRead = {
                viewModel.markAllNotificationsRead(notifications)
                StudioNotificationHelper.cancelAllSystemNotifications(appContext)
            },
            onClearAll = {
                viewModel.clearAllNotifications(notifications)
                StudioNotificationHelper.cancelAllSystemNotifications(appContext)
            },
            onMarkSingleRead = {
                viewModel.markNotificationRead(it)
                StudioNotificationHelper.cancelSystemNotification(appContext, it)
            },
            onDeleteSingle = {
                viewModel.deleteNotification(it)
                StudioNotificationHelper.cancelSystemNotification(appContext, it)
            },
            onDismiss = { showNotificationsSheet = false }
        )
    }

    if (showStudioDetailsSheet) {
        StudioDetailsSheet(
            profile = studioProfile,
            canEdit = false,
            onDismiss = { showStudioDetailsSheet = false }
        )
    }

    if (showUpiSetupSheet) {
        StaffUpiSetupSheet(
            currentUpiId = staffUser.upiId,
            currentQrBase64 = staffUser.upiQrBase64,
            busy = busy,
            onSave = { upi, qr, onDone ->
                viewModel.updatePaymentDetails(upi, qr, onDone)
            },
            onDismiss = { showUpiSetupSheet = false }
        )
    }
}

@Composable
private fun StaffTabIcon(tab: StaffTab, selected: Boolean, badgeCount: Int) {
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = StudioTheme.colors.accentRed) {
                    Text(badgeCount.toString())
                }
            }
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label
            )
        }
    } else {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.label
        )
    }
}

@Composable
private fun StaffMyDatesTab(
    studioName: String,
    assignmentsState: UiState<List<StaffAssignment>>,
    confirmingIds: Set<String>,
    unreadNotifications: Int,
    onOpenStudioDetails: () -> Unit,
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
            StudioWordmark(
                compact = true,
                studioName = studioName,
                onClick = onOpenStudioDetails
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { calendarMode = !calendarMode },
                    modifier = Modifier.testTag("staff_toggle_calendar_button")
                ) {
                    Icon(
                        imageVector = if (calendarMode) Icons.Filled.ViewAgenda else Icons.Filled.CalendarMonth,
                        contentDescription = if (calendarMode) "Switch to list view" else "Switch to calendar view",
                        tint = if (calendarMode) StudioTheme.colors.accentGlow else MaterialTheme.colorScheme.onBackground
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
                                Text("Today", style = MaterialTheme.typography.titleMedium, color = StudioTheme.colors.accentGlow)
                            }
                            items(todayShifts, key = { it.id }) { shift ->
                                StaffShiftCard(
                                    assignment = shift,
                                    isConfirming = shift.id in confirmingIds,
                                    onMapsClick = { ExternalIntents.openGoogleMaps(context, shift.mapsUrl, shift.venueName) },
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
                                    onMapsClick = { ExternalIntents.openGoogleMaps(context, shift.mapsUrl, shift.venueName) },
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
                                    onMapsClick = { ExternalIntents.openGoogleMaps(context, shift.mapsUrl, shift.venueName) },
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
private fun StaffMessagesTab(
    messagesState: UiState<List<StudioMessage>>,
    busy: Boolean,
    unreadNotifications: Int,
    onOpenNotifications: () -> Unit,
    onMarkRead: () -> Unit,
    onSendMessage: (String, () -> Unit) -> Unit
) {
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            onMarkRead()
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioTheme.colors.accentRed,
        unfocusedBorderColor = StudioTheme.colors.hairline,
        focusedLabelColor = StudioTheme.colors.accentGlow
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Studio Admin Chat", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Direct messages & schedule updates",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.accentGlow
                )
            }
            NotificationBellButton(
                unreadCount = unreadNotifications,
                onClick = onOpenNotifications
            )
        }
        HorizontalDivider(color = StudioTheme.colors.hairline)

        when (messagesState) {
            UiState.Loading -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = StudioTheme.colors.accentRed)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    EmptyStateView(
                        icon = Icons.Filled.Forum,
                        title = "Unable to load messages",
                        subtitle = messagesState.message
                    )
                }
            }
            is UiState.Success -> {
                if (messages.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        EmptyStateView(
                            icon = Icons.Filled.Forum,
                            title = "No messages yet",
                            subtitle = "Messages from Studio Admin appear here immediately. You can also send a quick message below."
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            MessageBubble(
                                message = msg,
                                isMine = msg.senderRole == UserRole.STAFF.name
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = StudioTheme.colors.hairline)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Message Studio Admin…") },
                colors = fieldColors,
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("staff_message_input")
            )
            IconButton(
                onClick = {
                    val clean = draft.trim()
                    if (clean.isNotEmpty() && !busy) {
                        onSendMessage(clean) { draft = "" }
                    }
                },
                enabled = draft.trim().isNotEmpty() && !busy,
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(
                        if (draft.trim().isNotEmpty()) StudioTheme.colors.accentRed
                        else StudioTheme.colors.chipFill
                    )
                    .testTag("staff_send_message_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send message",
                    tint = if (draft.trim().isNotEmpty()) Color.White else StudioTheme.colors.secondaryText
                )
            }
        }
    }
}

@Composable
private fun StaffPaymentsTab(
    user: StudioUser,
    paymentsState: UiState<List<StaffPayment>>,
    unreadNotifications: Int,
    onOpenNotifications: () -> Unit,
    onOpenUpiSetup: () -> Unit
) {
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val totalReceived = remember(payments) {
        payments.filter { it.statusEnum() == PaymentStatus.PAID }.sumOf { it.amountInr }
    }
    val totalPending = remember(payments) {
        payments.filter { it.statusEnum() == PaymentStatus.PENDING }.sumOf { it.amountInr }
    }
    val qrBitmap = remember(user.upiQrBase64) {
        QrImageHelper.decodeBase64ToBitmap(user.upiQrBase64)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Payments & UPI", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Receive studio payouts directly",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.accentGlow
                )
            }
            NotificationBellButton(
                unreadCount = unreadNotifications,
                onClick = onOpenNotifications
            )
        }
        HorizontalDivider(color = StudioTheme.colors.hairline)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "payout_stats") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HairlineCard(
                        modifier = Modifier.weight(1f),
                        backgroundColor = StudioTheme.colors.cardFill,
                        borderColor = StudioTheme.colors.success.copy(alpha = 0.35f)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "₹${totalReceived.toInt()}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = StudioTheme.colors.success
                            )
                            Text(
                                text = "Total Received",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioTheme.colors.secondaryText
                            )
                        }
                    }
                    HairlineCard(
                        modifier = Modifier.weight(1f),
                        backgroundColor = StudioTheme.colors.cardFill,
                        borderColor = StudioTheme.colors.accentRed.copy(alpha = 0.35f)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "₹${totalPending.toInt()}",
                                style = MaterialTheme.typography.headlineLarge,
                                color = StudioTheme.colors.accentGlow
                            )
                            Text(
                                text = "Scheduled / Pending",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioTheme.colors.secondaryText
                            )
                        }
                    }
                }
            }

            item(key = "upi_card") {
                HairlineCard(
                    backgroundColor = StudioTheme.colors.cardFill,
                    borderColor = StudioTheme.colors.accentRed.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "YOUR PAYOUT UPI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTheme.colors.accentGlow
                                )
                                Text(
                                    text = user.upiId.ifBlank { "Not added yet" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (user.upiId.isNotBlank()) {
                                        MaterialTheme.colorScheme.onBackground
                                    } else {
                                        StudioTheme.colors.secondaryText
                                    }
                                )
                            }
                            StatusPill(
                                text = if (user.hasPaymentDetails()) "READY" else "SETUP",
                                containerColor = if (user.hasPaymentDetails()) StudioTheme.colors.successSoft else StudioTheme.colors.accentSoft,
                                contentColor = if (user.hasPaymentDetails()) StudioTheme.colors.success else StudioTheme.colors.accentGlow
                            )
                        }

                        if (qrBitmap != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                modifier = Modifier.size(164.dp)
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Your payment QR code",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onOpenUpiSetup,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioTheme.colors.accentRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("open_upi_setup_button")
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (user.hasPaymentDetails()) "Edit UPI ID / QR Code" else "Add UPI ID or QR Code",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item(key = "history_header") {
                Text("Payout History (${payments.size})", style = MaterialTheme.typography.titleMedium)
            }

            when (paymentsState) {
                UiState.Loading -> {
                    item(key = "payments_loading") {
                        Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = StudioTheme.colors.accentRed)
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "payments_err") {
                        EmptyStateView(
                            icon = Icons.Filled.AccountBalanceWallet,
                            title = "Unable to load payouts",
                            subtitle = paymentsState.message
                        )
                    }
                }
                is UiState.Success -> {
                    if (payments.isEmpty()) {
                        item(key = "payments_empty") {
                            EmptyStateView(
                                icon = Icons.Filled.AccountBalanceWallet,
                                title = "No payouts recorded yet",
                                subtitle = "Once the Studio Admin records a payment for your shoots, it will appear here in real time."
                            )
                        }
                    } else {
                        items(payments, key = { it.id }) { payment ->
                            val isPaid = payment.statusEnum() == PaymentStatus.PAID
                            HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "₹${payment.amountInr.toInt()}${if (payment.shootTitle.isNotBlank()) " • ${payment.shootTitle}" else ""}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        if (payment.note.isNotBlank()) {
                                            Text(
                                                text = payment.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StudioTheme.colors.secondaryText
                                            )
                                        }
                                        if (payment.referenceId.isNotBlank()) {
                                            Text(
                                                text = "UTR / Ref: ${payment.referenceId}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StudioTheme.colors.accentGlow
                                            )
                                        }
                                        Text(
                                            text = StudioDateUtils.formatTimestamp(payment.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioTheme.colors.secondaryText
                                        )
                                    }
                                    StatusPill(
                                        text = if (isPaid) "PAID" else "PENDING",
                                        containerColor = if (isPaid) StudioTheme.colors.successSoft else StudioTheme.colors.accentSoft,
                                        contentColor = if (isPaid) StudioTheme.colors.success else StudioTheme.colors.accentGlow
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffShiftCard(
    assignment: StaffAssignment,
    isConfirming: Boolean,
    onMapsClick: () -> Unit,
    onConfirmClick: () -> Unit
) {
    val isConfirmed = assignment.ackStatusEnum() == AckStatus.CONFIRMED
    val roles = remember(assignment.dutyRoles, assignment.dutyRole) { assignment.resolvedDutyRoles() }

    HairlineCard(
        modifier = Modifier.testTag("staff_shift_card_${assignment.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = StudioDateUtils.formatDisplayDate(assignment.eventDate),
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioTheme.colors.accentGlow
                )
                StatusPill(
                    text = if (isConfirmed) "CONFIRMED" else "ACTION NEEDED",
                    containerColor = if (isConfirmed) StudioTheme.colors.successSoft else StudioTheme.colors.accentSoft,
                    contentColor = if (isConfirmed) StudioTheme.colors.success else StudioTheme.colors.accentGlow
                )
            }

            // Multi-role chips
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                roles.forEach { role ->
                    StatusPill(
                        text = role.uppercase(),
                        containerColor = StudioTheme.colors.chipFill,
                        contentColor = StudioTheme.colors.accentGlow
                    )
                }
            }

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
    payments: List<StaffPayment>,
    themeMode: AppThemeMode,
    busy: Boolean,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onOpenUpiSetup: () -> Unit,
    onUpdateProfile: (String, String, List<String>, () -> Unit) -> Unit,
    onSignOut: () -> Unit
) {
    val today = remember { StudioDateUtils.todayIso() }
    val completedCount = remember(assignments, today) { assignments.count { it.eventDate < today } }
    val upcomingCount = remember(assignments, today) { assignments.count { it.eventDate >= today } }
    val totalEarned = remember(payments) {
        payments.filter { it.statusEnum() == PaymentStatus.PAID }.sumOf { it.amountInr }
    }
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
                Icon(Icons.Filled.Edit, contentDescription = "Edit profile & roles")
            }
        }

        HairlineCard(
            backgroundColor = StudioTheme.colors.cardFill,
            borderColor = StudioTheme.colors.accentRed.copy(alpha = 0.35f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        color = StudioTheme.colors.accentGlow
                    )
                }
                Text(user.fullName, style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = listOf(user.phone, user.email).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.secondaryText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    user.resolvedSpecialties().forEach { role ->
                        StatusPill(
                            text = role.uppercase(),
                            containerColor = StudioTheme.colors.accentSoft,
                            contentColor = StudioTheme.colors.accentGlow
                        )
                    }
                }
                OutlinedButton(
                    onClick = { showEditSheet = true },
                    border = BorderStroke(1.dp, StudioTheme.colors.accentRed.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = null, tint = StudioTheme.colors.accentGlow, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Edit Roles & Info", color = StudioTheme.colors.accentGlow)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HairlineCard(
                modifier = Modifier.weight(1f),
                backgroundColor = StudioTheme.colors.cardFill
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(upcomingCount.toString(), style = MaterialTheme.typography.headlineMedium, color = StudioTheme.colors.accentGlow)
                    Text("Upcoming", style = MaterialTheme.typography.labelSmall, color = StudioTheme.colors.secondaryText)
                }
            }
            HairlineCard(
                modifier = Modifier.weight(1f),
                backgroundColor = StudioTheme.colors.cardFill
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(completedCount.toString(), style = MaterialTheme.typography.headlineMedium, color = StudioTheme.colors.success)
                    Text("Completed", style = MaterialTheme.typography.labelSmall, color = StudioTheme.colors.secondaryText)
                }
            }
            HairlineCard(
                modifier = Modifier.weight(1f),
                backgroundColor = StudioTheme.colors.cardFill
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("₹${totalEarned.toInt()}", style = MaterialTheme.typography.headlineMedium, color = StudioTheme.colors.success)
                    Text("Earned", style = MaterialTheme.typography.labelSmall, color = StudioTheme.colors.secondaryText)
                }
            }
        }

        HairlineCard(
            onClick = onOpenUpiSetup,
            backgroundColor = StudioTheme.colors.cardFill
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.QrCode2, contentDescription = null, tint = StudioTheme.colors.accentGlow)
                    Column {
                        Text("UPI ID & QR Code", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = user.upiId.ifBlank { "Tap to configure payout details" },
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTheme.colors.secondaryText
                        )
                    }
                }
                Text("Edit", style = MaterialTheme.typography.labelLarge, color = StudioTheme.colors.accentGlow)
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
                    Icon(Icons.Filled.DarkMode, contentDescription = null, tint = StudioTheme.colors.accentGlow, modifier = Modifier.size(20.dp))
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
        var selectedRoles by remember(user) { mutableStateOf(user.resolvedSpecialties()) }
        var customRoleInput by remember { mutableStateOf("") }

        val allRoleChips = remember(selectedRoles) {
            (StudioPresets.staffSpecialties.filter { it != "Studio Owner" } + selectedRoles).distinct()
        }

        val fieldColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = StudioTheme.colors.accentRed,
            unfocusedBorderColor = StudioTheme.colors.hairline,
            focusedLabelColor = StudioTheme.colors.accentGlow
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
                Text("Edit Profile & Roles", style = MaterialTheme.typography.headlineMedium)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Your Studio Roles (Multi-Select)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${selectedRoles.size} selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTheme.colors.accentGlow
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allRoleChips.forEach { spec ->
                        val isSelected = selectedRoles.any { it.equals(spec, ignoreCase = true) }
                        YoutubeFilterPill(
                            label = spec,
                            selected = isSelected,
                            onClick = {
                                selectedRoles = if (isSelected) {
                                    if (selectedRoles.size > 1) {
                                        selectedRoles.filterNot { it.equals(spec, ignoreCase = true) }
                                    } else selectedRoles
                                } else {
                                    (selectedRoles + spec).distinct().take(12)
                                }
                            }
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
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Add role", tint = StudioTheme.colors.accentGlow)
                    }
                }
                Button(
                    onClick = {
                        val finalRoles = buildList {
                            addAll(selectedRoles)
                            val pending = customRoleInput.trim()
                            if (pending.length >= 2 && none { it.equals(pending, ignoreCase = true) }) {
                                add(pending)
                            }
                        }.distinct().take(12)
                        onUpdateProfile(fullName, phone, finalRoles) {
                            showEditSheet = false
                        }
                    },
                    enabled = !busy && selectedRoles.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioTheme.colors.accentRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_staff_profile_button")
                ) {
                    Text("Save Changes", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
