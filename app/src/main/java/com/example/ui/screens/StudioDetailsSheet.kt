package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Upload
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExternalIntents
import com.example.data.QrImageHelper
import com.example.data.StudioProfile
import com.example.ui.components.HairlineCard
import com.example.ui.theme.StudioTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioDetailsSheet(
    profile: StudioProfile,
    canEdit: Boolean,
    busy: Boolean = false,
    onSave: (
        studioName: String,
        phoneNumbers: List<String>,
        email: String,
        address: String,
        qrCodeBase64: String,
        onDone: () -> Unit
    ) -> Unit = { _, _, _, _, _, _ -> },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var isEditing by remember { mutableStateOf(false) }

    // Editable fields (synchronized whenever Edit mode opens)
    var studioName by remember(profile, isEditing) { mutableStateOf(profile.displayStudioName()) }
    val phoneFields = remember(profile, isEditing) {
        mutableStateListOf<String>().apply {
            val existing = profile.cleanPhones()
            if (existing.isEmpty()) add("") else addAll(existing)
        }
    }
    var email by remember(profile, isEditing) { mutableStateOf(profile.email) }
    var address by remember(profile, isEditing) { mutableStateOf(profile.address) }
    var qrBase64 by remember(profile, isEditing) { mutableStateOf(profile.qrCodeBase64) }
    var encodingQr by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            encodingQr = true
            validationError = null
            QrImageHelper.encodePickedImageToBase64(context, uri)
                .onSuccess { encoded ->
                    qrBase64 = encoded
                }
                .onFailure { err ->
                    validationError = err.message ?: "Unable to read QR code image."
                }
            encodingQr = false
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
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_moments_logo),
                        contentDescription = "Studio Logo",
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    listOf(StudioTheme.colors.accentGlow, StudioTheme.colors.accentRed)
                                ),
                                shape = RoundedCornerShape(14.dp)
                            )
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEditing) "Edit Studio Details" else profile.displayStudioName(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Your Dream - Our Passion",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioTheme.colors.accentGlow
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (canEdit && !isEditing) {
                        OutlinedButton(
                            onClick = {
                                validationError = null
                                isEditing = true
                            },
                            border = BorderStroke(1.dp, StudioTheme.colors.accentGlow.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = StudioTheme.colors.accentSoft,
                                contentColor = StudioTheme.colors.accentGlow
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("edit_studio_details_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close studio details")
                    }
                }
            }

            HorizontalDivider(color = StudioTheme.colors.hairline)

            if (!isEditing) {
                // --- VIEW MODE (Staff & Admin) ---
                val phones = profile.cleanPhones()

                // Studio Name
                HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Business,
                            contentDescription = null,
                            tint = StudioTheme.colors.accentGlow,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Studio Name",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTheme.colors.secondaryText
                            )
                            Text(
                                text = profile.displayStudioName(),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Phone Numbers
                HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.Phone,
                                contentDescription = null,
                                tint = StudioTheme.colors.accentGlow,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Phone Numbers",
                                style = MaterialTheme.typography.labelMedium,
                                color = StudioTheme.colors.secondaryText
                            )
                        }

                        if (phones.isEmpty()) {
                            Text(
                                text = if (canEdit) "Tap Edit to add studio phone numbers." else "No studio phone numbers added yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTheme.colors.secondaryText
                            )
                        } else {
                            phones.forEachIndexed { idx, phone ->
                                if (idx > 0) HorizontalDivider(color = StudioTheme.colors.hairline)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = phone,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { ExternalIntents.dialPhone(context, phone) }) {
                                            Icon(
                                                Icons.Filled.Call,
                                                contentDescription = "Call $phone",
                                                tint = MaterialTheme.colorScheme.onBackground
                                            )
                                        }
                                        IconButton(onClick = { ExternalIntents.openWhatsApp(context, phone) }) {
                                            Icon(
                                                Icons.Filled.Chat,
                                                contentDescription = "WhatsApp $phone",
                                                tint = StudioTheme.colors.success
                                            )
                                        }
                                        IconButton(onClick = { ExternalIntents.copyToClipboard(context, "Phone number", phone) }) {
                                            Icon(
                                                Icons.Filled.ContentCopy,
                                                contentDescription = "Copy $phone",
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

                // Email ID
                HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Email,
                            contentDescription = null,
                            tint = StudioTheme.colors.accentGlow,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Email ID",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTheme.colors.secondaryText
                            )
                            Text(
                                text = profile.email.ifBlank {
                                    if (canEdit) "Tap Edit to add studio email" else "Not added yet"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (profile.email.isBlank()) StudioTheme.colors.secondaryText else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        if (profile.email.isNotBlank()) {
                            IconButton(onClick = { ExternalIntents.sendEmail(context, profile.email) }) {
                                Icon(Icons.Filled.Email, contentDescription = "Send email", tint = StudioTheme.colors.accentGlow)
                            }
                            IconButton(onClick = { ExternalIntents.copyToClipboard(context, "Studio Email", profile.email) }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy email", tint = StudioTheme.colors.secondaryText, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Studio Address
                HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = StudioTheme.colors.accentGlow,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Studio Address",
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioTheme.colors.secondaryText
                            )
                            Text(
                                text = profile.address.ifBlank {
                                    if (canEdit) "Tap Edit to add studio address" else "Not added yet"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (profile.address.isBlank()) StudioTheme.colors.secondaryText else MaterialTheme.colorScheme.onBackground
                            )
                        }
                        if (profile.address.isNotBlank()) {
                            Column {
                                IconButton(
                                    onClick = {
                                        ExternalIntents.openGoogleMaps(context, "", profile.address)
                                    }
                                ) {
                                    Icon(Icons.Filled.Map, contentDescription = "Open address in Maps", tint = StudioTheme.colors.accentGlow)
                                }
                                IconButton(
                                    onClick = {
                                        ExternalIntents.copyToClipboard(context, "Studio Address", profile.address)
                                    }
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy address", tint = StudioTheme.colors.secondaryText, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }

                // Studio QR Code
                HairlineCard(
                    backgroundColor = StudioTheme.colors.cardFill,
                    borderColor = StudioTheme.colors.accentGlow.copy(alpha = 0.35f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.QrCode2,
                                contentDescription = null,
                                tint = StudioTheme.colors.accentGlow,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Studio QR Code",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }

                        val qrBitmap = remember(profile.qrCodeBase64) {
                            QrImageHelper.decodeBase64ToBitmap(profile.qrCodeBase64)
                        }
                        if (qrBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(220.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White)
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Studio QR Code",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(200.dp)
                                )
                            }
                        } else {
                            Text(
                                text = if (canEdit) {
                                    "No QR code uploaded yet. Tap Edit above to upload your studio payment or contact QR code."
                                } else {
                                    "Studio QR code has not been uploaded yet."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTheme.colors.secondaryText
                            )
                        }
                    }
                }
            } else {
                // --- EDIT MODE (Admin Only) ---
                OutlinedTextField(
                    value = studioName,
                    onValueChange = { studioName = it },
                    label = { Text("Studio Name *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_name_input")
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Phone Numbers",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (phoneFields.size < 6) {
                            TextButton(
                                onClick = { phoneFields.add("") },
                                modifier = Modifier.testTag("add_studio_phone_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Number", color = StudioTheme.colors.accentGlow)
                            }
                        }
                    }

                    phoneFields.forEachIndexed { index, phoneValue ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = phoneValue,
                                onValueChange = { phoneFields[index] = it },
                                label = { Text(if (index == 0) "Primary Phone" else "Phone ${index + 1}") },
                                placeholder = { Text("+91 98765 43210") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("studio_phone_input_$index")
                            )
                            if (phoneFields.size > 1) {
                                IconButton(onClick = { phoneFields.removeAt(index) }) {
                                    Icon(
                                        Icons.Filled.DeleteOutline,
                                        contentDescription = "Remove phone number",
                                        tint = StudioTheme.colors.danger
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Studio Email ID") },
                    placeholder = { Text("studio@momentsclicker.com") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_email_input")
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Studio Address") },
                    placeholder = { Text("Full studio address, landmark, city") },
                    minLines = 2,
                    maxLines = 4,
                    colors = fieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_address_input")
                )

                // Studio QR Upload Card
                HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Studio QR Code", style = MaterialTheme.typography.titleSmall)
                            if (qrBase64.isNotBlank()) {
                                TextButton(onClick = { qrBase64 = "" }) {
                                    Text("Remove", color = StudioTheme.colors.danger)
                                }
                            }
                        }

                        val previewBitmap = remember(qrBase64) {
                            QrImageHelper.decodeBase64ToBitmap(qrBase64)
                        }
                        if (previewBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(180.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White)
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = previewBitmap.asImageBitmap(),
                                    contentDescription = "Selected Studio QR preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(164.dp)
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                qrPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !encodingQr,
                            border = BorderStroke(1.dp, StudioTheme.colors.accentGlow.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upload_studio_qr_button")
                        ) {
                            if (encodingQr) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = StudioTheme.colors.accentGlow
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Processing QR…")
                            } else {
                                Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (qrBase64.isBlank()) "Upload Studio QR Code" else "Change Studio QR Code",
                                    color = StudioTheme.colors.accentGlow
                                )
                            }
                        }
                    }
                }

                if (validationError != null) {
                    Text(
                        text = validationError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = StudioTheme.colors.danger
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { isEditing = false },
                        enabled = !busy,
                        border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (studioName.trim().length < 2) {
                                validationError = "Enter a studio name (at least 2 characters)."
                                return@Button
                            }
                            validationError = null
                            onSave(
                                studioName.trim(),
                                phoneFields.map { it.trim() }.filter { it.isNotEmpty() },
                                email.trim(),
                                address.trim(),
                                qrBase64
                            ) {
                                isEditing = false
                            }
                        },
                        enabled = !busy && !encodingQr,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioTheme.colors.accentRed,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(50.dp)
                            .testTag("save_studio_details_button")
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                        } else {
                            Text("Save Details", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}
