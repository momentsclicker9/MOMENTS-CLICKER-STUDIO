package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.net.URI
import java.util.concurrent.TimeUnit

data class DriveSpreadsheetFile(
    val id: String,
    val name: String,
    val modifiedTime: String = ""
)

data class ParsedSheetData(
    val spreadsheetId: String? = null,
    val title: String,
    val tabNames: List<String> = emptyList(),
    val activeTab: String = "",
    val headers: List<String>,
    val rows: List<List<String>>
)

data class ColumnMapping(
    val nameIndex: Int = 0,
    val phoneIndex: Int = 1,
    val altPhoneIndex: Int? = null,
    val cityIndex: Int? = null,
    val notesIndex: Int? = null
)

data class ClientImportCandidate(
    val fullName: String,
    val whatsappPhone: String,
    val altPhone: String = "",
    val city: String = "",
    val notes: String = ""
)

data class ClientImportPreview(
    val readyToImport: List<ClientImportCandidate>,
    val duplicateCount: Int,
    val invalidCount: Int
)

object GoogleSheetsClientImporter {
    const val SHEETS_READONLY_SCOPE = "https://www.googleapis.com/auth/spreadsheets.readonly"
    const val DRIVE_METADATA_SCOPE = "https://www.googleapis.com/auth/drive.metadata.readonly"

    private const val MAX_BYTES = 5 * 1024 * 1024 // 5 MB safety limit
    private const val MAX_ROWS = 2000

    private val SPREADSHEET_ID_REGEX = Regex("^[a-zA-Z0-9_-]{15,120}$")
    private val SHEET_PATH_ID_REGEX = Regex("/spreadsheets/d/([a-zA-Z0-9_-]{15,120})")
    private val GID_REGEX = Regex("(?:[?&#]|^)gid=(\\d+)")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * Extracts and strictly validates a Google Spreadsheet ID from either a
     * docs.google.com HTTPS URL or a bare spreadsheet ID. Rejects non-Google hosts.
     */
    fun extractSpreadsheetId(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null

        if (SPREADSHEET_ID_REGEX.matches(trimmed)) {
            return trimmed
        }

        val normalized = if (trimmed.startsWith("docs.google.com/")) "https://$trimmed" else trimmed
        val uri = runCatching { URI(normalized) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (scheme != "https" || host != "docs.google.com") return null

        val path = uri.path ?: return null
        val match = SHEET_PATH_ID_REGEX.find(path) ?: return null
        val candidateId = match.groupValues[1]
        return candidateId.takeIf { SPREADSHEET_ID_REGEX.matches(it) }
    }

    fun extractGid(rawInput: String): String? {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return null
        return GID_REGEX.find(trimmed)?.groupValues?.getOrNull(1)
    }

    suspend fun listDriveSpreadsheets(accessToken: String): Result<List<DriveSpreadsheetFile>> =
        withContext(Dispatchers.IO) {
            try {
                val url = HttpUrl.Builder()
                    .scheme("https")
                    .host("www.googleapis.com")
                    .addPathSegments("drive/v3/files")
                    .addQueryParameter("q", "mimeType='application/vnd.google-apps.spreadsheet' and trashed=false")
                    .addQueryParameter("fields", "files(id,name,modifiedTime)")
                    .addQueryParameter("orderBy", "modifiedTime desc")
                    .addQueryParameter("pageSize", "30")
                    .build()

                val request = Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $accessToken")
                    .header("Accept", "application/json")
                    .get()
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val apiMsg = parseGoogleApiError(body)
                        return@withContext Result.failure(
                            IllegalStateException(apiMsg ?: "Could not list Google Spreadsheets (HTTP ${response.code}).")
                        )
                    }
                    val root = JSONObject(body)
                    val files = root.optJSONArray("files") ?: JSONArray()
                    val list = buildList {
                        for (i in 0 until files.length()) {
                            val item = files.optJSONObject(i) ?: continue
                            val id = item.optString("id").trim()
                            val name = item.optString("name").trim()
                            val modified = item.optString("modifiedTime").trim()
                            if (id.isNotEmpty() && name.isNotEmpty()) {
                                add(DriveSpreadsheetFile(id = id, name = name, modifiedTime = modified))
                            }
                        }
                    }
                    Result.success(list)
                }
            } catch (e: Exception) {
                Result.failure(IllegalStateException(e.message ?: "Unable to connect to Google Drive."))
            }
        }

    suspend fun fetchSpreadsheetWithOAuth(
        accessToken: String,
        spreadsheetId: String,
        requestedTab: String? = null
    ): Result<ParsedSheetData> = withContext(Dispatchers.IO) {
        if (!SPREADSHEET_ID_REGEX.matches(spreadsheetId)) {
            return@withContext Result.failure(IllegalArgumentException("Invalid Google Spreadsheet ID."))
        }
        try {
            val metaUrl = HttpUrl.Builder()
                .scheme("https")
                .host("sheets.googleapis.com")
                .addPathSegments("v4/spreadsheets")
                .addPathSegment(spreadsheetId)
                .addQueryParameter("fields", "properties.title,sheets.properties.title")
                .build()

            val metaReq = Request.Builder()
                .url(metaUrl)
                .header("Authorization", "Bearer $accessToken")
                .header("Accept", "application/json")
                .get()
                .build()

            val title: String
            val tabs: List<String>
            httpClient.newCall(metaReq).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMsg = parseGoogleApiError(body)
                    return@withContext Result.failure(
                        IllegalStateException(apiMsg ?: "Unable to open spreadsheet (HTTP ${response.code}).")
                    )
                }
                val json = JSONObject(body)
                title = json.optJSONObject("properties")?.optString("title").orEmpty().ifBlank { "Google Sheet" }
                val sheetsArr = json.optJSONArray("sheets") ?: JSONArray()
                tabs = buildList {
                    for (i in 0 until sheetsArr.length()) {
                        val t = sheetsArr.optJSONObject(i)
                            ?.optJSONObject("properties")
                            ?.optString("title")
                            .orEmpty()
                        if (t.isNotBlank()) add(t)
                    }
                }
            }

            if (tabs.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("This spreadsheet has no sheets."))
            }

            val targetTab = if (!requestedTab.isNullOrBlank() && requestedTab in tabs) {
                requestedTab
            } else {
                tabs.first()
            }
            val safeTabRange = "'${targetTab.replace("'", "''")}'!A1:Z${MAX_ROWS + 1}"

            val valuesUrl = HttpUrl.Builder()
                .scheme("https")
                .host("sheets.googleapis.com")
                .addPathSegments("v4/spreadsheets")
                .addPathSegment(spreadsheetId)
                .addPathSegment("values")
                .addPathSegment(safeTabRange)
                .addQueryParameter("valueRenderOption", "FORMATTED_VALUE")
                .build()

            val valuesReq = Request.Builder()
                .url(valuesUrl)
                .header("Authorization", "Bearer $accessToken")
                .header("Accept", "application/json")
                .get()
                .build()

            httpClient.newCall(valuesReq).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiMsg = parseGoogleApiError(body)
                    return@withContext Result.failure(
                        IllegalStateException(apiMsg ?: "Unable to read rows from '$targetTab' (HTTP ${response.code}).")
                    )
                }
                val json = JSONObject(body)
                val valuesArr = json.optJSONArray("values") ?: JSONArray()
                val rawRows = buildList {
                    for (r in 0 until minOf(valuesArr.length(), MAX_ROWS + 1)) {
                        val rowArr = valuesArr.optJSONArray(r) ?: continue
                        val cells = buildList {
                            for (c in 0 until rowArr.length()) {
                                add(rowArr.optString(c, "").trim())
                            }
                        }
                        if (cells.any { it.isNotBlank() }) add(cells)
                    }
                }
                buildParsedSheetData(
                    spreadsheetId = spreadsheetId,
                    title = title,
                    tabNames = tabs,
                    activeTab = targetTab,
                    rawRows = rawRows
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Failed to read Google Spreadsheet."))
        }
    }

    suspend fun fetchPublicSheetCsv(
        spreadsheetId: String,
        gid: String? = null
    ): Result<ParsedSheetData> = withContext(Dispatchers.IO) {
        if (!SPREADSHEET_ID_REGEX.matches(spreadsheetId)) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid Google Sheets link."))
        }
        try {
            val urlBuilder = HttpUrl.Builder()
                .scheme("https")
                .host("docs.google.com")
                .addPathSegment("spreadsheets")
                .addPathSegment("d")
                .addPathSegment(spreadsheetId)
                .addPathSegment("export")
                .addQueryParameter("format", "csv")

            if (!gid.isNullOrBlank() && gid.all { it.isDigit() }) {
                urlBuilder.addQueryParameter("gid", gid)
            }

            val request = Request.Builder()
                .url(urlBuilder.build())
                .header("Accept", "text/csv,text/plain")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "This Google Sheet is private. Tap 'Connect Google Sheets' above to open it securely, or set sharing to 'Anyone with the link'."
                        )
                    )
                }
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val stream = response.body?.byteStream()
                    ?: return@withContext Result.failure(IllegalStateException("Empty response from Google Sheets."))

                val text = readBoundedUtf8(stream)
                if (contentType.contains("text/html") || text.trimStart().startsWith("<!DOCTYPE", ignoreCase = true) ||
                    text.trimStart().startsWith("<html", ignoreCase = true)
                ) {
                    return@withContext Result.failure(
                        IllegalStateException(
                            "This Google Sheet requires sign-in. Tap 'Connect Google Sheets' above to access your private spreadsheets."
                        )
                    )
                }

                val rows = parseCsvText(text)
                buildParsedSheetData(
                    spreadsheetId = spreadsheetId,
                    title = "Google Sheet",
                    tabNames = emptyList(),
                    activeTab = "",
                    rawRows = rows
                )
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Could not load Google Sheet."))
        }
    }

    suspend fun parseCsvStream(
        inputStream: InputStream,
        title: String = "Imported CSV"
    ): Result<ParsedSheetData> = withContext(Dispatchers.IO) {
        try {
            val text = readBoundedUtf8(inputStream)
            val rows = parseCsvText(text)
            buildParsedSheetData(
                spreadsheetId = null,
                title = title.ifBlank { "Imported CSV" },
                tabNames = emptyList(),
                activeTab = "",
                rawRows = rows
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Could not parse CSV file."))
        }
    }

    private fun buildParsedSheetData(
        spreadsheetId: String?,
        title: String,
        tabNames: List<String>,
        activeTab: String,
        rawRows: List<List<String>>
    ): Result<ParsedSheetData> {
        if (rawRows.size < 2) {
            return Result.failure(
                IllegalStateException("Spreadsheet needs a header row and at least one client row.")
            )
        }
        val maxCols = rawRows.maxOf { it.size }.coerceAtMost(30)
        val rawHeaders = rawRows.first()
        val headers = (0 until maxCols).map { idx ->
            rawHeaders.getOrNull(idx)?.trim().orEmpty().ifBlank { "Column ${idx + 1}" }
        }
        val dataRows = rawRows.drop(1)
            .take(MAX_ROWS)
            .map { row ->
                (0 until maxCols).map { idx -> row.getOrNull(idx)?.trim().orEmpty() }
            }
            .filter { row -> row.any { it.isNotBlank() } }

        if (dataRows.isEmpty()) {
            return Result.failure(IllegalStateException("No client rows found below the header row."))
        }

        return Result.success(
            ParsedSheetData(
                spreadsheetId = spreadsheetId,
                title = title,
                tabNames = tabNames,
                activeTab = activeTab,
                headers = headers,
                rows = dataRows
            )
        )
    }

    fun guessColumnMapping(headers: List<String>): ColumnMapping {
        val lower = headers.map { it.lowercase().trim() }

        fun findFirst(vararg keywords: String, exclude: Set<Int> = emptySet()): Int? {
            for (keyword in keywords) {
                val idx = lower.indexOfFirst { h -> h.contains(keyword) }
                if (idx >= 0 && idx !in exclude) return idx
            }
            return null
        }

        val nameIdx = findFirst(
            "client name", "full name", "customer name", "couple", "bride", "groom", "name", "client", "party"
        ) ?: 0

        val phoneIdx = findFirst(
            "whatsapp", "primary phone", "mobile", "phone", "contact", "number", "tel", "cell", "ph",
            exclude = setOf(nameIdx)
        ) ?: (if (headers.size > 1) (if (nameIdx == 0) 1 else 0) else 0)

        val altPhoneIdx = findFirst(
            "alt", "alternate", "secondary", "phone 2", "mobile 2", "other phone", "backup",
            exclude = setOf(nameIdx, phoneIdx)
        )

        val cityIdx = findFirst(
            "city", "address", "location", "venue", "town", "area", "place",
            exclude = setOfNotNull(nameIdx, phoneIdx, altPhoneIdx)
        )

        val notesIdx = findFirst(
            "note", "remark", "package", "event", "shoot", "wedding", "comment", "detail", "budget", "email", "info",
            exclude = setOfNotNull(nameIdx, phoneIdx, altPhoneIdx, cityIdx)
        )

        return ColumnMapping(
            nameIndex = nameIdx,
            phoneIndex = phoneIdx,
            altPhoneIndex = altPhoneIdx,
            cityIndex = cityIdx,
            notesIndex = notesIdx
        )
    }

    fun buildPreview(
        data: ParsedSheetData,
        mapping: ColumnMapping,
        existingClients: List<Client>
    ): ClientImportPreview {
        val seenPhoneKeys = existingClients
            .mapNotNull { normalizePhoneKey(it.whatsappPhone) }
            .toMutableSet()

        val ready = mutableListOf<ClientImportCandidate>()
        var duplicates = 0
        var invalid = 0

        for (row in data.rows) {
            val rawName = row.getOrNull(mapping.nameIndex)?.trim().orEmpty()
            val rawPhone = row.getOrNull(mapping.phoneIndex)?.trim().orEmpty()
            val rawAlt = mapping.altPhoneIndex?.let { row.getOrNull(it)?.trim().orEmpty() }.orEmpty()
            val rawCity = mapping.cityIndex?.let { row.getOrNull(it)?.trim().orEmpty() }.orEmpty()
            val rawNotes = mapping.notesIndex?.let { row.getOrNull(it)?.trim().orEmpty() }.orEmpty()

            val cleanName = rawName.take(100).trim()
            val cleanPhone = sanitizePhone(rawPhone)
            val cleanAlt = sanitizePhone(rawAlt).take(20)
            val cleanCity = rawCity.take(100).trim()
            val cleanNotes = rawNotes.take(1000).trim()

            if (cleanName.length !in 2..100 || cleanPhone.length !in 7..20) {
                invalid++
                continue
            }

            val phoneKey = normalizePhoneKey(cleanPhone)
            if (phoneKey != null && !seenPhoneKeys.add(phoneKey)) {
                duplicates++
                continue
            }

            ready.add(
                ClientImportCandidate(
                    fullName = cleanName,
                    whatsappPhone = cleanPhone,
                    altPhone = cleanAlt,
                    city = cleanCity,
                    notes = cleanNotes
                )
            )
        }

        return ClientImportPreview(
            readyToImport = ready,
            duplicateCount = duplicates,
            invalidCount = invalid
        )
    }

    private fun sanitizePhone(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val cleaned = buildString {
            trimmed.forEachIndexed { idx, ch ->
                when {
                    ch.isDigit() -> append(ch)
                    ch == '+' && idx == 0 -> append(ch)
                    ch == ' ' || ch == '-' -> append(ch)
                }
            }
        }.replace(Regex("\\s+"), " ").trim()
        return if (cleaned.length <= 20) cleaned else cleaned.filter { it.isDigit() || it == '+' }.take(20)
    }

    private fun normalizePhoneKey(phone: String): String? {
        val digits = phone.filter { it.isDigit() }
        if (digits.length < 7) return null
        return if (digits.length >= 10) digits.takeLast(10) else digits
    }

    private fun readBoundedUtf8(stream: InputStream): String {
        val reader = BufferedReader(InputStreamReader(stream, Charsets.UTF_8))
        val sb = StringBuilder()
        val buffer = CharArray(8192)
        var total = 0
        while (true) {
            val read = reader.read(buffer)
            if (read <= 0) break
            total += read
            if (total > MAX_BYTES / 2) {
                sb.append(buffer, 0, read)
                break
            }
            sb.append(buffer, 0, read)
        }
        return sb.toString().removePrefix("\uFEFF")
    }

    private fun parseCsvText(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentCell = StringBuilder()
        var inQuotes = false
        var i = 0
        val len = text.length

        while (i < len && rows.size <= MAX_ROWS + 1) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < len && text[i + 1] == '"') {
                        currentCell.append('"')
                        i += 2
                        continue
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentCell.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentCell.toString().trim())
                        currentCell.setLength(0)
                    }
                    '\r' -> {
                        if (i + 1 < len && text[i + 1] == '\n') i++
                        currentRow.add(currentCell.toString().trim())
                        currentCell.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(currentCell.toString().trim())
                        currentCell.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> currentCell.append(ch)
                }
            }
            i++
        }

        if (currentCell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentCell.toString().trim())
            if (currentRow.any { it.isNotBlank() }) rows.add(currentRow.toList())
        }
        return rows
    }

    private fun parseGoogleApiError(body: String): String? {
        return runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }
}
