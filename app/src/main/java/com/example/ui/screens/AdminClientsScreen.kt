package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Booking
import com.example.data.Client
import com.example.data.ExternalIntents
import com.example.data.ShootEvent
import com.example.data.StaffAssignment
import com.example.data.UiState
import com.example.ui.components.BookingStatusPill
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HairlineCard
import com.example.ui.components.StudioDateUtils
import com.example.ui.theme.StudioTheme

@Composable
fun AdminClientsTab(
    clientsState: UiState<List<Client>>,
    bookings: List<Booking>,
    events: List<ShootEvent>,
    assignments: List<StaffAssignment>,
    onAddClientClick: () -> Unit,
    onImportSheetClick: () -> Unit,
    onWipeAllClients: () -> Unit,
    onEditClientClick: (Client) -> Unit,
    onDeleteClient: (Client) -> Unit,
    onNewBookingForClient: (Client) -> Unit,
    onOpenBookingDetail: (Booking) -> Unit,
    onAssignCrewForEvent: (ShootEvent) -> Unit,
    onEditAssignmentRole: (StaffAssignment) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedClient by remember { mutableStateOf<Client?>(null) }
    var showWipeClientsDialog by remember { mutableStateOf(false) }
    val today = remember { StudioDateUtils.todayIso() }

    val clients = (clientsState as? UiState.Success)?.data.orEmpty()
    val filteredClients = remember(clients, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) clients
        else clients.filter {
            it.fullName.lowercase().contains(q) ||
                it.city.lowercase().contains(q) ||
                it.whatsappPhone.lowercase().contains(q)
        }
    }

    val upcomingCountByClient = remember(events, today) {
        events.filter { it.eventDate >= today }
            .groupingBy { it.clientId }
            .eachCount()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Clients", style = MaterialTheme.typography.headlineLarge)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (clients.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showWipeClientsDialog = true },
                                border = BorderStroke(1.dp, StudioTheme.colors.danger.copy(alpha = 0.55f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = StudioTheme.colors.danger.copy(alpha = 0.1f),
                                    contentColor = StudioTheme.colors.danger
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("wipe_all_clients_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteSweep,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Wipe All", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        OutlinedButton(
                            onClick = onImportSheetClick,
                            border = BorderStroke(1.dp, StudioTheme.colors.accentGlow.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = StudioTheme.colors.accentSoft,
                                contentColor = StudioTheme.colors.accentGlow
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("import_google_sheet_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TableChart,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Import Sheet", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                // YouTube pill-shaped search bar (#F2F2F2 / #272727)
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            "Search clients by name, city, or phone",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StudioTheme.colors.secondaryText
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Search",
                            tint = StudioTheme.colors.secondaryText
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = StudioTheme.colors.chipFill,
                        unfocusedContainerColor = StudioTheme.colors.chipFill,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_search_input")
                )
            }

            HorizontalDivider(color = StudioTheme.colors.hairline)

            when (clientsState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = StudioTheme.colors.accentRed)
                    }
                }
                is UiState.Error -> {
                    EmptyStateView(
                        icon = Icons.Filled.PersonOutline,
                        title = "Unable to load clients",
                        subtitle = clientsState.message
                    )
                }
                is UiState.Success -> {
                    if (filteredClients.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Filled.PersonOutline,
                            title = if (searchQuery.isBlank()) "No clients yet" else "No matching clients",
                            subtitle = "Add your studio clients to track multi-day bookings and contact them on WhatsApp with one tap."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filteredClients, key = { it.id }) { client ->
                                val upcomingCount = upcomingCountByClient[client.id] ?: 0
                                ClientRowCard(
                                    client = client,
                                    upcomingEvents = upcomingCount,
                                    onClick = { selectedClient = client },
                                    onCallClick = { ExternalIntents.dialPhone(context, client.whatsappPhone) },
                                    onWhatsAppClick = { ExternalIntents.openWhatsApp(context, client.whatsappPhone) }
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onAddClientClick,
            containerColor = StudioTheme.colors.accentRed,
            contentColor = Color.White,
            icon = { Icon(Icons.Filled.Add, contentDescription = "Add client") },
            text = { Text("Add Client", style = MaterialTheme.typography.labelLarge) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_client_fab")
        )
    }

    val assignmentsByEvent = remember(assignments) { assignments.groupBy { it.eventId } }
    val activeClient = selectedClient?.let { sel -> clients.firstOrNull { it.id == sel.id } }
    if (activeClient != null) {
        val clientBookings = bookings.filter { it.clientId == activeClient.id }
        val clientEvents = events.filter { it.clientId == activeClient.id }
        ClientDetailSheet(
            client = activeClient,
            bookings = clientBookings,
            events = clientEvents,
            assignmentsByEvent = assignmentsByEvent,
            onEdit = {
                selectedClient = null
                onEditClientClick(activeClient)
            },
            onNewBooking = {
                selectedClient = null
                onNewBookingForClient(activeClient)
            },
            onOpenBooking = { booking ->
                selectedClient = null
                onOpenBookingDetail(booking)
            },
            onAssignCrewForEvent = onAssignCrewForEvent,
            onEditAssignmentRole = onEditAssignmentRole,
            onDelete = {
                selectedClient = null
                onDeleteClient(activeClient)
            },
            onDismiss = { selectedClient = null }
        )
    }

    if (showWipeClientsDialog) {
        AlertDialog(
            onDismissRequest = { showWipeClientsDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Text(
                    text = "Wipe All Clients?",
                    style = MaterialTheme.typography.headlineSmall,
                    color = StudioTheme.colors.danger
                )
            },
            text = {
                Text(
                    text = "This will permanently delete all ${clients.size} client records along with their linked bookings, shoot dates, and crew assignments from Firebase. This cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StudioTheme.colors.secondaryText
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWipeClientsDialog = false
                        onWipeAllClients()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioTheme.colors.danger,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_wipe_clients_button")
                ) {
                    Text("Wipe All Clients")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeClientsDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ClientRowCard(
    client: Client,
    upcomingEvents: Int,
    onClick: () -> Unit,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit
) {
    HairlineCard(
        onClick = onClick,
        modifier = Modifier.testTag("client_card_${client.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(StudioTheme.colors.chipFill),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = client.fullName.firstOrNull()?.uppercase() ?: "C",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = client.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(client.whatsappPhone)
                        if (client.city.isNotBlank()) append(" • ${client.city}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (upcomingEvents > 0) {
                    Text(
                        text = "$upcomingEvents upcoming shoot${if (upcomingEvents > 1) "s" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTheme.colors.accentRed
                    )
                }
            }

            IconButton(
                onClick = onCallClick,
                modifier = Modifier.testTag("call_client_${client.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = "Call ${client.fullName}",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            IconButton(
                onClick = onWhatsAppClick,
                modifier = Modifier.testTag("whatsapp_client_${client.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Chat,
                    contentDescription = "WhatsApp ${client.fullName}",
                    tint = StudioTheme.colors.success
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ClientDetailSheet(
    client: Client,
    bookings: List<Booking>,
    events: List<ShootEvent>,
    assignmentsByEvent: Map<String, List<StaffAssignment>>,
    onEdit: () -> Unit,
    onNewBooking: () -> Unit,
    onOpenBooking: (Booking) -> Unit,
    onAssignCrewForEvent: (ShootEvent) -> Unit,
    onEditAssignmentRole: (StaffAssignment) -> Unit,
    onDelete: () -> Unit,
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(client.fullName, style = MaterialTheme.typography.headlineMedium)
                    if (client.city.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.LocationCity, contentDescription = null, modifier = Modifier.size(14.dp), tint = StudioTheme.colors.secondaryText)
                            Text(client.city, style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.secondaryText)
                        }
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit client")
                }
            }

            HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("WhatsApp: ${client.whatsappPhone}", style = MaterialTheme.typography.bodyMedium)
                    if (client.altPhone.isNotBlank()) {
                        Text("Alternate: ${client.altPhone}", style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.secondaryText)
                    }
                    if (client.notes.isNotBlank()) {
                        HorizontalDivider(color = StudioTheme.colors.hairline, modifier = Modifier.padding(vertical = 4.dp))
                        Text(client.notes, style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.secondaryText)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { ExternalIntents.dialPhone(context, client.whatsappPhone) },
                    border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Call")
                }
                OutlinedButton(
                    onClick = { ExternalIntents.openWhatsApp(context, client.whatsappPhone) },
                    border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null, tint = StudioTheme.colors.success, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("WhatsApp")
                }
            }

            Button(
                onClick = onNewBooking,
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioTheme.colors.accentRed,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("New Booking for ${client.fullName}")
            }

            Text("Bookings & Crew Assignments (${bookings.size})", style = MaterialTheme.typography.titleMedium)
            if (bookings.isEmpty()) {
                Text("No bookings linked to this client yet.", style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.secondaryText)
            } else {
                bookings.forEach { booking ->
                    val bookingEvents = events
                        .filter { it.bookingId == booking.id }
                        .sortedBy { it.eventDate }
                    HairlineCard(onClick = { onOpenBooking(booking) }) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = booking.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                BookingStatusPill(status = booking.statusEnum())
                            }

                            bookingEvents.forEach { event ->
                                val eventCrew = assignmentsByEvent[event.id].orEmpty()
                                HorizontalDivider(color = StudioTheme.colors.hairline)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = StudioDateUtils.formatDisplayDate(event.eventDate),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = StudioTheme.colors.accentRed
                                            )
                                            Text(
                                                text = event.eventName,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                        }
                                        Button(
                                            onClick = { onAssignCrewForEvent(event) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = StudioTheme.colors.accentRed,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("client_assign_staff_${event.id}")
                                        ) {
                                            Icon(
                                                Icons.Filled.PersonAdd,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text("Assign Staff", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }

                                    if (eventCrew.isEmpty()) {
                                        Text(
                                            text = "No staff assigned yet — tap Assign Staff to choose roles",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StudioTheme.colors.secondaryText
                                        )
                                    } else {
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            eventCrew.forEach { assignment ->
                                                Surface(
                                                    onClick = { onEditAssignmentRole(assignment) },
                                                    shape = RoundedCornerShape(50),
                                                    color = StudioTheme.colors.chipFill,
                                                    border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                                                    modifier = Modifier.testTag("client_edit_role_${assignment.id}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Text(
                                                            text = "${assignment.staffName} • ${assignment.dutyRolesDisplay()}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onBackground
                                                        )
                                                        Icon(
                                                            Icons.Filled.Edit,
                                                            contentDescription = "Edit role",
                                                            tint = StudioTheme.colors.secondaryText,
                                                            modifier = Modifier.size(12.dp)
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
                }
            }

            OutlinedButton(
                onClick = onDelete,
                border = BorderStroke(1.dp, StudioTheme.colors.accentRed),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTheme.colors.accentRed),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Delete Client")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientEditorSheet(
    editingClient: Client?,
    busy: Boolean,
    onSave: (fullName: String, whatsappPhone: String, altPhone: String, city: String, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fullName by remember(editingClient) { mutableStateOf(editingClient?.fullName.orEmpty()) }
    var whatsappPhone by remember(editingClient) { mutableStateOf(editingClient?.whatsappPhone.orEmpty()) }
    var altPhone by remember(editingClient) { mutableStateOf(editingClient?.altPhone.orEmpty()) }
    var city by remember(editingClient) { mutableStateOf(editingClient?.city.orEmpty()) }
    var notes by remember(editingClient) { mutableStateOf(editingClient?.notes.orEmpty()) }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingClient == null) "New Client" else "Edit Client",
                    style = MaterialTheme.typography.headlineMedium
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Client Full Name") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("client_name_input")
            )
            OutlinedTextField(
                value = whatsappPhone,
                onValueChange = { whatsappPhone = it },
                label = { Text("Primary WhatsApp Number") },
                placeholder = { Text("+91 98765 43210") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("client_whatsapp_input")
            )
            OutlinedTextField(
                value = altPhone,
                onValueChange = { altPhone = it },
                label = { Text("Alternate Phone (optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = city,
                onValueChange = { city = it },
                label = { Text("City / Address") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Shoot Notes (optional)") },
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (error != null) {
                Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.accentRed)
            }

            Button(
                onClick = {
                    if (fullName.trim().length < 2) {
                        error = "Enter client full name."
                        return@Button
                    }
                    if (whatsappPhone.trim().length < 7) {
                        error = "Enter a valid WhatsApp phone number."
                        return@Button
                    }
                    error = null
                    onSave(fullName, whatsappPhone, altPhone, city, notes)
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
                    .testTag("save_client_button")
            ) {
                Text("Save Client", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
