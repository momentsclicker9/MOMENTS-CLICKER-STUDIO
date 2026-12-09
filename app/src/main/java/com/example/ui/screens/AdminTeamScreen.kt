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
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.QrCode2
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
import com.example.data.PaymentStatus
import com.example.data.StaffAssignment
import com.example.data.StaffPayment
import com.example.data.StudioMessage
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
    messages: List<StudioMessage>,
    payments: List<StaffPayment>,
    themeMode: AppThemeMode,
    busy: Boolean,
    onApproveStaff: (StudioUser) -> Unit,
    onRejectPendingStaff: (StudioUser) -> Unit,
    onToggleDisableStaff: (StudioUser) -> Unit,
    onUpdateSpecialties: (StudioUser, List<String>) -> Unit,
    onPromoteToAdmin: (StudioUser) -> Unit,
    onOpenMessageStaff: (StudioUser) -> Unit,
    onOpenPayStaff: (StudioUser) -> Unit,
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
    val unreadMessagesByStaff = remember(messages) {
        messages.filter { it.unread() && it.senderRole == UserRole.STAFF.name }
            .groupingBy { it.staffUid }
            .eachCount()
    }
    val totalPaidByStaff = remember(payments) {
        payments.filter { it.statusEnum() == PaymentStatus.PAID }
            .groupBy { it.staffUid }
            .mapValues { (_, list) -> list.sumOf { it.amountInr } }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Team & Payouts", style = MaterialTheme.typography.headlineLarge)
            StatusPill(
                text = "${approvedUsers.size} ACTIVE CREW",
                containerColor = StudioTheme.colors.accentSoft,
                contentColor = StudioTheme.colors.accentGlow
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
                                    contentColor = StudioTheme.colors.accentGlow
                                )
                            }
                        }

                        items(pendingUsers, key = { "pending_${it.uid}" }) { member ->
                            HairlineCard(
                                backgroundColor = StudioTheme.colors.cardFill,
                                borderColor = StudioTheme.colors.accentRed.copy(alpha = 0.4f),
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
                                                text = member.rolesSummary(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StudioTheme.colors.accentGlow
                                            )
                                            Text(
                                                text = listOf(member.phone, member.email).filter { it.isNotBlank() }.joinToString(" • "),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = StudioTheme.colors.secondaryText
                                            )
                                        }
                                        StatusPill(
                                            text = "PENDING",
                                            containerColor = StudioTheme.colors.accentSoft,
                                            contentColor = StudioTheme.colors.accentGlow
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
                                            shape = RoundedCornerShape(10.dp),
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
                                            border = BorderStroke(1.dp, StudioTheme.colors.danger),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StudioTheme.colors.danger),
                                            shape = RoundedCornerShape(10.dp),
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

                    item(key = "approved_header") {
                        Text(
                            text = "Approved Crew",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    items(approvedUsers, key = { "approved_${it.uid}" }) { member ->
                        val shiftCount = shiftsByStaff[member.uid]?.size ?: 0
                        val unreadReplies = unreadMessagesByStaff[member.uid] ?: 0
                        val totalPaid = totalPaidByStaff[member.uid] ?: 0.0
                        TeamMemberCard(
                            member = member,
                            isSelf = member.uid == currentAdmin.uid,
                            shiftCount = shiftCount,
                            unreadMessageCount = unreadReplies,
                            totalPaidInr = totalPaid,
                            onClick = { inspectingMember = member },
                            onMessageClick = { onOpenMessageStaff(member) },
                            onPayClick = { onOpenPayStaff(member) },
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
                                isSelf = false,
                                shiftCount = shiftsByStaff[member.uid]?.size ?: 0,
                                unreadMessageCount = 0,
                                totalPaidInr = totalPaidByStaff[member.uid] ?: 0.0,
                                onClick = { inspectingMember = member },
                                onMessageClick = { onOpenMessageStaff(member) },
                                onPayClick = { onOpenPayStaff(member) },
                                onCallClick = { ExternalIntents.dialPhone(context, member.phone) },
                                onWhatsAppClick = { ExternalIntents.openWhatsApp(context, member.phone) }
                            )
                        }
                    }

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
                                        tint = StudioTheme.colors.accentGlow,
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
                                            text = currentAdmin.email,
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
            onUpdateSpecialties = { onUpdateSpecialties(liveMember, it) },
            onMessageClick = {
                inspectingMember = null
                onOpenMessageStaff(liveMember)
            },
            onPayClick = {
                inspectingMember = null
                onOpenPayStaff(liveMember)
            },
            onToggleDisable = { onToggleDisableStaff(liveMember) },
            onPromoteToAdmin = { onPromoteToAdmin(liveMember) },
            onDismiss = { inspectingMember = null }
        )
    }
}

@Composable
private fun TeamMemberCard(
    member: StudioUser,
    isSelf: Boolean,
    shiftCount: Int,
    unreadMessageCount: Int,
    totalPaidInr: Double,
    onClick: () -> Unit,
    onMessageClick: () -> Unit,
    onPayClick: () -> Unit,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit
) {
    val isDisabled = member.statusEnum() == UserStatus.DISABLED
    HairlineCard(
        onClick = onClick,
        borderColor = if (unreadMessageCount > 0) StudioTheme.colors.accentRed.copy(alpha = 0.55f) else StudioTheme.colors.hairline,
        modifier = Modifier.testTag("team_member_card_${member.uid}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(if (isDisabled) StudioTheme.colors.dangerSoft else StudioTheme.colors.accentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = member.fullName.firstOrNull()?.uppercase() ?: "M",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isDisabled) StudioTheme.colors.danger else StudioTheme.colors.accentGlow
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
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
                                containerColor = StudioTheme.colors.dangerSoft,
                                contentColor = StudioTheme.colors.danger
                            )
                        }
                        if (unreadMessageCount > 0) {
                            StatusPill(
                                text = "$unreadMessageCount NEW",
                                containerColor = StudioTheme.colors.accentRed,
                                contentColor = Color.White
                            )
                        }
                    }
                    Text(
                        text = member.rolesSummary(),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.accentGlow
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "$shiftCount shoot${if (shiftCount == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTheme.colors.secondaryText
                        )
                        if (totalPaidInr > 0.0) {
                            Text(
                                text = "Paid ₹${totalPaidInr.toInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTheme.colors.success
                            )
                        }
                        if (member.hasPaymentDetails()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.QrCode2,
                                    contentDescription = "UPI ready",
                                    tint = StudioTheme.colors.accentGlow,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "UPI Ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioTheme.colors.accentGlow
                                )
                            }
                        }
                    }
                }
            }

            if (!isSelf) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onMessageClick,
                        border = BorderStroke(1.dp, StudioTheme.colors.accentRed.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("message_staff_${member.uid}")
                    ) {
                        Icon(
                            Icons.Filled.Forum,
                            contentDescription = null,
                            tint = StudioTheme.colors.accentGlow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Message", style = MaterialTheme.typography.labelMedium, color = StudioTheme.colors.accentGlow)
                    }
                    Button(
                        onClick = onPayClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioTheme.colors.accentRed,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("pay_staff_${member.uid}")
                    ) {
                        Icon(
                            Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Pay", style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = onCallClick, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Filled.Call, contentDescription = "Call ${member.fullName}", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onWhatsAppClick, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Filled.Chat, contentDescription = "WhatsApp ${member.fullName}", tint = StudioTheme.colors.success, modifier = Modifier.size(18.dp))
                    }
                }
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
    onUpdateSpecialties: (List<String>) -> Unit,
    onMessageClick: () -> Unit,
    onPayClick: () -> Unit,
    onToggleDisable: () -> Unit,
    onPromoteToAdmin: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedDate by remember { mutableStateOf<String?>(null) }
    var selectedRoles by remember(member.uid, member.specialties, member.specialty) {
        mutableStateOf(member.resolvedSpecialties())
    }
    val allRoleChips = remember(selectedRoles) {
        (StudioPresets.staffSpecialties + selectedRoles).distinct()
    }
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
                        text = listOf(member.phone, member.email).filter { it.isNotBlank() }.joinToString(" • "),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.secondaryText
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            if (!isSelf) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onMessageClick,
                        border = BorderStroke(1.dp, StudioTheme.colors.accentRed),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Filled.Forum, contentDescription = null, tint = StudioTheme.colors.accentGlow, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Direct Message", color = StudioTheme.colors.accentGlow)
                    }
                    Button(
                        onClick = onPayClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioTheme.colors.accentRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pay Staff")
                    }
                }
            }

            // Multi-Role Editor
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Studio Roles (Multi-Select)", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${selectedRoles.size} active",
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
                                if (!busy) {
                                    val updated = if (isSelected) {
                                        if (selectedRoles.size > 1) {
                                            selectedRoles.filterNot { it.equals(spec, ignoreCase = true) }
                                        } else selectedRoles
                                    } else {
                                        (selectedRoles + spec).distinct().take(12)
                                    }
                                    selectedRoles = updated
                                    onUpdateSpecialties(updated)
                                }
                            }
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
                                    color = StudioTheme.colors.accentGlow
                                )
                                StatusPill(
                                    text = if (confirmed) "CONFIRMED" else "PENDING",
                                    containerColor = if (confirmed) StudioTheme.colors.successSoft else StudioTheme.colors.accentSoft,
                                    contentColor = if (confirmed) StudioTheme.colors.success else StudioTheme.colors.accentGlow
                                )
                            }
                            Text("${shift.eventName} • ${shift.clientName}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${shift.dutyRolesDisplay()} • Report ${shift.reportingTime} • ${shift.venueName}",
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
                    border = BorderStroke(1.dp, if (isDisabled) StudioTheme.colors.success else StudioTheme.colors.danger),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = if (isDisabled) StudioTheme.colors.success else StudioTheme.colors.danger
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
