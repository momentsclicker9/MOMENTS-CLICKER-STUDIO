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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.AckStatus
import com.example.data.AppThemeMode
import com.example.data.ExternalIntents
import com.example.data.StaffAssignment
import com.example.data.StudioPresets
import com.example.data.StudioUser
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.UserStatus
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HairlineCard
import com.example.ui.components.MonthlyCalendarGrid
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioDateUtils
import com.example.ui.components.YoutubeFilterPill
import com.example.ui.theme.StudioTheme

@Composable
fun AdminTeamTab(
    currentAdmin: StudioUser,
    usersState: UiState<List<StudioUser>>,
    assignments: List<StaffAssignment>,
    themeMode: AppThemeMode,
    busy: Boolean,
    onApproveStaff: (StudioUser) -> Unit,
    onRejectPendingStaff: (StudioUser) -> Unit,
    onToggleDisableStaff: (StudioUser) -> Unit,
    onUpdateSpecialty: (StudioUser, String) -> Unit,
    onPromoteToAdmin: (StudioUser) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var inspectingMember by remember { mutableStateOf<StudioUser?>(null) }

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val pendingUsers = remember(users) { users.filter { it.statusEnum() == UserStatus.PENDING } }
    val approvedUsers = remember(users) { users.filter { it.statusEnum() == UserStatus.APPROVED } }
    val disabledUsers = remember(users) { users.filter { it.statusEnum() == UserStatus.DISABLED } }
    val shiftsByStaff = remember(assignments) { assignments.groupBy { it.staffUid } }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Team", style = MaterialTheme.typography.headlineLarge)
            StatusPill(
                text = "${approvedUsers.size} ACTIVE CREW",
                containerColor = StudioTheme.colors.chipFill,
                contentColor = MaterialTheme.colorScheme.onBackground
            )
        }
        HorizontalDivider(color = StudioTheme.colors.hairline)

        when (usersState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = StudioTheme.colors.accentRed)
                }
            }
            is UiState.Error -> {
                EmptyStateView(
                    icon = Icons.Filled.Groups,
                    title = "Unable to load studio team",
                    subtitle = usersState.message
                )
            }
            is UiState.Success -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Pending Approvals section at top
                    if (pendingUsers.isNotEmpty()) {
                        item(key = "pending_header") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Pending Approvals", style = MaterialTheme.typography.titleMedium)
                                StatusPill(
                                    text = pendingUsers.size.toString(),
                                    containerColor = StudioTheme.colors.accentSoft,
                                    contentColor = StudioTheme.colors.accentRed
                                )
                            }
                        }

                        items(pendingUsers, key = { "pending_${it.uid}" }) { member ->
                            HairlineCard(
                                backgroundColor = StudioTheme.colors.cardFill,
                                borderColor = StudioTheme.colors.accentRed.copy(alpha = 0.35f),
                                modifier = Modifier.testTag("pending_staff_card_${member.uid}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(member.fullName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                text = "@${member.username} • ${member.specialty}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StudioTheme.colors.secondaryText
                                            )
                                            Text(
                                                text = member.phone,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StudioTheme.colors.secondaryText
                                            )
                                        }
                                        StatusPill(
                                            text = "PENDING",
                                            containerColor = StudioTheme.colors.accentSoft,
                                            contentColor = StudioTheme.colors.accentRed
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = { onApproveStaff(member) },
                                            enabled = !busy,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = StudioTheme.colors.success,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("approve_staff_${member.uid}")
                                        ) {
                                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Approve", style = MaterialTheme.typography.labelLarge)
                                        }
                                        OutlinedButton(
                                            onClick = { onRejectPendingStaff(member) },
                                            enabled = !busy,
                                            border = BorderStroke(1.dp, StudioTheme.colors.accentRed),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTheme.colors.accentRed),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("reject_staff_${member.uid}")
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Reject", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Approved Crew section
                    item(key = "approved_header") {
                        Text(
                            text = "Approved Crew",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(approvedUsers, key = { "approved_${it.uid}" }) { member ->
                        val shiftCount = shiftsByStaff[member.uid]?.size ?: 0
                        TeamMemberCard(
                            member = member,
                            shiftCount = shiftCount,
                            onClick = { inspectingMember = member },
                            onCallClick = { ExternalIntents.dialPhone(context, member.phone) },
                            onWhatsAppClick = { ExternalIntents.openWhatsApp(context, member.phone) }
                        )
                    }

                    if (disabledUsers.isNotEmpty()) {
                        item(key = "disabled_header") {
                            Text(
                                text = "Disabled Accounts",
                                style = MaterialTheme.typography.titleMedium,
                                color = StudioTheme.colors.secondaryText,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                        items(disabledUsers, key = { "disabled_${it.uid}" }) { member ->
                            TeamMemberCard(
                                member = member,
                                shiftCount = shiftsByStaff[member.uid]?.size ?: 0,
                                onClick = { inspectingMember = member },
                                onCallClick = { ExternalIntents.dialPhone(context, member.phone) },
                                onWhatsAppClick = { ExternalIntents.openWhatsApp(context, member.phone) }
                            )
                        }
                    }

                    // Studio Preferences & Owner Session Card
                    item(key = "admin_settings_section") {
                        HorizontalDivider(
                            color = StudioTheme.colors.hairline,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DarkMode,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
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

                                HorizontalDivider(color = StudioTheme.colors.hairline)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(currentAdmin.fullName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "@${currentAdmin.username} • ${currentAdmin.email}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StudioTheme.colors.secondaryText
                                        )
                                    }
                                    StatusPill(
                                        text = "ADMIN",
                                        containerColor = StudioTheme.colors.successSoft,
                                        contentColor = StudioTheme.colors.success
                                    )
                                }

                                OutlinedButton(
                                    onClick = onSignOut,
                                    border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Sign Out", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val liveMember = inspectingMember?.let { m -> users.firstOrNull { it.uid == m.uid } }
    if (liveMember != null) {
        TeamMemberDetailSheet(
            member = liveMember,
            isSelf = liveMember.uid == currentAdmin.uid,
            memberAssignments = shiftsByStaff[liveMember.uid].orEmpty(),
            busy = busy,
            onUpdateSpecialty = { onUpdateSpecialty(liveMember, it) },
            onToggleDisable = { onToggleDisableStaff(liveMember) },
            onPromoteToAdmin = { onPromoteToAdmin(liveMember) },
            onDismiss = { inspectingMember = null }
        )
    }
}

@Composable
private fun TeamMemberCard(
    member: StudioUser,
    shiftCount: Int,
    onClick: () -> Unit,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit
) {
    val isDisabled = member.statusEnum() == UserStatus.DISABLED
    HairlineCard(
        onClick = onClick,
        modifier = Modifier.testTag("team_member_card_${member.uid}")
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
                    .background(if (isDisabled) StudioTheme.colors.accentSoft else StudioTheme.colors.chipFill),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = member.fullName.firstOrNull()?.uppercase() ?: "M",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDisabled) StudioTheme.colors.accentRed else MaterialTheme.colorScheme.onBackground
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(member.fullName, style = MaterialTheme.typography.titleMedium)
                    if (member.roleEnum() == UserRole.ADMIN) {
                        StatusPill(
                            text = "ADMIN",
                            containerColor = StudioTheme.colors.successSoft,
                            contentColor = StudioTheme.colors.success
                        )
                    } else if (isDisabled) {
                        StatusPill(
                            text = "DISABLED",
                            containerColor = StudioTheme.colors.accentSoft,
                            contentColor = StudioTheme.colors.accentRed
                        )
                    }
                }
                Text(
                    text = "@${member.username} • ${member.specialty}",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.secondaryText
                )
                Text(
                    text = "$shiftCount assigned shoot${if (shiftCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTheme.colors.accentRed
                )
            }

            IconButton(onClick = onCallClick) {
                Icon(Icons.Filled.Call, contentDescription = "Call ${member.fullName}")
            }
            IconButton(onClick = onWhatsAppClick) {
                Icon(Icons.Filled.Chat, contentDescription = "WhatsApp ${member.fullName}", tint = StudioTheme.colors.success)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TeamMemberDetailSheet(
    member: StudioUser,
    isSelf: Boolean,
    memberAssignments: List<StaffAssignment>,
    busy: Boolean,
    onUpdateSpecialty: (String) -> Unit,
    onToggleDisable: () -> Unit,
    onPromoteToAdmin: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedDate by remember { mutableStateOf<String?>(null) }
    val markedDates = remember(memberAssignments) { memberAssignments.map { it.eventDate }.toSet() }
    val visibleShifts = remember(memberAssignments, selectedDate) {
        if (selectedDate == null) memberAssignments
        else memberAssignments.filter { it.eventDate == selectedDate }
    }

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
                    Text(member.fullName, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = "@${member.username} • ${member.phone}",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.secondaryText
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            // Specialty selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Primary Specialty", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioPresets.staffSpecialties.forEach { spec ->
                        YoutubeFilterPill(
                            label = spec,
                            selected = member.specialty == spec,
                            onClick = { if (!busy) onUpdateSpecialty(spec) }
                        )
                    }
                }
            }

            // Member assigned calendar view
            Text("Assigned Working Dates (${memberAssignments.size})", style = MaterialTheme.typography.titleMedium)
            MonthlyCalendarGrid(
                markedDates = markedDates,
                selectedDate = selectedDate,
                onSelectDate = { selectedDate = it }
            )

            if (visibleShifts.isEmpty()) {
                Text(
                    text = "No shoots assigned for the selected period.",
                    style = MaterialTheme.typography.bodySmall,
                    color = StudioTheme.colors.secondaryText
                )
            } else {
                visibleShifts.forEach { shift ->
                    val confirmed = shift.ackStatusEnum() == AckStatus.CONFIRMED
                    HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = StudioDateUtils.formatDisplayDate(shift.eventDate),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StudioTheme.colors.accentRed
                                )
                                StatusPill(
                                    text = if (confirmed) "CONFIRMED" else "PENDING",
                                    containerColor = if (confirmed) StudioTheme.colors.successSoft else StudioTheme.colors.accentSoft,
                                    contentColor = if (confirmed) StudioTheme.colors.success else StudioTheme.colors.accentRed
                                )
                            }
                            Text("${shift.eventName} • ${shift.clientName}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${shift.dutyRole} • Report ${shift.reportingTime} • ${shift.venueName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTheme.colors.secondaryText
                            )
                        }
                    }
                }
            }

            if (!isSelf) {
                HorizontalDivider(color = StudioTheme.colors.hairline)
                if (member.roleEnum() != UserRole.ADMIN && member.statusEnum() == UserStatus.APPROVED) {
                    OutlinedButton(
                        onClick = onPromoteToAdmin,
                        enabled = !busy,
                        border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Promote to Studio Admin")
                    }
                }

                val isDisabled = member.statusEnum() == UserStatus.DISABLED
                OutlinedButton(
                    onClick = onToggleDisable,
                    enabled = !busy,
                    border = BorderStroke(1.dp, if (isDisabled) StudioTheme.colors.success else StudioTheme.colors.accentRed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isDisabled) StudioTheme.colors.success else StudioTheme.colors.accentRed
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toggle_disable_staff_${member.uid}")
                ) {
                    Icon(
                        imageVector = if (isDisabled) Icons.Filled.VerifiedUser else Icons.Filled.Block,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(if (isDisabled) "Reactivate Crew Access" else "Disable Crew Account")
                }
            }
        }
    }
}
