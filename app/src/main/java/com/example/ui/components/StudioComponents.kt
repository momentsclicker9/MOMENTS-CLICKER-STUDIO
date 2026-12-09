package com.example.ui.components

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.BookingStatus
import com.example.data.StudioNotification
import com.example.data.StudioNotificationHelper
import com.example.ui.theme.StudioTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun StudioWordmark(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    studioName: String = "Moments Clicker",
    onClick: (() -> Unit)? = null
) {
    val cleanTitle = studioName.trim().ifBlank { "Moments Clicker" }
    val rowModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(end = 6.dp, top = 4.dp, bottom = 4.dp)
            .testTag("studio_logo_header_button")
    } else {
        modifier
    }

    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_moments_logo),
            contentDescription = "$cleanTitle logo",
            modifier = Modifier
                .size(if (compact) 34.dp else 46.dp)
                .clip(RoundedCornerShape(if (compact) 10.dp else 14.dp))
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        listOf(StudioTheme.colors.accentGlow, StudioTheme.colors.accentRed)
                    ),
                    shape = RoundedCornerShape(if (compact) 10.dp else 14.dp)
                )
        )
        Column {
            Text(
                text = if (compact) cleanTitle else cleanTitle.uppercase(),
                style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact) {
                Text(
                    text = "Your Dream - Our Passion",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = StudioTheme.colors.accentGlow
                )
            } else if (onClick != null) {
                Text(
                    text = "Tap for Studio Info",
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTheme.colors.accentGlow
                )
            }
        }
    }
}

@Composable
fun HairlineCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = StudioTheme.colors.cardFill,
    borderColor: Color = StudioTheme.colors.hairline,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val baseModifier = modifier
        .fillMaxWidth()
        .clip(shape)
        .background(backgroundColor)
        .border(1.dp, borderColor, shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Box(modifier = baseModifier) {
        content()
    }
}

@Composable
fun YoutubeFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (selected) {
        StudioTheme.colors.accentRed
    } else {
        StudioTheme.colors.chipFill
    }
    val contentColor = if (selected) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onBackground
    }
    val borderStroke = if (selected) {
        BorderStroke(1.dp, StudioTheme.colors.accentGlow)
    } else {
        BorderStroke(1.dp, StudioTheme.colors.hairline)
    }
    Surface(
        onClick = onClick,
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        contentColor = contentColor,
        border = borderStroke
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .then(
                if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun BookingStatusPill(status: BookingStatus, modifier: Modifier = Modifier) {
    val colors = StudioTheme.colors
    val (bg, fg) = when (status) {
        BookingStatus.INQUIRY -> colors.chipFill to colors.secondaryText
        BookingStatus.CONFIRMED -> colors.accentSoft to colors.accentRed
        BookingStatus.SHOOT_COMPLETED -> colors.warningSoft to colors.warning
        BookingStatus.EDITING -> colors.chipFill to MaterialTheme.colorScheme.onBackground
        BookingStatus.DELIVERED -> colors.successSoft to colors.success
    }
    StatusPill(
        text = status.chipLabel.uppercase(),
        containerColor = bg,
        contentColor = fg,
        modifier = modifier
    )
}

@Composable
fun NotificationBellButton(
    unreadCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag("notifications_bell_button")
        ) {
            Icon(
                imageVector = if (unreadCount > 0) Icons.Filled.Notifications else Icons.Outlined.NotificationsNone,
                contentDescription = "Notifications",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        if (unreadCount > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 6.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(StudioTheme.colors.accentRed),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(StudioTheme.colors.chipFill),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = StudioTheme.colors.secondaryText,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = StudioTheme.colors.secondaryText,
            textAlign = TextAlign.Center
        )
    }
}

object StudioDateUtils {
    private val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayDayFormat = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
    private val monthTitleFormat = SimpleDateFormat("MMMM yyyy", Locale.US)

    fun todayIso(): String = synchronized(isoFormat) {
        isoFormat.format(Date())
    }

    fun formatDisplayDate(isoDate: String): String {
        if (isoDate.length != 10) return isoDate
        return try {
            val parsed = synchronized(isoFormat) { isoFormat.parse(isoDate) }
            if (parsed != null) {
                synchronized(displayDayFormat) { displayDayFormat.format(parsed) }
            } else {
                isoDate
            }
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatMonthHeader(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return synchronized(monthTitleFormat) { monthTitleFormat.format(cal.time) }
    }

    fun utcMillisToIso(millis: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(millis))
    }

    private val timestampFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)

    fun formatTimestamp(timestamp: com.google.firebase.Timestamp?): String {
        val date = timestamp?.toDate() ?: return "Just now"
        return synchronized(timestampFormat) { timestampFormat.format(date) }
    }

    fun isoDate(year: Int, monthZeroBased: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day)
}

@Composable
fun MonthlyCalendarGrid(
    markedDates: Set<String>,
    selectedDate: String?,
    onSelectDate: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val today = remember { StudioDateUtils.todayIso() }
    val initialCal = remember { Calendar.getInstance() }
    var currentYear by remember { mutableStateOf(initialCal.get(Calendar.YEAR)) }
    var currentMonth by remember { mutableStateOf(initialCal.get(Calendar.MONTH)) }

    val daysInMonth = remember(currentYear, currentMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, currentYear)
            set(Calendar.MONTH, currentMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<Int?>()
        repeat(firstDayOfWeek) { cells.add(null) }
        for (d in 1..maxDay) cells.add(d)
        while (cells.size % 7 != 0) cells.add(null)
        cells
    }

    HairlineCard(
        modifier = modifier,
        backgroundColor = StudioTheme.colors.cardFill
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = {
                        if (currentMonth == 0) {
                            currentMonth = 11
                            currentYear -= 1
                        } else {
                            currentMonth -= 1
                        }
                    },
                    modifier = Modifier.testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month"
                    )
                }
                Text(
                    text = StudioDateUtils.formatMonthHeader(currentYear, currentMonth),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(
                    onClick = {
                        if (currentMonth == 11) {
                            currentMonth = 0
                            currentYear += 1
                        } else {
                            currentMonth += 1
                        }
                    },
                    modifier = Modifier.testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month"
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                listOf("S", "M", "T", "W", "T", "F", "S").forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = StudioTheme.colors.secondaryText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            daysInMonth.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        if (day == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        } else {
                            val iso = StudioDateUtils.isoDate(currentYear, currentMonth, day)
                            val isSelected = selectedDate == iso
                            val isToday = today == iso
                            val hasShoot = iso in markedDates

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isSelected -> StudioTheme.colors.accentRed
                                            isToday -> StudioTheme.colors.accentSoft
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable {
                                        onSelectDate(if (isSelected) null else iso)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = day.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> StudioTheme.colors.accentRed
                                            else -> MaterialTheme.colorScheme.onBackground
                                        }
                                    )
                                    if (hasShoot) {
                                        Box(
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (isSelected) Color.White else StudioTheme.colors.accentRed)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selectedDate != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Showing ${StudioDateUtils.formatDisplayDate(selectedDate)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioTheme.colors.secondaryText
                    )
                    TextButton(onClick = { onSelectDate(null) }) {
                        Text("Show all dates", color = StudioTheme.colors.accentRed)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudioDatePickerField(
    label: String,
    selectedIsoDate: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var openPicker by remember { mutableStateOf(false) }

    Surface(
        onClick = { openPicker = true },
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
        shape = RoundedCornerShape(10.dp),
        color = StudioTheme.colors.cardFill,
        border = BorderStroke(1.dp, StudioTheme.colors.hairline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = StudioTheme.colors.secondaryText
                )
                Text(
                    text = if (selectedIsoDate.isBlank()) "Select date" else StudioDateUtils.formatDisplayDate(selectedIsoDate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Icon(
                imageVector = Icons.Filled.CalendarMonth,
                contentDescription = "Pick date",
                tint = StudioTheme.colors.accentRed
            )
        }
    }

    if (openPicker) {
        val pickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { openPicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(StudioDateUtils.utcMillisToIso(millis))
                        }
                        openPicker = false
                    }
                ) {
                    Text("Select", color = StudioTheme.colors.accentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { openPicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<StudioNotification>,
    onMarkAllRead: () -> Unit,
    onMarkSingleRead: (String) -> Unit,
    onClearAll: () -> Unit,
    onDeleteSingle: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var hasBarPermission by remember {
        mutableStateOf(StudioNotificationHelper.hasNotificationPermission(context))
    }
    var triedRuntimePrompt by remember { mutableStateOf(false) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasBarPermission = granted || StudioNotificationHelper.hasNotificationPermission(context)
        triedRuntimePrompt = true
    }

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
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Studio Alerts",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close alerts")
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasBarPermission) {
                HairlineCard(
                    backgroundColor = StudioTheme.colors.accentSoft,
                    borderColor = StudioTheme.colors.accentGlow.copy(alpha = 0.55f),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = null,
                            tint = StudioTheme.colors.accentGlow,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Phone notification bar is off",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Allow alerts so staff changes & messages pop up on your phone status bar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioTheme.colors.secondaryText
                            )
                        }
                        Button(
                            onClick = {
                                if (!triedRuntimePrompt) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    runCatching {
                                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioTheme.colors.accentRed,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("enable_phone_alerts_button")
                        ) {
                            Text(
                                text = if (!triedRuntimePrompt) "Allow" else "Settings",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            if (notifications.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (notifications.any { it.unread() }) {
                        TextButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.testTag("mark_all_notifications_read")
                        ) {
                            Text("Mark all read", color = StudioTheme.colors.accentGlow)
                        }
                    }
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier.testTag("clear_all_notifications_button")
                    ) {
                        Icon(
                            Icons.Filled.DeleteSweep,
                            contentDescription = null,
                            tint = StudioTheme.colors.danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Clear All", color = StudioTheme.colors.danger)
                    }
                }
            }

            HorizontalDivider(color = StudioTheme.colors.hairline)

            if (notifications.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.NotificationsNone,
                    title = "You're all caught up",
                    subtitle = "Shift assignments, direct messages, payments, and onboarding requests will sync here live."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(notifications, key = { it.id }) { notif ->
                        HairlineCard(
                            backgroundColor = if (notif.unread()) {
                                StudioTheme.colors.accentSoft
                            } else {
                                StudioTheme.colors.cardFill
                            },
                            borderColor = if (notif.unread()) {
                                StudioTheme.colors.accentGlow.copy(alpha = 0.55f)
                            } else {
                                StudioTheme.colors.hairline
                            },
                            onClick = {
                                if (notif.unread()) onMarkSingleRead(notif.id)
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = if (notif.unread()) Icons.Filled.Notifications else Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (notif.unread()) StudioTheme.colors.accentGlow else StudioTheme.colors.success,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = notif.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    Text(
                                        text = notif.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = StudioTheme.colors.secondaryText
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteSingle(notif.id) },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("clear_notification_${notif.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Clear notification",
                                        tint = StudioTheme.colors.secondaryText,
                                        modifier = Modifier.size(16.dp)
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
