package com.example.ui.screens

import android.app.Activity
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Client
import com.example.data.ClientImportCandidate
import com.example.data.ColumnMapping
import com.example.data.DriveSpreadsheetFile
import com.example.data.GoogleSheetsClientImporter
import com.example.data.ParsedSheetData
import com.example.ui.components.HairlineCard
import com.example.ui.components.StatusPill
import com.example.ui.components.YoutubeFilterPill
import com.example.ui.theme.StudioTheme
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoogleSheetsImportSheet(
    existingClients: List<Client>,
    busy: Boolean,
    onImportClients: (List<ClientImportCandidate>, onSuccess: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // OAuth token kept strictly in memory for the duration of this sheet.
    var googleAccessToken by remember { mutableStateOf<String?>(null) }
    var driveFiles by remember { mutableStateOf<List<DriveSpreadsheetFile>>(emptyList()) }
    var driveSearch by remember { mutableStateOf("") }
    var sheetUrlInput by remember { mutableStateOf("") }

    var parsedSheet by remember { mutableStateOf<ParsedSheetData?>(null) }
    var columnMapping by remember { mutableStateOf(ColumnMapping()) }

    var loadingMessage by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    fun loadDriveSpreadsheets(token: String) {
        scope.launch {
            loadingMessage = "Loading your Google Spreadsheets…"
            errorMessage = null
            GoogleSheetsClientImporter.listDriveSpreadsheets(token)
                .onSuccess { files ->
                    driveFiles = files
                    loadingMessage = null
                }
                .onFailure { err ->
                    loadingMessage = null
                    errorMessage = err.message ?: "Could not load Google Drive spreadsheets."
                }
        }
    }

    fun openSpreadsheetById(spreadsheetId: String, requestedTab: String? = null, gid: String? = null) {
        scope.launch {
            loadingMessage = "Reading spreadsheet rows…"
            errorMessage = null
            val token = googleAccessToken
            val result = if (!token.isNullOrBlank()) {
                GoogleSheetsClientImporter.fetchSpreadsheetWithOAuth(
                    accessToken = token,
                    spreadsheetId = spreadsheetId,
                    requestedTab = requestedTab
                )
            } else {
                GoogleSheetsClientImporter.fetchPublicSheetCsv(
                    spreadsheetId = spreadsheetId,
                    gid = gid
                )
            }
            result.onSuccess { data ->
                parsedSheet = data
                columnMapping = GoogleSheetsClientImporter.guessColumnMapping(data.headers)
                loadingMessage = null
            }.onFailure { err ->
                loadingMessage = null
                errorMessage = err.message ?: "Unable to read spreadsheet."
            }
        }
    }

    val authResolutionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        if (activityResult.resultCode == Activity.RESULT_OK && activityResult.data != null) {
            runCatching {
                Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(activityResult.data)
            }.onSuccess { authResult ->
                val token = authResult.accessToken
                if (!token.isNullOrBlank()) {
                    googleAccessToken = token
                    loadDriveSpreadsheets(token)
                } else {
                    loadingMessage = null
                    errorMessage = "Google did not return a Sheets access token. Try again or import a CSV file."
                }
            }.onFailure { err ->
                loadingMessage = null
                errorMessage = err.message ?: "Google Sheets authorization failed."
            }
        } else {
            loadingMessage = null
            errorMessage = "Google Sheets access was cancelled."
        }
    }

    val csvPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            loadingMessage = "Reading CSV file…"
            errorMessage = null
            val result = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val name = queryDisplayName(context, uri) ?: "Imported CSV"
                    GoogleSheetsClientImporter.parseCsvStream(stream, name)
                } ?: Result.failure(IllegalStateException("Could not open selected CSV file."))
            }.getOrElse { Result.failure(it) }

            result.onSuccess { data ->
                parsedSheet = data
                columnMapping = GoogleSheetsClientImporter.guessColumnMapping(data.headers)
                loadingMessage = null
            }.onFailure { err ->
                loadingMessage = null
                errorMessage = err.message ?: "Could not read CSV file."
            }
        }
    }

    fun requestGoogleSheetsAuthorization() {
        loadingMessage = "Connecting to Google Sheets…"
        errorMessage = null
        val authRequest = AuthorizationRequest.builder()
            .setRequestedScopes(
                listOf(
                    Scope(GoogleSheetsClientImporter.SHEETS_READONLY_SCOPE),
                    Scope(GoogleSheetsClientImporter.DRIVE_METADATA_SCOPE)
                )
            )
            .build()

        Identity.getAuthorizationClient(context)
            .authorize(authRequest)
            .addOnSuccessListener { result ->
                if (result.hasResolution()) {
                    val pendingIntent = result.pendingIntent
                    if (pendingIntent != null) {
                        val intentSenderReq = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
                        authResolutionLauncher.launch(intentSenderReq)
                    } else {
                        loadingMessage = null
                        errorMessage = "Unable to open Google permission screen."
                    }
                } else {
                    val token = result.accessToken
                    if (!token.isNullOrBlank()) {
                        googleAccessToken = token
                        loadDriveSpreadsheets(token)
                    } else {
                        loadingMessage = null
                        errorMessage = "Could not authorize Google Sheets. Try pasting a shared link or importing CSV."
                    }
                }
            }
            .addOnFailureListener { err ->
                loadingMessage = null
                errorMessage = err.localizedMessage
                    ?: "Google Sheets sign-in unavailable on this device. You can still paste a shared link or pick a CSV file."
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (parsedSheet != null) {
                        IconButton(
                            onClick = {
                                parsedSheet = null
                                errorMessage = null
                            }
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to spreadsheet list"
                            )
                        }
                    }
                    Column {
                        Text(
                            text = if (parsedSheet == null) "Import from Google Sheets" else "Map Columns & Preview",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = if (parsedSheet == null) {
                                "Sync your existing client spreadsheet into Moments Clicker"
                            } else {
                                parsedSheet!!.title
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTheme.colors.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close import sheet")
                }
            }

            if (loadingMessage != null) {
                HairlineCard(backgroundColor = StudioTheme.colors.accentSoft) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = StudioTheme.colors.accentGlow
                        )
                        Text(
                            text = loadingMessage ?: "Loading…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            if (errorMessage != null) {
                HairlineCard(
                    backgroundColor = StudioTheme.colors.danger.copy(alpha = 0.12f),
                    borderColor = StudioTheme.colors.danger.copy(alpha = 0.45f)
                ) {
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            val activeData = parsedSheet
            if (activeData == null) {
                // STEP 1: Choose Google Sheet via OAuth, Paste Link, or CSV
                HairlineCard(
                    backgroundColor = StudioTheme.colors.cardFill,
                    borderColor = StudioTheme.colors.accentGlow.copy(alpha = 0.35f)
                ) {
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
                                Icons.Filled.TableChart,
                                contentDescription = null,
                                tint = StudioTheme.colors.accentGlow,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Option 1 • Connect Google Sheets",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            if (googleAccessToken != null) {
                                StatusPill(
                                    text = "Connected",
                                    containerColor = StudioTheme.colors.success.copy(alpha = 0.16f),
                                    contentColor = StudioTheme.colors.success
                                )
                            }
                        }

                        if (googleAccessToken == null) {
                            Text(
                                text = "Read-only access to browse and import your private Google Spreadsheets directly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTheme.colors.secondaryText
                            )
                            Button(
                                onClick = { requestGoogleSheetsAuthorization() },
                                enabled = loadingMessage == null,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioTheme.colors.accentRed,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("connect_google_sheets_button")
                            ) {
                                Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Connect Google Sheets", style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tap a spreadsheet to load clients:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioTheme.colors.secondaryText
                                )
                                TextButton(
                                    onClick = { googleAccessToken?.let { loadDriveSpreadsheets(it) } },
                                    enabled = loadingMessage == null
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Refresh", color = StudioTheme.colors.accentGlow)
                                }
                            }

                            if (driveFiles.size > 4) {
                                OutlinedTextField(
                                    value = driveSearch,
                                    onValueChange = { driveSearch = it },
                                    label = { Text("Filter spreadsheets") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            val matchingFiles = remember(driveFiles, driveSearch) {
                                val q = driveSearch.trim().lowercase()
                                if (q.isEmpty()) driveFiles
                                else driveFiles.filter { it.name.lowercase().contains(q) }
                            }

                            if (matchingFiles.isEmpty()) {
                                Text(
                                    text = "No spreadsheets found in Drive. You can paste a spreadsheet link below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioTheme.colors.secondaryText
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    matchingFiles.take(12).forEach { file ->
                                        Surface(
                                            onClick = { openSpreadsheetById(file.id) },
                                            shape = RoundedCornerShape(10.dp),
                                            color = StudioTheme.colors.chipFill,
                                            border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("drive_sheet_${file.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    Icons.Filled.Description,
                                                    contentDescription = null,
                                                    tint = StudioTheme.colors.success,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = file.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Text(
                                                    text = "Open",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = StudioTheme.colors.accentGlow
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Option 2: Paste Google Sheet Link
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
                                Icons.Filled.Link,
                                contentDescription = null,
                                tint = StudioTheme.colors.accentGlow,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Option 2 • Paste Google Sheet Link",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "Paste any docs.google.com/spreadsheets/d/... link. Works with your connected account or any link-shared sheet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTheme.colors.secondaryText
                        )
                        OutlinedTextField(
                            value = sheetUrlInput,
                            onValueChange = { sheetUrlInput = it },
                            label = { Text("Google Spreadsheet URL or ID") },
                            placeholder = { Text("https://docs.google.com/spreadsheets/d/...") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_sheet_url_input")
                        )
                        OutlinedButton(
                            onClick = {
                                val id = GoogleSheetsClientImporter.extractSpreadsheetId(sheetUrlInput)
                                if (id == null) {
                                    errorMessage = "Enter a valid Google Sheets link (docs.google.com/spreadsheets/d/...)."
                                } else {
                                    openSpreadsheetById(
                                        spreadsheetId = id,
                                        gid = GoogleSheetsClientImporter.extractGid(sheetUrlInput)
                                    )
                                }
                            },
                            enabled = loadingMessage == null && sheetUrlInput.isNotBlank(),
                            border = BorderStroke(1.dp, StudioTheme.colors.accentGlow.copy(alpha = 0.6f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("load_sheet_link_button")
                        ) {
                            Text("Load Spreadsheet Link", color = StudioTheme.colors.accentGlow)
                        }
                    }
                }

                // Option 3: Upload CSV exported from Google Sheets
                HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Filled.UploadFile,
                                contentDescription = null,
                                tint = StudioTheme.colors.accentGlow,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Option 3 • Import CSV File",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "In Google Sheets, tap File → Download → Comma Separated Values (.csv), then pick the file here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTheme.colors.secondaryText
                        )
                        OutlinedButton(
                            onClick = {
                                csvPickerLauncher.launch(
                                    arrayOf(
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "application/vnd.ms-excel",
                                        "text/plain"
                                    )
                                )
                            },
                            enabled = loadingMessage == null,
                            border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("pick_csv_file_button")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Choose CSV File")
                        }
                    }
                }
            } else {
                // STEP 2: Tab selector + Column mapping + Live Preview + Import CTA
                if (activeData.tabNames.size > 1 && activeData.spreadsheetId != null && googleAccessToken != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Sheet Tab",
                            style = MaterialTheme.typography.labelMedium,
                            color = StudioTheme.colors.secondaryText
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeData.tabNames.forEach { tab ->
                                YoutubeFilterPill(
                                    label = tab,
                                    selected = tab == activeData.activeTab,
                                    onClick = {
                                        if (tab != activeData.activeTab) {
                                            openSpreadsheetById(
                                                spreadsheetId = activeData.spreadsheetId,
                                                requestedTab = tab
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                val preview = remember(activeData, columnMapping, existingClients) {
                    GoogleSheetsClientImporter.buildPreview(activeData, columnMapping, existingClients)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusPill(
                        text = "${preview.readyToImport.size} Ready",
                        containerColor = StudioTheme.colors.success.copy(alpha = 0.16f),
                        contentColor = StudioTheme.colors.success
                    )
                    if (preview.duplicateCount > 0) {
                        StatusPill(
                            text = "${preview.duplicateCount} Duplicates skipped",
                            containerColor = StudioTheme.colors.chipFill,
                            contentColor = StudioTheme.colors.secondaryText
                        )
                    }
                    if (preview.invalidCount > 0) {
                        StatusPill(
                            text = "${preview.invalidCount} Incomplete",
                            containerColor = StudioTheme.colors.warning.copy(alpha = 0.18f),
                            contentColor = StudioTheme.colors.warning
                        )
                    }
                }

                HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Match Spreadsheet Columns", style = MaterialTheme.typography.titleMedium)

                        ColumnSelectorRow(
                            fieldLabel = "Client Name *",
                            headers = activeData.headers,
                            selectedIndex = columnMapping.nameIndex,
                            allowNone = false,
                            onSelect = { idx ->
                                if (idx != null) columnMapping = columnMapping.copy(nameIndex = idx)
                            }
                        )
                        ColumnSelectorRow(
                            fieldLabel = "WhatsApp / Phone *",
                            headers = activeData.headers,
                            selectedIndex = columnMapping.phoneIndex,
                            allowNone = false,
                            onSelect = { idx ->
                                if (idx != null) columnMapping = columnMapping.copy(phoneIndex = idx)
                            }
                        )
                        ColumnSelectorRow(
                            fieldLabel = "Alternate Phone",
                            headers = activeData.headers,
                            selectedIndex = columnMapping.altPhoneIndex,
                            allowNone = true,
                            onSelect = { idx -> columnMapping = columnMapping.copy(altPhoneIndex = idx) }
                        )
                        ColumnSelectorRow(
                            fieldLabel = "City / Address",
                            headers = activeData.headers,
                            selectedIndex = columnMapping.cityIndex,
                            allowNone = true,
                            onSelect = { idx -> columnMapping = columnMapping.copy(cityIndex = idx) }
                        )
                        ColumnSelectorRow(
                            fieldLabel = "Notes / Package",
                            headers = activeData.headers,
                            selectedIndex = columnMapping.notesIndex,
                            allowNone = true,
                            onSelect = { idx -> columnMapping = columnMapping.copy(notesIndex = idx) }
                        )
                    }
                }

                if (preview.readyToImport.isNotEmpty()) {
                    Text(
                        text = "Preview (first ${minOf(5, preview.readyToImport.size)} of ${preview.readyToImport.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = StudioTheme.colors.secondaryText
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        preview.readyToImport.take(5).forEach { client ->
                            HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = client.fullName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = buildString {
                                            append(client.whatsappPhone)
                                            if (client.city.isNotBlank()) append(" • ${client.city}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioTheme.colors.secondaryText
                                    )
                                    if (client.notes.isNotBlank()) {
                                        Text(
                                            text = client.notes,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioTheme.colors.accentGlow,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    HairlineCard(backgroundColor = StudioTheme.colors.cardFill) {
                        Text(
                            text = if (preview.duplicateCount > 0) {
                                "All valid clients in this sheet are already in your Moments Clicker database."
                            } else {
                                "No valid clients matched. Check that Client Name and WhatsApp/Phone columns are mapped correctly above."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = StudioTheme.colors.secondaryText,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                HorizontalDivider(color = StudioTheme.colors.hairline)

                Button(
                    onClick = {
                        onImportClients(preview.readyToImport) {
                            onDismiss()
                        }
                    },
                    enabled = !busy && loadingMessage == null && preview.readyToImport.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioTheme.colors.accentRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_import_clients_button")
                ) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Import ${preview.readyToImport.size} Client${if (preview.readyToImport.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnSelectorRow(
    fieldLabel: String,
    headers: List<String>,
    selectedIndex: Int?,
    allowNone: Boolean,
    onSelect: (Int?) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedText = if (selectedIndex != null && selectedIndex in headers.indices) {
        headers[selectedIndex]
    } else {
        "Not mapped"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = fieldLabel,
            style = MaterialTheme.typography.bodySmall,
            color = StudioTheme.colors.secondaryText,
            modifier = Modifier.weight(0.45f)
        )
        Box(modifier = Modifier.weight(0.55f)) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = StudioTheme.colors.chipFill,
                border = BorderStroke(1.dp, StudioTheme.colors.hairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedText,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selectedIndex == null) StudioTheme.colors.secondaryText else MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Choose column for $fieldLabel",
                        tint = StudioTheme.colors.secondaryText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(StudioTheme.colors.cardFill)
            ) {
                if (allowNone) {
                    DropdownMenuItem(
                        text = { Text("Not mapped", color = StudioTheme.colors.secondaryText) },
                        onClick = {
                            expanded = false
                            onSelect(null)
                        }
                    )
                }
                headers.forEachIndexed { index, header ->
                    DropdownMenuItem(
                        text = { Text(header) },
                        onClick = {
                            expanded = false
                            onSelect(index)
                        }
                    )
                }
            }
        }
    }
}

private fun queryDisplayName(context: Context, uri: android.net.Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()
}
