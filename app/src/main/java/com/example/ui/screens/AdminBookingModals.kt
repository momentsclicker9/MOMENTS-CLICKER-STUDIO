package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.PaddingValues
import com.example.data.AckStatus
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.Client
import com.example.data.CrewAssignmentDraft
import com.example.data.EventDraft
import com.example.data.ExternalIntents
import com.example.data.ShootEvent
import com.example.data.StaffAssignment
import com.example.data.StudioPresets
import com.example.data.StudioUser
import com.example.ui.ConflictPrompt
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.HairlineCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioDatePickerField
import com.example.ui.components.StudioDateUtils
import com.example.ui.components.YoutubeFilterPill
import com.example.ui.theme.StudioTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewMultiDayBookingSheet(
    clients: List<Client>,
    approvedCrew: List<StudioUser>,
    existingAssignments: List<StaffAssignment>,
    preselectedClientId: String?,
    busy: Boolean,
    onCreateClientRequested: () -> Unit,
    onSubmit: (Client, String, BookingStatus, String, List<EventDraft>) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedClient by remember(clients, preselectedClientId) {
        mutableStateOf(
            clients.firstOrNull { it.id == preselectedClientId } ?: clients.firstOrNull()
        )
    }
    var title by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(BookingStatus.CONFIRMED) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val eventDrafts = remember {
        mutableStateListOf(
            EventDraft(
                eventName = "Wedding Ceremony",
                eventDate = StudioDateUtils.todayIso(),
                startTime = "09:00 AM",
                endTime = "06:00 PM",
                venueName = ""
            )
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioTheme.colors.accentRed,
        unfocusedBorderColor = StudioTheme.colors.hairline,
        focusedLabelColor = StudioTheme.colors.accentRed
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("New Multi-Day Booking", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            if (clients.isEmpty()) {
                HairlineCard(backgroundColor = StudioTheme.colors.accentSoft) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Add a client first",
                            style = MaterialTheme.typography.titleMedium,
                            color = StudioTheme.colors.accentRed
                        )
                        Text(
                            text = "Bookings link to a client record so you can send WhatsApp confirmations and track all shoot dates together.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Button(
                            onClick = {
                                onDismiss()
                                onCreateClientRequested()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioTheme.colors.accentRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.testTag("add_first_client_button")
                        ) {
                            Text("Create Client")
                        }
                    }
                }
                return@Column
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Client", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = {
                        onDismiss()
                        onCreateClientRequested()
                    }) {
                        Text("+ New Client", color = StudioTheme.colors.accentRed)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    clients.forEach { client ->
                        YoutubeFilterPill(
                            label = client.fullName,
                            selected = selectedClient?.id == client.id,
                            onClick = { selectedClient = client }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Booking Title (e.g., Sen Wedding)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("booking_title_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Operational Stage", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BookingStatus.entries.forEach { st ->
                        YoutubeFilterPill(
                            label = st.chipLabel,
                            selected = status == st,
                            onClick = { status = st }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Master Booking Notes (optional)") },
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider(color = StudioTheme.colors.hairline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Shoot Dates (${eventDrafts.size})", style = MaterialTheme.typography.titleMedium)
                TextButton(
                    onClick = {
                        val nextPreset = StudioPresets.eventPresets[eventDrafts.size % StudioPresets.eventPresets.size]
                        eventDrafts.add(
                            EventDraft(
                                eventName = nextPreset,
                                eventDate = StudioDateUtils.todayIso(),
                                startTime = "10:00 AM",
                                endTime = "06:00 PM",
                                venueName = ""
                            )
                        )
                    },
                    modifier = Modifier.testTag("add_another_event_day_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = StudioTheme.colors.accentRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Day", color = StudioTheme.colors.accentRed)
                }
            }

            eventDrafts.forEachIndexed { index, draft ->
                HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Day ${index + 1}", style = MaterialTheme.typography.titleSmall, color = StudioTheme.colors.accentRed)
                            if (eventDrafts.size > 1) {
                                IconButton(
                                    onClick = { eventDrafts.removeAt(index) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove day")
                                }
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudioPresets.eventPresets.forEach { preset ->
                                YoutubeFilterPill(
                                    label = preset,
                                    selected = draft.eventName == preset,
                                    onClick = { eventDrafts[index] = draft.copy(eventName = preset) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = draft.eventName,
                            onValueChange = { eventDrafts[index] = draft.copy(eventName = it) },
                            label = { Text("Event Name") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        StudioDatePickerField(
                            label = "Shoot Date",
                            selectedIsoDate = draft.eventDate,
                            onDateSelected = { eventDrafts[index] = draft.copy(eventDate = it) }
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = draft.startTime,
                                onValueChange = { eventDrafts[index] = draft.copy(startTime = it) },
                                label = { Text("Start Time") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = draft.endTime,
                                onValueChange = { eventDrafts[index] = draft.copy(endTime = it) },
                                label = { Text("End Time") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = draft.venueName,
                            onValueChange = { eventDrafts[index] = draft.copy(venueName = it) },
                            label = { Text("Venue Name & Address") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = draft.mapsUrl,
                            onValueChange = { eventDrafts[index] = draft.copy(mapsUrl = it) },
                            label = { Text("Google Maps Pin URL (optional)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )

                        HorizontalDivider(color = StudioTheme.colors.hairline)

                        DraftDayCrewSection(
                            dayNumber = index + 1,
                            draft = draft,
                            approvedCrew = approvedCrew,
                            existingAssignments = existingAssignments,
                            initiallyExpanded = index == 0 && approvedCrew.isNotEmpty(),
                            onAddCrew = { newCrew ->
                                eventDrafts[index] = draft.copy(crewDrafts = draft.crewDrafts + newCrew)
                            },
                            onRemoveCrew = { staffUid ->
                                eventDrafts[index] = draft.copy(
                                    crewDrafts = draft.crewDrafts.filterNot { it.staff.uid == staffUid }
                                )
                            }
                        )
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.accentRed
                )
            }

            Button(
                onClick = {
                    val client = selectedClient
                    if (client == null) {
                        validationError = "Please select a client."
                        return@Button
                    }
                    if (title.trim().length < 2) {
                        validationError = "Enter a booking title (at least 2 characters)."
                        return@Button
                    }
                    if (eventDrafts.any { it.venueName.trim().length < 2 || it.eventName.trim().length < 2 }) {
                        validationError = "Each shoot day needs an event name and venue."
                        return@Button
                    }
                    validationError = null
                    onSubmit(client, title, status, notes, eventDrafts.toList())
                },
                enabled = !busy,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioTheme.colors.accentRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_booking_button")
            ) {
                Text("Save Multi-Day Booking", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookingDetailSheet(
    booking: Booking,
    events: List<ShootEvent>,
    assignmentsByEvent: Map<String, List<StaffAssignment>>,
    busy: Boolean,
    onUpdateStatus: (BookingStatus) -> Unit,
    onAddEventClick: () -> Unit,
    onEditEventClick: (ShootEvent) -> Unit,
    onAssignCrewClick: (ShootEvent) -> Unit,
    onEditAssignmentRole: (StaffAssignment) -> Unit,
    onRemoveAssignment: (StaffAssignment) -> Unit,
    onDeleteBooking: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BookingStatusPill(status = booking.statusEnum())
                    Text(booking.title, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${booking.clientName} • ${booking.clientPhone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.secondaryText
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            if (booking.notes.isNotBlank()) {
                Text(
                    text = booking.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTheme.colors.secondaryText
                )
            }

            // One-tap client confirmation actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val msg = ExternalIntents.buildBookingConfirmationMessage(booking, events)
                        ExternalIntents.openWhatsApp(context, booking.clientPhone, msg)
                    },
                    border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("whatsapp_booking_confirm_button")
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, tint = StudioTheme.colors.success, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = {
                        val msg = ExternalIntents.buildBookingConfirmationMessage(booking, events)
                        ExternalIntents.sendSms(context, booking.clientPhone, msg)
                    },
                    border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sms_booking_confirm_button")
                ) {
                    Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("SMS", style = MaterialTheme.typography.labelLarge)
                }
            }

            // 5-stage lifecycle selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Booking Stage", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BookingStatus.entries.forEach { stage ->
                        YoutubeFilterPill(
                            label = stage.chipLabel,
                            selected = booking.statusEnum() == stage,
                            onClick = { if (!busy) onUpdateStatus(stage) }
                        )
                    }
                }
            }

            HorizontalDivider(color = StudioTheme.colors.hairline)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Shoot Dates (${events.size})", style = MaterialTheme.typography.titleMedium)
                TextButton(
                    onClick = onAddEventClick,
                    modifier = Modifier.testTag("add_shoot_date_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = StudioTheme.colors.accentRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Date", color = StudioTheme.colors.accentRed)
                }
            }

            events.forEach { event ->
                val crew = assignmentsByEvent[event.id].orEmpty()
                HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = StudioDateUtils.formatDisplayDate(event.eventDate),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StudioTheme.colors.accentRed
                                )
                                Text(event.eventName, style = MaterialTheme.typography.titleMedium)
                            }
                            Row {
                                IconButton(
                                    onClick = { onEditEventClick(event) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Edit event", modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = {
                                        ExternalIntents.openGoogleMaps(context, event.mapsUrl, event.venueName)
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Filled.LocationOn, contentDescription = "Open Maps", modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        Text(
                            text = "${event.startTime} – ${event.endTime} • ${event.venueName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTheme.colors.secondaryText
                        )

                        // Reminder shortcut
                        TextButton(
                            onClick = {
                                val reminder = ExternalIntents.buildReminderMessage(event)
                                ExternalIntents.openWhatsApp(context, booking.clientPhone, reminder)
                            },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                        ) {
                            Text("Send 24h Client WhatsApp Reminder", style = MaterialTheme.typography.labelSmall, color = StudioTheme.colors.success)
                        }

                        HorizontalDivider(color = StudioTheme.colors.hairline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Assigned Crew (${crew.size})", style = MaterialTheme.typography.labelLarge)
                            Button(
                                onClick = { onAssignCrewClick(event) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioTheme.colors.accentRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("detail_assign_crew_${event.id}")
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Assign Crew", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        crew.forEach { assignment ->
                            val confirmed = assignment.ackStatusEnum() == AckStatus.CONFIRMED
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = assignment.staffName,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "${assignment.dutyRolesDisplay()} • Report ${assignment.reportingTime}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioTheme.colors.accentGlow
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    StatusPill(
                                        text = if (confirmed) "CONFIRMED" else "PENDING",
                                        containerColor = if (confirmed) StudioTheme.colors.successSoft else StudioTheme.colors.accentSoft,
                                        contentColor = if (confirmed) StudioTheme.colors.success else StudioTheme.colors.accentRed
                                    )
                                    IconButton(
                                        onClick = { onEditAssignmentRole(assignment) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("edit_assignment_role_${assignment.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.Edit,
                                            contentDescription = "Edit staff role",
                                            tint = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val msg = ExternalIntents.buildStaffShiftMessage(assignment)
                                            ExternalIntents.openWhatsApp(context, assignment.staffPhone, msg)
                                        },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.Chat,
                                            contentDescription = "WhatsApp staff",
                                            tint = StudioTheme.colors.success,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { onRemoveAssignment(assignment) },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Remove staff",
                                            tint = StudioTheme.colors.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onDeleteBooking,
                border = BorderStroke(1.dp, StudioTheme.colors.accentRed),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTheme.colors.accentRed),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("delete_booking_button")
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete Booking & All Shoot Dates", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventEditorSheet(
    title: String,
    initialDraft: EventDraft,
    busy: Boolean,
    onSave: (EventDraft) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }
    var error by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioTheme.colors.accentRed,
        unfocusedBorderColor = StudioTheme.colors.hairline,
        focusedLabelColor = StudioTheme.colors.accentRed
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text(title, style = MaterialTheme.typography.headlineMedium)

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StudioPresets.eventPresets.forEach { preset ->
                    YoutubeFilterPill(
                        label = preset,
                        selected = draft.eventName == preset,
                        onClick = { draft = draft.copy(eventName = preset) }
                    )
                }
            }

            OutlinedTextField(
                value = draft.eventName,
                onValueChange = { draft = draft.copy(eventName = it) },
                label = { Text("Event Name") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            StudioDatePickerField(
                label = "Shoot Date",
                selectedIsoDate = draft.eventDate,
                onDateSelected = { draft = draft.copy(eventDate = it) }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = draft.startTime,
                    onValueChange = { draft = draft.copy(startTime = it) },
                    label = { Text("Start Time") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = draft.endTime,
                    onValueChange = { draft = draft.copy(endTime = it) },
                    label = { Text("End Time") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = draft.venueName,
                onValueChange = { draft = draft.copy(venueName = it) },
                label = { Text("Venue Name & Address") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = draft.mapsUrl,
                onValueChange = { draft = draft.copy(mapsUrl = it) },
                label = { Text("Google Maps Pin URL (optional)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = draft.notes,
                onValueChange = { draft = draft.copy(notes = it) },
                label = { Text("Shoot Notes (optional)") },
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.accentRed)
            }

            Button(
                onClick = {
                    if (draft.eventName.trim().length < 2 || draft.venueName.trim().length < 2 || draft.eventDate.isBlank()) {
                        error = "Event name, shoot date, and venue are required."
                        return@Button
                    }
                    onSave(draft)
                },
                enabled = !busy,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioTheme.colors.accentRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Save Shoot Event", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AssignCrewSheet(
    event: ShootEvent,
    approvedCrew: List<StudioUser>,
    alreadyAssignedUids: Set<String>,
    busy: Boolean,
    onAssignRequested: (StudioUser, List<String>, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val selectableCrew = remember(approvedCrew, alreadyAssignedUids) {
        approvedCrew.filter { it.uid !in alreadyAssignedUids }
    }
    var selectedStaff by remember(selectableCrew) { mutableStateOf(selectableCrew.firstOrNull()) }
    var selectedRoles by remember(selectableCrew) {
        val defaults = selectableCrew.firstOrNull()?.resolvedSpecialties().orEmpty()
            .ifEmpty { listOf(StudioPresets.dutyRoles.first()) }
        mutableStateOf(defaults)
    }
    var customRoleInput by remember { mutableStateOf("") }
    var reportingTime by remember(event) { mutableStateOf(event.startTime) }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val allRoleChips = remember(selectedRoles) {
        (StudioPresets.dutyRoles + selectedRoles).distinct()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioTheme.colors.accentRed,
        unfocusedBorderColor = StudioTheme.colors.hairline,
        focusedLabelColor = StudioTheme.colors.accentGlow
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Assign Crew", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${event.eventName} • ${StudioDateUtils.formatDisplayDate(event.eventDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.secondaryText
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            if (selectableCrew.isEmpty()) {
                HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                    Text(
                        text = "All approved crew members are already assigned to this event, or no crew have been approved yet in the Team tab.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = StudioTheme.colors.secondaryText,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                return@Column
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Select Approved Member", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectableCrew.forEach { member ->
                        YoutubeFilterPill(
                            label = "${member.fullName} (${member.rolesSummary()})",
                            selected = selectedStaff?.uid == member.uid,
                            onClick = {
                                selectedStaff = member
                                val memberRoles = member.resolvedSpecialties()
                                if (memberRoles.isNotEmpty()) {
                                    selectedRoles = memberRoles
                                }
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Roles (Multi-Select)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${selectedRoles.size} selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTheme.colors.accentGlow
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allRoleChips.forEach { role ->
                        val isSelected = selectedRoles.any { it.equals(role, ignoreCase = true) }
                        YoutubeFilterPill(
                            label = role,
                            selected = isSelected,
                            onClick = {
                                selectedRoles = if (isSelected) {
                                    if (selectedRoles.size > 1) {
                                        selectedRoles.filterNot { it.equals(role, ignoreCase = true) }
                                    } else selectedRoles
                                } else {
                                    (selectedRoles + role).distinct().take(10)
                                }
                            },
                            modifier = Modifier.testTag("assign_role_chip_${role.lowercase().replace(" ", "_")}")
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
                        modifier = Modifier
                            .weight(1f)
                            .testTag("assign_duty_role_input")
                    )
                    OutlinedButton(
                        onClick = {
                            val trimmed = customRoleInput.trim()
                            if (trimmed.length >= 2) {
                                if (selectedRoles.none { it.equals(trimmed, ignoreCase = true) }) {
                                    selectedRoles = (selectedRoles + trimmed).take(10)
                                }
                                customRoleInput = ""
                            }
                        },
                        border = BorderStroke(1.dp, StudioTheme.colors.accentRed)
                    ) {
                        Text("+ Add", color = StudioTheme.colors.accentGlow)
                    }
                }
            }

            OutlinedTextField(
                value = reportingTime,
                onValueChange = { reportingTime = it },
                label = { Text("Reporting Time (e.g., 08:30 AM)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reporting_time_input")
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Shift Gear / Notes (optional)") },
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.danger)
            }

            Button(
                onClick = {
                    val chosen = selectedStaff
                    if (chosen == null) {
                        error = "Choose a crew member."
                        return@Button
                    }
                    val finalRoles = buildList {
                        addAll(selectedRoles)
                        val pendingCustom = customRoleInput.trim()
                        if (pendingCustom.length >= 2 && none { it.equals(pendingCustom, ignoreCase = true) }) {
                            add(pendingCustom)
                        }
                    }.distinct().take(10)
                    if (finalRoles.isEmpty() || reportingTime.trim().isEmpty()) {
                        error = "Select at least one role and enter reporting time."
                        return@Button
                    }
                    error = null
                    onAssignRequested(chosen, finalRoles, reportingTime, notes)
                },
                enabled = !busy,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioTheme.colors.accentRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_assign_crew_button")
            ) {
                Text("Check Conflicts & Assign Crew", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DoubleBookingConflictSheet(
    conflict: ConflictPrompt,
    busy: Boolean,
    onOverride: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "Conflict warning",
                    tint = StudioTheme.colors.accentRed,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = "Double-Booking Conflict",
                    style = MaterialTheme.typography.headlineMedium,
                    color = StudioTheme.colors.accentRed
                )
            }

            Text(
                text = "${conflict.staff.fullName} is already assigned on ${StudioDateUtils.formatDisplayDate(conflict.event.eventDate)}:",
                style = MaterialTheme.typography.bodyMedium
            )

            conflict.conflicts.forEach { existing ->
                HairlineCard(
                    backgroundColor = StudioTheme.colors.accentSoft,
                    borderColor = StudioTheme.colors.accentRed.copy(alpha = 0.4f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${existing.eventName} (${existing.clientName})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Duty: ${existing.dutyRolesDisplay()} • Report: ${existing.reportingTime} • ${existing.venueName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTheme.colors.secondaryText
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cancel_conflict_override_button")
                ) {
                    Text("Cancel", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onOverride,
                    enabled = !busy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioTheme.colors.accentRed,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("confirm_conflict_override_button")
                ) {
                    Text("Assign Anyway", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DraftDayCrewSection(
    dayNumber: Int,
    draft: EventDraft,
    approvedCrew: List<StudioUser>,
    existingAssignments: List<StaffAssignment>,
    initiallyExpanded: Boolean,
    onAddCrew: (CrewAssignmentDraft) -> Unit,
    onRemoveCrew: (String) -> Unit
) {
    var pickerExpanded by remember { mutableStateOf(initiallyExpanded) }
    val assignedUids = remember(draft.crewDrafts) { draft.crewDrafts.map { it.staff.uid }.toSet() }
    val availableCrew = remember(approvedCrew, assignedUids) {
        approvedCrew.filter { it.uid !in assignedUids }
    }
    var selectedStaff by remember(availableCrew) { mutableStateOf(availableCrew.firstOrNull()) }
    var selectedRoles by remember(availableCrew) {
        val defaults = availableCrew.firstOrNull()?.resolvedSpecialties().orEmpty()
            .ifEmpty { listOf(StudioPresets.dutyRoles.first()) }
        mutableStateOf(defaults)
    }
    var customRoleInput by remember { mutableStateOf("") }
    var reportingTime by remember(draft.startTime) { mutableStateOf(draft.startTime) }

    val allRoleChips = remember(selectedRoles) {
        (StudioPresets.dutyRoles + selectedRoles).distinct()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioTheme.colors.accentRed,
        unfocusedBorderColor = StudioTheme.colors.hairline,
        focusedLabelColor = StudioTheme.colors.accentGlow
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Staff & Roles (${draft.crewDrafts.size})",
                style = MaterialTheme.typography.titleSmall
            )
            if (availableCrew.isNotEmpty()) {
                TextButton(
                    onClick = { pickerExpanded = !pickerExpanded },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("toggle_day_crew_picker_$dayNumber")
                ) {
                    Icon(
                        imageVector = if (pickerExpanded) Icons.Filled.Close else Icons.Filled.PersonAdd,
                        contentDescription = null,
                        tint = StudioTheme.colors.accentGlow,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (pickerExpanded) "Hide Picker" else "Assign Staff",
                        color = StudioTheme.colors.accentGlow,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }

        if (draft.crewDrafts.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                draft.crewDrafts.forEach { crewDraft ->
                    val dayConflicts = existingAssignments.filter {
                        it.staffUid == crewDraft.staff.uid && it.eventDate == draft.eventDate
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(
                            1.dp,
                            if (dayConflicts.isNotEmpty()) StudioTheme.colors.danger.copy(alpha = 0.6f)
                            else StudioTheme.colors.hairline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${crewDraft.staff.fullName} • ${crewDraft.rolesSummary()}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Report ${crewDraft.reportingTime}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTheme.colors.secondaryText
                                )
                                if (dayConflicts.isNotEmpty()) {
                                    Text(
                                        text = "Conflict on ${StudioDateUtils.formatDisplayDate(draft.eventDate)}: ${dayConflicts.first().eventName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioTheme.colors.danger
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onRemoveCrew(crewDraft.staff.uid) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Remove ${crewDraft.staff.fullName}",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (approvedCrew.isEmpty()) {
            Text(
                text = "No approved staff available yet. Approve crew in the Team tab to assign roles here.",
                style = MaterialTheme.typography.bodySmall,
                color = StudioTheme.colors.secondaryText
            )
        } else if (pickerExpanded && availableCrew.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Select Staff Member",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        availableCrew.forEach { member ->
                            YoutubeFilterPill(
                                label = member.fullName,
                                selected = selectedStaff?.uid == member.uid,
                                onClick = {
                                    selectedStaff = member
                                    val memberRoles = member.resolvedSpecialties()
                                    if (memberRoles.isNotEmpty()) {
                                        selectedRoles = memberRoles
                                    }
                                }
                            )
                        }
                    }

                    val chosenConflict = selectedStaff?.let { staff ->
                        existingAssignments.firstOrNull {
                            it.staffUid == staff.uid && it.eventDate == draft.eventDate
                        }
                    }
                    if (chosenConflict != null) {
                        Text(
                            text = "Note: ${selectedStaff?.fullName} is already assigned to ${chosenConflict.eventName} on this date.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTheme.colors.danger
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Select Shoot Roles (Multi-Select)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "${selectedRoles.size} selected",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTheme.colors.accentGlow
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allRoleChips.forEach { role ->
                            val isSelected = selectedRoles.any { it.equals(role, ignoreCase = true) }
                            YoutubeFilterPill(
                                label = role,
                                selected = isSelected,
                                onClick = {
                                    selectedRoles = if (isSelected) {
                                        if (selectedRoles.size > 1) {
                                            selectedRoles.filterNot { it.equals(role, ignoreCase = true) }
                                        } else selectedRoles
                                    } else {
                                        (selectedRoles + role).distinct().take(10)
                                    }
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customRoleInput,
                            onValueChange = { customRoleInput = it },
                            label = { Text("Custom role (optional)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1.3f)
                        )
                        OutlinedTextField(
                            value = reportingTime,
                            onValueChange = { reportingTime = it },
                            label = { Text("Report Time") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            val staff = selectedStaff ?: return@Button
                            val finalRoles = buildList {
                                addAll(selectedRoles)
                                val custom = customRoleInput.trim()
                                if (custom.length >= 2 && none { it.equals(custom, ignoreCase = true) }) {
                                    add(custom)
                                }
                            }.distinct().take(10).ifEmpty { listOf(StudioPresets.dutyRoles.first()) }
                            val cleanTime = reportingTime.trim().ifBlank { draft.startTime }
                            onAddCrew(
                                CrewAssignmentDraft(
                                    staff = staff,
                                    dutyRoles = finalRoles,
                                    reportingTime = cleanTime
                                )
                            )
                            customRoleInput = ""
                        },
                        enabled = selectedStaff != null,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioTheme.colors.accentRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_draft_crew_day_$dayNumber")
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Add ${selectedStaff?.fullName ?: "Staff"} (${selectedRoles.size} role${if (selectedRoles.size == 1) "" else "s"})",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditAssignmentRoleSheet(
    assignment: StaffAssignment,
    busy: Boolean,
    onSave: (dutyRoles: List<String>, reportingTime: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedRoles by remember(assignment) { mutableStateOf(assignment.resolvedDutyRoles()) }
    var customRoleInput by remember { mutableStateOf("") }
    var reportingTime by remember(assignment) { mutableStateOf(assignment.reportingTime) }
    var error by remember { mutableStateOf<String?>(null) }

    val allRoleChips = remember(selectedRoles) {
        (StudioPresets.dutyRoles + selectedRoles).distinct()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = StudioTheme.colors.accentRed,
        unfocusedBorderColor = StudioTheme.colors.hairline,
        focusedLabelColor = StudioTheme.colors.accentGlow
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Change Staff Roles", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "${assignment.staffName} • ${assignment.eventName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.secondaryText
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Select Roles (Multi-Select)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${selectedRoles.size} selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTheme.colors.accentGlow
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allRoleChips.forEach { role ->
                        val isSelected = selectedRoles.any { it.equals(role, ignoreCase = true) }
                        YoutubeFilterPill(
                            label = role,
                            selected = isSelected,
                            onClick = {
                                selectedRoles = if (isSelected) {
                                    if (selectedRoles.size > 1) {
                                        selectedRoles.filterNot { it.equals(role, ignoreCase = true) }
                                    } else selectedRoles
                                } else {
                                    (selectedRoles + role).distinct().take(10)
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
                        label = { Text("Add custom role") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_role_input")
                    )
                    OutlinedButton(
                        onClick = {
                            val trimmed = customRoleInput.trim()
                            if (trimmed.length >= 2) {
                                if (selectedRoles.none { it.equals(trimmed, ignoreCase = true) }) {
                                    selectedRoles = (selectedRoles + trimmed).take(10)
                                }
                                customRoleInput = ""
                            }
                        },
                        border = BorderStroke(1.dp, StudioTheme.colors.accentRed)
                    ) {
                        Text("+ Add", color = StudioTheme.colors.accentGlow)
                    }
                }
            }

            OutlinedTextField(
                value = reportingTime,
                onValueChange = { reportingTime = it },
                label = { Text("Reporting Time") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_reporting_time_input")
            )

            if (error != null) {
                Text(
                    text = error ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.danger
                )
            }

            Button(
                onClick = {
                    val finalRoles = buildList {
                        addAll(selectedRoles)
                        val custom = customRoleInput.trim()
                        if (custom.length >= 2 && none { it.equals(custom, ignoreCase = true) }) {
                            add(custom)
                        }
                    }.distinct().take(10)
                    if (finalRoles.isEmpty() || reportingTime.trim().isEmpty()) {
                        error = "Select at least one role and enter reporting time."
                        return@Button
                    }
                    error = null
                    onSave(finalRoles, reportingTime)
                },
                enabled = !busy,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioTheme.colors.accentRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_updated_role_button")
            ) {
                Text("Save Roles Update", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}


