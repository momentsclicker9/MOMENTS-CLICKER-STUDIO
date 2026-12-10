package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppThemeMode
import com.example.data.Booking
import com.example.data.Client
import com.example.data.EventDraft
import com.example.data.ShootEvent
import com.example.data.StaffAssignment
import com.example.data.StudioNotificationHelper
import com.example.data.StudioSystemNotificationBridge
import com.example.data.StudioUser
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.UserStatus
import com.example.ui.AdminViewModel
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.StudioDateUtils
import com.example.ui.theme.StudioTheme

private enum class AdminTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    SCHEDULE("Schedule", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "admin_tab_schedule"),
    CLIENTS("Clients", Icons.Filled.People, Icons.Outlined.PeopleOutline, "admin_tab_clients"),
    TEAM("Team", Icons.Filled.Groups, Icons.Outlined.Groups, "admin_tab_team")
}

@Composable
fun AdminHomeShell(
    adminUser: StudioUser,
    viewModel: AdminViewModel,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val clientsState by viewModel.clientsState.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val eventsState by viewModel.eventsState.collectAsStateWithLifecycle()
    val assignmentsState by viewModel.assignmentsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val paymentsState by viewModel.paymentsState.collectAsStateWithLifecycle()
    val studioProfile by viewModel.studioProfileState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val conflictPrompt by viewModel.conflictPrompt.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val clients = (clientsState as? UiState.Success)?.data.orEmpty()
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
    val assignments = (assignmentsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()

    val pendingStaffCount = remember(users) { users.count { it.statusEnum() == UserStatus.PENDING } }
    val unreadStaffReplies = remember(messages) {
        messages.count { it.unread() && it.senderRole == UserRole.STAFF.name }
    }
    val teamBadgeCount = pendingStaffCount + unreadStaffReplies
    val approvedCrew = remember(users) { users.filter { it.statusEnum() == UserStatus.APPROVED } }
    val unreadNotifications = remember(notifications) { notifications.count { it.unread() } }
    val assignmentsByEvent = remember(assignments) { assignments.groupBy { it.eventId } }

    var currentTab by remember { mutableStateOf(AdminTab.SCHEDULE) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showStudioDetailsSheet by remember { mutableStateOf(false) }

    // Modal state
    var showClientEditor by remember { mutableStateOf(false) }
    var editingClient by remember { mutableStateOf<Client?>(null) }
    var showSheetsImportSheet by remember { mutableStateOf(false) }

    var showNewBookingSheet by remember { mutableStateOf(false) }
    var preselectedBookingClientId by remember { mutableStateOf<String?>(null) }

    var detailBookingId by remember { mutableStateOf<String?>(null) }
    var addingEventForBooking by remember { mutableStateOf<Booking?>(null) }
    var editingEvent by remember { mutableStateOf<ShootEvent?>(null) }
    var assigningEvent by remember { mutableStateOf<ShootEvent?>(null) }
    var editingAssignmentRole by remember { mutableStateOf<StaffAssignment?>(null) }

    var messagingStaffUid by remember { mutableStateOf<String?>(null) }
    var payingStaffUid by remember { mutableStateOf<String?>(null) }

    val appContext = LocalContext.current
    StudioSystemNotificationBridge(
        userUid = adminUser.uid,
        notificationsState = notificationsState
    )

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        if (feedback != null) {
            snackbarHostState.showSnackbar(feedback!!)
            viewModel.consumeFeedback()
        }
    }

    if (currentTab != AdminTab.SCHEDULE) {
        BackHandler { currentTab = AdminTab.SCHEDULE }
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
                            AdminTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        AdminTabIcon(
                                            tab = tab,
                                            selected = selected,
                                            badgeCount = if (tab == AdminTab.TEAM) teamBadgeCount else 0
                                        )
                                    },
                                    label = {
                                        Text(tab.label, style = MaterialTheme.typography.labelSmall)
                                    },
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
                        AdminTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    AdminTabIcon(
                                        tab = tab,
                                        selected = selected,
                                        badgeCount = if (tab == AdminTab.TEAM) teamBadgeCount else 0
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
                        AdminTab.SCHEDULE -> AdminScheduleTab(
                            studioName = studioProfile.displayStudioName(),
                            bookingsState = bookingsState,
                            eventsState = eventsState,
                            assignments = assignments,
                            clients = clients,
                            pendingStaffCount = pendingStaffCount,
                            unreadNotifications = unreadNotifications,
                            onOpenStudioDetails = { showStudioDetailsSheet = true },
                            onOpenNotifications = { showNotificationsSheet = true },
                            onNavigateToTeamApprovals = { currentTab = AdminTab.TEAM },
                            onOpenNewBooking = {
                                preselectedBookingClientId = null
                                showNewBookingSheet = true
                            },
                            onOpenBookingDetail = { detailBookingId = it.id },
                            onQuickAssignEvent = { assigningEvent = it }
                        )

                        AdminTab.CLIENTS -> AdminClientsTab(
                            clientsState = clientsState,
                            bookings = bookings,
                            events = events,
                            assignments = assignments,
                            onAddClientClick = {
                                editingClient = null
                                showClientEditor = true
                            },
                            onImportSheetClick = { showSheetsImportSheet = true },
                            onWipeAllClients = { viewModel.wipeAllClients() },
                            onEditClientClick = {
                                editingClient = it
                                showClientEditor = true
                            },
                            onDeleteClient = { viewModel.deleteClient(it.id) },
                            onNewBookingForClient = { client ->
                                preselectedBookingClientId = client.id
                                showNewBookingSheet = true
                            },
                            onOpenBookingDetail = { detailBookingId = it.id },
                            onAssignCrewForEvent = { assigningEvent = it },
                            onEditAssignmentRole = { editingAssignmentRole = it }
                        )

                        AdminTab.TEAM -> AdminTeamTab(
                            currentAdmin = adminUser,
                            usersState = usersState,
                            assignments = assignments,
                            messages = messages,
                            payments = payments,
                            themeMode = themeMode,
                            busy = busy,
                            onApproveStaff = { viewModel.approveStaff(it) },
                            onRejectPendingStaff = { viewModel.rejectPendingStaff(it) },
                            onToggleDisableStaff = { viewModel.toggleStaffDisabled(it) },
                            onUpdateSpecialties = { member, roles -> viewModel.updateStaffSpecialties(member, roles) },
                            onPromoteToAdmin = { viewModel.promoteToAdmin(it) },
                            onDeleteTeamMember = { viewModel.deleteTeamMember(it) },
                            onOpenMessageStaff = { messagingStaffUid = it.uid },
                            onOpenPayStaff = { payingStaffUid = it.uid },
                            onThemeModeChange = onThemeModeChange,
                            onWipeAllTeam = { viewModel.wipeAllTeamMembers() },
                            onResetAllData = {
                                viewModel.resetAllStudioData(appContext) {
                                    onSignOut()
                                }
                            },
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }

    // --- MODALS & SHEETS ---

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
            canEdit = true,
            busy = busy,
            onSave = { name, phones, email, address, qr, onDone ->
                viewModel.saveStudioProfile(name, phones, email, address, qr, onDone)
            },
            onDismiss = { showStudioDetailsSheet = false }
        )
    }

    if (showClientEditor) {
        ClientEditorSheet(
            editingClient = editingClient,
            busy = busy,
            onSave = { name, whatsapp, alt, city, notes ->
                viewModel.saveClient(editingClient?.id, name, whatsapp, alt, city, notes) {
                    showClientEditor = false
                    editingClient = null
                }
            },
            onDismiss = {
                showClientEditor = false
                editingClient = null
            }
        )
    }

    if (showSheetsImportSheet) {
        GoogleSheetsImportSheet(
            existingClients = clients,
            busy = busy,
            onImportClients = { candidates, onDone ->
                viewModel.importClients(candidates) {
                    onDone()
                }
            },
            onDismiss = { showSheetsImportSheet = false }
        )
    }

    if (showNewBookingSheet) {
        NewMultiDayBookingSheet(
            clients = clients,
            approvedCrew = approvedCrew,
            existingAssignments = assignments,
            preselectedClientId = preselectedBookingClientId,
            busy = busy,
            onCreateClientRequested = {
                editingClient = null
                showClientEditor = true
            },
            onSubmit = { client, title, status, notes, drafts ->
                viewModel.createMultiDayBooking(client, title, status, notes, drafts) {
                    showNewBookingSheet = false
                }
            },
            onDismiss = { showNewBookingSheet = false }
        )
    }

    val liveDetailBooking = detailBookingId?.let { id -> bookings.firstOrNull { it.id == id } }
    if (liveDetailBooking != null) {
        val bookingEvents = events.filter { it.bookingId == liveDetailBooking.id }
        BookingDetailSheet(
            booking = liveDetailBooking,
            events = bookingEvents,
            assignmentsByEvent = assignmentsByEvent,
            busy = busy,
            onUpdateStatus = { viewModel.updateBookingStatus(liveDetailBooking.id, it) },
            onAddEventClick = { addingEventForBooking = liveDetailBooking },
            onEditEventClick = { editingEvent = it },
            onAssignCrewClick = { assigningEvent = it },
            onEditAssignmentRole = { editingAssignmentRole = it },
            onRemoveAssignment = { viewModel.removeAssignment(it) },
            onDeleteBooking = {
                viewModel.deleteBooking(liveDetailBooking.id) {
                    detailBookingId = null
                }
            },
            onDismiss = { detailBookingId = null }
        )
    }

    val bookingForNewEvent = addingEventForBooking
    if (bookingForNewEvent != null) {
        EventEditorSheet(
            title = "Add Shoot Date",
            initialDraft = EventDraft(
                eventName = "Reception",
                eventDate = StudioDateUtils.todayIso(),
                startTime = "06:00 PM",
                endTime = "11:00 PM"
            ),
            busy = busy,
            onSave = { draft ->
                viewModel.addEventToBooking(bookingForNewEvent, draft) {
                    addingEventForBooking = null
                }
            },
            onDismiss = { addingEventForBooking = null }
        )
    }

    val currentEditEvent = editingEvent
    if (currentEditEvent != null) {
        EventEditorSheet(
            title = "Edit Shoot Event",
            initialDraft = EventDraft(
                eventName = currentEditEvent.eventName,
                eventDate = currentEditEvent.eventDate,
                startTime = currentEditEvent.startTime,
                endTime = currentEditEvent.endTime,
                venueName = currentEditEvent.venueName,
                mapsUrl = currentEditEvent.mapsUrl,
                notes = currentEditEvent.notes
            ),
            busy = busy,
            onSave = { draft ->
                viewModel.updateEvent(currentEditEvent, draft) {
                    editingEvent = null
                }
            },
            onDismiss = { editingEvent = null }
        )
    }

    val currentAssignEvent = assigningEvent
    if (currentAssignEvent != null) {
        val alreadyUids = assignmentsByEvent[currentAssignEvent.id]
            .orEmpty()
            .map { it.staffUid }
            .toSet()
        AssignCrewSheet(
            event = currentAssignEvent,
            approvedCrew = approvedCrew,
            alreadyAssignedUids = alreadyUids,
            busy = busy,
            onAssignRequested = { staff, dutyRoles, reportingTime, notes ->
                viewModel.requestAssignStaff(
                    event = currentAssignEvent,
                    staff = staff,
                    dutyRoles = dutyRoles,
                    reportingTime = reportingTime,
                    notes = notes
                ) {
                    assigningEvent = null
                }
            },
            onDismiss = { assigningEvent = null }
        )
    }

    val activeConflict = conflictPrompt
    if (activeConflict != null) {
        DoubleBookingConflictSheet(
            conflict = activeConflict,
            busy = busy,
            onOverride = {
                viewModel.confirmOverrideConflict {
                    assigningEvent = null
                }
            },
            onDismiss = { viewModel.dismissConflictPrompt() }
        )
    }

    val currentRoleEdit = editingAssignmentRole
    if (currentRoleEdit != null) {
        EditAssignmentRoleSheet(
            assignment = currentRoleEdit,
            busy = busy,
            onSave = { dutyRoles, reportingTime ->
                viewModel.updateAssignmentRoles(
                    assignment = currentRoleEdit,
                    dutyRoles = dutyRoles,
                    reportingTime = reportingTime
                ) {
                    editingAssignmentRole = null
                }
            },
            onDismiss = { editingAssignmentRole = null }
        )
    }

    val activeMessageStaff = messagingStaffUid?.let { uid -> users.firstOrNull { it.uid == uid } }
    if (activeMessageStaff != null) {
        val threadMessages = remember(messages, activeMessageStaff.uid) {
            messages.filter { it.staffUid == activeMessageStaff.uid }
        }
        DirectMessageThreadSheet(
            title = activeMessageStaff.fullName,
            subtitle = "Direct Message • ${activeMessageStaff.rolesSummary()}",
            viewerRole = UserRole.ADMIN,
            messages = threadMessages,
            busy = busy,
            onMarkRead = { viewModel.markThreadReadForAdmin(threadMessages) },
            onSendMessage = { body, onSent ->
                viewModel.sendMessageToStaff(activeMessageStaff, body, onSent)
            },
            onDismiss = { messagingStaffUid = null }
        )
    }

    val activePayStaff = payingStaffUid?.let { uid -> users.firstOrNull { it.uid == uid } }
    if (activePayStaff != null) {
        val staffPayments = remember(payments, activePayStaff.uid) {
            payments.filter { it.staffUid == activePayStaff.uid }
        }
        AdminPayStaffSheet(
            staff = activePayStaff,
            staffPayments = staffPayments,
            busy = busy,
            onRecordPayment = { amount, shoot, note, ref, status, onDone ->
                viewModel.recordPayment(activePayStaff, amount, shoot, note, ref, status, onDone)
            },
            onMarkPaymentPaid = { payment, ref ->
                viewModel.markPaymentPaid(payment, ref)
            },
            onDismiss = { payingStaffUid = null }
        )
    }
}

@Composable
private fun AdminTabIcon(tab: AdminTab, selected: Boolean, badgeCount: Int) {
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
