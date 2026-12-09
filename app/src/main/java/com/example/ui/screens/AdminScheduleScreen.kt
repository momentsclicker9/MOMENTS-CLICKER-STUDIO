package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AckStatus
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.Client
import com.example.data.ExternalIntents
import com.example.data.ShootEvent
import com.example.data.StaffAssignment
import com.example.data.StudioUser
import com.example.data.UiState
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HairlineCard
import com.example.ui.components.MonthlyCalendarGrid
import com.example.ui.components.NotificationBellButton
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioDateUtils
import com.example.ui.components.StudioWordmark
import com.example.ui.components.YoutubeFilterPill
import com.example.ui.theme.StudioTheme

@Composable
fun AdminScheduleTab(
    studioName: String,
    bookingsState: UiState<List<Booking>>,
    eventsState: UiState<List<ShootEvent>>,
    assignments: List<StaffAssignment>,
    clients: List<Client>,
    pendingStaffCount: Int,
    unreadNotifications: Int,
    onOpenStudioDetails: () -> Unit,
    onOpenNotifications: () -> Unit,
    onNavigateToTeamApprovals: () -> Unit,
    onOpenNewBooking: () -> Unit,
    onOpenBookingDetail: (Booking) -> Unit,
    onQuickAssignEvent: (ShootEvent) -> Unit
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf<BookingStatus?>(null) }
    var showCalendar by remember { mutableStateOf(true) }
    var selectedCalendarDate by remember { mutableStateOf<String?>(null) }

    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()

    val bookingById = remember(bookings) { bookings.associateBy { it.id } }
    val assignmentsByEvent = remember(assignments) { assignments.groupBy { it.eventId } }

    val filteredEvents = remember(events, selectedFilter, selectedCalendarDate) {
        events.filter { event ->
            val matchesStage = selectedFilter == null || event.bookingStatusEnum() == selectedFilter
            val matchesDate = selectedCalendarDate == null || event.eventDate == selectedCalendarDate
            matchesStage && matchesDate
        }
    }

    val markedDates = remember(events, selectedFilter) {
        events.filter { selectedFilter == null || it.bookingStatusEnum() == selectedFilter }
            .map { it.eventDate }
            .toSet()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimalist top bar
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
                        onClick = { showCalendar = !showCalendar },
                        modifier = Modifier.testTag("toggle_schedule_calendar_button")
                    ) {
                        Icon(
                            imageVector = if (showCalendar) Icons.Filled.ViewAgenda else Icons.Filled.CalendarMonth,
                            contentDescription = if (showCalendar) "Hide calendar" else "Show calendar",
                            tint = if (showCalendar) StudioTheme.colors.accentRed else MaterialTheme.colorScheme.onBackground
                        )
                    }
                    NotificationBellButton(
                        unreadCount = unreadNotifications,
                        onClick = onOpenNotifications
                    )
                }
            }

            HorizontalDivider(color = StudioTheme.colors.hairline)

            // YouTube-style pill filter bar
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    YoutubeFilterPill(
                        label = "All Dates",
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        modifier = Modifier.testTag("filter_pill_all")
                    )
                }
                items(BookingStatus.entries) { status ->
                    YoutubeFilterPill(
                        label = status.chipLabel,
                        selected = selectedFilter == status,
                        onClick = { selectedFilter = if (selectedFilter == status) null else status },
                        modifier = Modifier.testTag("filter_pill_${status.name.lowercase()}")
                    )
                }
            }

            when {
                eventsState is UiState.Loading || bookingsState is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = StudioTheme.colors.accentRed)
                    }
                }
                eventsState is UiState.Error -> {
                    EmptyStateView(
                        icon = Icons.Filled.EventNote,
                        title = "Unable to load schedule",
                        subtitle = eventsState.message
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 4.dp,
                            bottom = 96.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (pendingStaffCount > 0) {
                            item(key = "pending_banner") {
                                Surface(
                                    onClick = onNavigateToTeamApprovals,
                                    color = StudioTheme.colors.accentSoft,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pending_approval_banner")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PersonAdd,
                                            contentDescription = null,
                                            tint = StudioTheme.colors.accentRed
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "$pendingStaffCount Pending Crew Approval${if (pendingStaffCount > 1) "s" else ""}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = StudioTheme.colors.accentRed
                                            )
                                            Text(
                                                text = "Tap to review & approve new studio staff in Team.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onBackground
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Compact studio KPI strip
                        item(key = "kpi_strip") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudioKpiTile(
                                    label = "Bookings",
                                    value = bookings.size.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                                StudioKpiTile(
                                    label = "Shoot Dates",
                                    value = events.size.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                                StudioKpiTile(
                                    label = "Clients",
                                    value = clients.size.toString(),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (showCalendar) {
                            item(key = "calendar_grid") {
                                MonthlyCalendarGrid(
                                    markedDates = markedDates,
                                    selectedDate = selectedCalendarDate,
                                    onSelectDate = { selectedCalendarDate = it }
                                )
                            }
                        }

                        if (filteredEvents.isEmpty()) {
                            item(key = "empty_events") {
                                EmptyStateView(
                                    icon = Icons.Filled.CalendarMonth,
                                    title = if (selectedCalendarDate != null) {
                                        "No shoots on ${StudioDateUtils.formatDisplayDate(selectedCalendarDate!!)}"
                                    } else {
                                        "No shoot dates scheduled yet"
                                    },
                                    subtitle = "Tap + New Booking to schedule a single or multi-day client event and assign crew."
                                )
                            }
                        } else {
                            items(filteredEvents, key = { it.id }) { event ->
                                val parentBooking = bookingById[event.bookingId]
                                val eventCrew = assignmentsByEvent[event.id].orEmpty()
                                ScheduleEventCard(
                                    event = event,
                                    crewAssignments = eventCrew,
                                    onCardClick = {
                                        if (parentBooking != null) onOpenBookingDetail(parentBooking)
                                    },
                                    onAssignCrewClick = { onQuickAssignEvent(event) },
                                    onMapsClick = {
                                        ExternalIntents.openGoogleMaps(context, event.mapsUrl, event.venueName)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onOpenNewBooking,
            containerColor = StudioTheme.colors.accentRed,
            contentColor = Color.White,
            icon = { Icon(Icons.Filled.Add, contentDescription = "New booking") },
            text = { Text("New Booking", style = MaterialTheme.typography.labelLarge) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("new_booking_fab")
        )
    }
}

@Composable
private fun StudioKpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    HairlineCard(
        modifier = modifier,
        backgroundColor = StudioTheme.colors.cardFill
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = StudioTheme.colors.secondaryText
            )
        }
    }
}

@Composable
private fun ScheduleEventCard(
    event: ShootEvent,
    crewAssignments: List<StaffAssignment>,
    onCardClick: () -> Unit,
    onAssignCrewClick: () -> Unit,
    onMapsClick: () -> Unit
) {
    HairlineCard(
        onClick = onCardClick,
        modifier = Modifier.testTag("schedule_event_card_${event.id}")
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
                    text = StudioDateUtils.formatDisplayDate(event.eventDate),
                    style = MaterialTheme.typography.labelLarge,
                    color = StudioTheme.colors.accentRed
                )
                BookingStatusPill(status = event.bookingStatusEnum())
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${event.eventName} • ${event.bookingTitle}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Client: ${event.clientName}",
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
                    text = "${event.startTime} – ${event.endTime}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.secondaryText
                )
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
                        text = event.venueName,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    onClick = onMapsClick,
                    shape = RoundedCornerShape(8.dp),
                    color = StudioTheme.colors.chipFill
                ) {
                    Text(
                        text = "Maps",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            HorizontalDivider(color = StudioTheme.colors.hairline)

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
                        imageVector = Icons.Filled.Groups,
                        contentDescription = null,
                        tint = StudioTheme.colors.secondaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    if (crewAssignments.isEmpty()) {
                        Text(
                            text = "No crew assigned yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTheme.colors.secondaryText
                        )
                    } else {
                        val confirmedCount = crewAssignments.count { it.ackStatusEnum() == AckStatus.CONFIRMED }
                        Text(
                            text = "${crewAssignments.size} crew ($confirmedCount confirmed)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                Surface(
                    onClick = onAssignCrewClick,
                    shape = RoundedCornerShape(8.dp),
                    color = StudioTheme.colors.accentSoft,
                    modifier = Modifier.testTag("assign_crew_shortcut_${event.id}")
                ) {
                    Text(
                        text = "+ Assign Crew",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTheme.colors.accentRed,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (crewAssignments.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(crewAssignments, key = { it.id }) { a ->
                        val isConfirmed = a.ackStatusEnum() == AckStatus.CONFIRMED
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(StudioTheme.colors.chipFill)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (isConfirmed) StudioTheme.colors.success else StudioTheme.colors.accentRed)
                            )
                            Text(
                                text = "${a.staffName} • ${a.dutyRole}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }
            }
        }
    }
}
