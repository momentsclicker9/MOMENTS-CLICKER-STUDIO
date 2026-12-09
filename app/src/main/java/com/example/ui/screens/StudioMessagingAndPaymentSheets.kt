package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExternalIntents
import com.example.data.PaymentStatus
import com.example.data.QrImageHelper
import com.example.data.StaffPayment
import com.example.data.StudioMessage
import com.example.data.StudioUser
import com.example.data.UserRole
import com.example.ui.components.HairlineCard
import com.example.ui.components.StatusPill
import com.example.ui.components.StudioDateUtils
import com.example.ui.components.YoutubeFilterPill
import com.example.ui.theme.StudioTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectMessageThreadSheet(
    title: String,
    subtitle: String,
    viewerRole: UserRole,
    messages: List<StudioMessage>,
    busy: Boolean,
    onMarkRead: () -> Unit,
    onSendMessage: (String, () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        onMarkRead()
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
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
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.accentGlow
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close chat")
                }
            }

            HorizontalDivider(color = StudioTheme.colors.hairline)

            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forum,
                            contentDescription = null,
                            tint = StudioTheme.colors.accentGlow,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "No messages yet",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Send a message below — an instant in-app notification will be delivered.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTheme.colors.secondaryText
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 180.dp, max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        val isMine = msg.senderRole == viewerRole.name
                        MessageBubble(message = msg, isMine = isMine)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Write a direct message…") },
                    colors = fieldColors,
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("direct_message_input")
                )
                IconButton(
                    onClick = {
                        val trimmed = draft.trim()
                        if (trimmed.isNotEmpty() && !busy) {
                            onSendMessage(trimmed) { draft = "" }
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
                        .testTag("send_direct_message_button")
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
}

@Composable
fun MessageBubble(message: StudioMessage, isMine: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp
            ),
            color = if (isMine) StudioTheme.colors.accentRed else StudioTheme.colors.cardFill,
            border = if (isMine) null else BorderStroke(1.dp, StudioTheme.colors.hairline),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!isMine) {
                    Text(
                        text = message.senderName,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTheme.colors.accentGlow
                    )
                }
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isMine) Color.White else MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = StudioDateUtils.formatTimestamp(message.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMine) Color.White.copy(alpha = 0.72f) else StudioTheme.colors.secondaryText
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPayStaffSheet(
    staff: StudioUser,
    staffPayments: List<StaffPayment>,
    busy: Boolean,
    onRecordPayment: (
        amountInr: Double,
        shootTitle: String,
        note: String,
        referenceId: String,
        status: PaymentStatus,
        onDone: () -> Unit
    ) -> Unit,
    onMarkPaymentPaid: (StaffPayment, String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember { mutableStateOf("") }
    var shootTitle by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var referenceId by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(PaymentStatus.PAID) }
    var error by remember { mutableStateOf<String?>(null) }

    val qrBitmap = remember(staff.upiQrBase64) {
        QrImageHelper.decodeBase64ToBitmap(staff.upiQrBase64)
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
                    Text("Pay ${staff.fullName}", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        text = staff.rolesSummary(),
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.accentGlow
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            // Staff UPI ID & QR Card
            HairlineCard(
                backgroundColor = StudioTheme.colors.cardFill,
                borderColor = StudioTheme.colors.accentRed.copy(alpha = 0.4f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "STAFF UPI DETAILS",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTheme.colors.accentGlow
                            )
                            Text(
                                text = staff.upiId.ifBlank { "No UPI ID added by staff yet" },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (staff.upiId.isNotBlank()) {
                                    MaterialTheme.colorScheme.onBackground
                                } else {
                                    StudioTheme.colors.secondaryText
                                }
                            )
                        }
                        if (staff.upiId.isNotBlank()) {
                            IconButton(
                                onClick = { ExternalIntents.copyToClipboard(context, "UPI ID", staff.upiId) },
                                modifier = Modifier.testTag("copy_staff_upi_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = "Copy UPI ID",
                                    tint = StudioTheme.colors.accentGlow
                                )
                            }
                        }
                    }

                    if (qrBitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            modifier = Modifier.size(190.dp)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "${staff.fullName} UPI QR Code",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Text(
                            text = "Scan QR with any UPI app or tap Pay via UPI App below",
                            style = MaterialTheme.typography.labelSmall,
                            color = StudioTheme.colors.secondaryText
                        )
                    } else if (staff.upiId.isBlank()) {
                        Text(
                            text = "Ask ${staff.fullName} to add their UPI ID or QR code in their Payments tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTheme.colors.secondaryText
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                label = { Text("Amount (₹ INR)") },
                placeholder = { Text("5000") },
                leadingIcon = { Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_amount_input")
            )

            OutlinedTextField(
                value = shootTitle,
                onValueChange = { shootTitle = it },
                label = { Text("Shoot / Event Name (optional)") },
                placeholder = { Text("Sen Wedding - Haldi & Reception") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = referenceId,
                    onValueChange = { referenceId = it },
                    label = { Text("UTR / Ref ID (optional)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentStatus.entries.forEach { st ->
                    YoutubeFilterPill(
                        label = if (st == PaymentStatus.PAID) "Mark as Paid" else "Schedule Pending",
                        selected = status == st,
                        onClick = { status = st },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (error != null) {
                Text(error ?: "", style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.danger)
            }

            if (staff.upiId.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        val amt = amountText.toDoubleOrNull()
                        ExternalIntents.openUpiPayment(
                            context = context,
                            upiId = staff.upiId,
                            payeeName = staff.fullName,
                            amountInr = amt,
                            note = shootTitle.ifBlank { "Moments Clicker Payout" }
                        )
                    },
                    border = BorderStroke(1.dp, StudioTheme.colors.accentRed),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("launch_upi_app_button")
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, tint = StudioTheme.colors.accentGlow, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pay via UPI App (GPay / PhonePe / Paytm)", color = StudioTheme.colors.accentGlow)
                }
            }

            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                        error = "Enter a valid amount greater than ₹0."
                        return@Button
                    }
                    error = null
                    onRecordPayment(amount, shootTitle, note, referenceId, status) {
                        amountText = ""
                        shootTitle = ""
                        note = ""
                        referenceId = ""
                    }
                },
                enabled = !busy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioTheme.colors.accentRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("record_payment_button")
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Record Payment & Notify Staff", style = MaterialTheme.typography.labelLarge)
            }

            if (staffPayments.isNotEmpty()) {
                HorizontalDivider(color = StudioTheme.colors.hairline)
                Text("Payment History (${staffPayments.size})", style = MaterialTheme.typography.titleMedium)
                staffPayments.forEach { payment ->
                    val isPaid = payment.statusEnum() == PaymentStatus.PAID
                    HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "₹${payment.amountInr.toInt()}${if (payment.shootTitle.isNotBlank()) " • ${payment.shootTitle}" else ""}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (payment.referenceId.isNotBlank()) {
                                    Text(
                                        text = "Ref: ${payment.referenceId}",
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
                            if (isPaid) {
                                StatusPill(
                                    text = "PAID",
                                    containerColor = StudioTheme.colors.successSoft,
                                    contentColor = StudioTheme.colors.success
                                )
                            } else {
                                OutlinedButton(
                                    onClick = { onMarkPaymentPaid(payment, referenceId) },
                                    enabled = !busy,
                                    border = BorderStroke(1.dp, StudioTheme.colors.success),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("Mark Paid", style = MaterialTheme.typography.labelSmall, color = StudioTheme.colors.success)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffUpiSetupSheet(
    currentUpiId: String,
    currentQrBase64: String,
    busy: Boolean,
    onSave: (upiId: String, qrBase64: String, onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var upiId by remember(currentUpiId) { mutableStateOf(currentUpiId) }
    var qrBase64 by remember(currentQrBase64) { mutableStateOf(currentQrBase64) }
    var processingImage by remember { mutableStateOf(false) }
    var imageError by remember { mutableStateOf<String?>(null) }

    val qrBitmap = remember(qrBase64) { QrImageHelper.decodeBase64ToBitmap(qrBase64) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                processingImage = true
                imageError = null
                val encodedResult = withContext(Dispatchers.IO) {
                    QrImageHelper.encodePickedImageToBase64(context, uri)
                }
                processingImage = false
                encodedResult
                    .onSuccess { qrBase64 = it }
                    .onFailure {
                        imageError = it.message ?: "Could not process selected QR image. Please try another screenshot or photo."
                    }
            }
        }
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
                Text("UPI ID & Payment QR", style = MaterialTheme.typography.headlineMedium)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            Text(
                text = "Add your UPI ID and/or upload your UPI QR code screenshot so the Studio Admin can pay you directly.",
                style = MaterialTheme.typography.bodySmall,
                color = StudioTheme.colors.secondaryText
            )

            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it },
                label = { Text("Your UPI ID") },
                placeholder = { Text("yourname@okhdfcbank / 9876543210@ybl") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("staff_upi_id_input")
            )

            HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (qrBitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            modifier = Modifier.size(190.dp)
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Your uploaded UPI QR code",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioTheme.colors.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = StudioTheme.colors.accentGlow,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        Text(
                            text = "No QR code uploaded yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTheme.colors.secondaryText
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                qrPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !processingImage,
                            border = BorderStroke(1.dp, StudioTheme.colors.accentRed),
                            modifier = Modifier.testTag("pick_upi_qr_button")
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null, tint = StudioTheme.colors.accentGlow, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (processingImage) "Optimizing…" else if (qrBitmap != null) "Change QR" else "Upload QR Image",
                                color = StudioTheme.colors.accentGlow
                            )
                        }
                        if (qrBase64.isNotBlank()) {
                            OutlinedButton(
                                onClick = { qrBase64 = "" },
                                border = BorderStroke(1.dp, StudioTheme.colors.danger)
                            ) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove QR", tint = StudioTheme.colors.danger, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (imageError != null) {
                Text(imageError ?: "", style = MaterialTheme.typography.bodySmall, color = StudioTheme.colors.danger)
            }

            Button(
                onClick = {
                    onSave(upiId.trim(), qrBase64) { onDismiss() }
                },
                enabled = !busy && !processingImage,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioTheme.colors.accentRed,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_staff_upi_button")
            ) {
                Text("Save Payment Details", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
