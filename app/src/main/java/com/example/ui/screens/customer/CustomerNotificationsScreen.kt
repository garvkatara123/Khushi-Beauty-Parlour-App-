package com.example.ui.screens.customer

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.model.NotificationItem
import com.example.domain.model.UserRole
import com.example.notifications.ParlourNotificationHelper
import com.example.notifications.UpcomingBookingReminder
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamAlt
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.ParlourViewModel

@Composable
fun NotificationBellButton(
    unreadCount: Int,
    onClick: () -> Unit,
    isDarkHeader: Boolean = true,
    showLabel: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (showLabel) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SoftPinkCreamCard.copy(alpha = 0.94f),
            border = BorderStroke(1.3.dp, RoseGoldBorder),
            shadowElevation = 4.dp,
            modifier = modifier.clickable(onClick = onClick)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Box {
                    Icon(
                        imageVector = if (unreadCount > 0) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                        contentDescription = "Notifications",
                        tint = HotPinkAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    if (unreadCount > 0) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFD32F2F))
                        ) {
                            Text(
                                text = if (unreadCount > 9) "9+" else "$unreadCount",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Alerts",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = HotPinkAccent
                )
            }
        }
    } else {
        Box(modifier = modifier) {
            IconButton(
                onClick = onClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (unreadCount > 0) Icons.Default.NotificationsActive else Icons.Default.Notifications,
                    contentDescription = "Notifications",
                    tint = if (isDarkHeader) Color.White else HotPinkAccent
                )
            }
            if (unreadCount > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFF1744))
                ) {
                    Text(
                        text = if (unreadCount > 9) "9+" else "$unreadCount",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerNotificationsScreen(
    viewModel: ParlourViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToBookings: () -> Unit,
    onNavigateToServices: () -> Unit,
    onNavigateToReview: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allNotifications by viewModel.notifications.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val customer by viewModel.currentCustomer.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()

    var selectedFilter by remember { mutableStateOf("All") }
    var hasNotifPermission by remember {
        mutableStateOf(ParlourNotificationHelper.hasNotificationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        Toast.makeText(
            context,
            if (granted) "Phone notifications enabled! You'll get offer & 1-day/2-hr reminders."
            else "In-app alerts remain active. You can enable phone alerts anytime in Settings.",
            Toast.LENGTH_SHORT
        ).show()
    }

    val customerNotifications = remember(allNotifications) {
        allNotifications.filter {
            it.audience.equals("ALL", ignoreCase = true) ||
                it.audience.equals("CUSTOMER", ignoreCase = true)
        }
    }

    val filteredNotifications = remember(customerNotifications, selectedFilter) {
        when (selectedFilter) {
            "Offers" -> customerNotifications.filter { it.type.equals("OFFER", true) || it.type.equals("PROMO", true) }
            "Bookings" -> customerNotifications.filter { it.type.equals("BOOKING", true) }
            "Reviews" -> customerNotifications.filter { it.type.equals("REVIEW_REQUEST", true) || it.type.equals("REVIEW", true) }
            "Reminders" -> customerNotifications.filter { it.type.equals("REMINDER", true) || it.reminderTag.isNotBlank() }
            else -> customerNotifications
        }
    }

    val upcomingReminders = remember(bookings) {
        ParlourNotificationHelper.computeUpcomingReminders(bookings)
    }

    val unreadCount = customerNotifications.count { !it.isRead }

    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = CircleShape,
                        color = SoftPinkCreamCard.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, RoseGoldBorder),
                        modifier = Modifier.size(44.dp)
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("notifications_back_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = HotPinkAccent)
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Notifications & Reminders",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF23191E)
                        )
                        Text(
                            text = if (unreadCount > 0) "$unreadCount unread • 1-day & 2-hr auto-alerts" else "All caught up • Auto reminders active",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HotPinkAccent
                        )
                    }
                }
                if (unreadCount > 0) {
                    TextButton(
                        onClick = { viewModel.markAllNotificationsAsRead() },
                        modifier = Modifier.testTag("notifications_mark_all_read")
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Read All", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HotPinkAccent)
                    }
                }
            }

            // Filter Pills
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(listOf("All", "Offers", "Bookings", "Reviews", "Reminders")) { tab ->
                    val selected = selectedFilter == tab
                    FilterChip(
                        selected = selected,
                        onClick = { selectedFilter = tab },
                        label = { Text(tab, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HotPinkAccent,
                            selectedLabelColor = Color.White,
                            containerColor = SoftPinkCreamCard
                        ),
                        modifier = Modifier.testTag("notif_filter_${tab.lowercase()}")
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                // Android 13+ Phone Notification Permission Banner
                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                            border = BorderStroke(1.2.dp, Color(0xFFFFB74D)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = Color(0xFFE65100),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Enable Instant Phone Reminders",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF4E2600)
                                    )
                                    Text(
                                        text = "Get 1-day & 2-hour booking alerts + new offer notifications on your phone.",
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF6D4C41)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    colors = ButtonDefaults.buttonColors(containerColor = HotPinkAccent),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("enable_phone_notifs_button")
                                ) {
                                    Text("Allow", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Upcoming 1-Day & 2-Hour Appointment Reminders
                if (upcomingReminders.isNotEmpty() && (selectedFilter == "All" || selectedFilter == "Reminders" || selectedFilter == "Bookings")) {
                    item {
                        Text(
                            text = "Upcoming Appointment Reminders (${upcomingReminders.size})",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF23191E)
                        )
                    }
                    itemsIndexed(upcomingReminders, key = { idx, item -> "rem_${item.booking.id}_$idx" }) { _, reminder ->
                        UpcomingReminderCard(
                            reminder = reminder,
                            whatsappButtonLabel = "Save Reminder on WhatsApp",
                            onWhatsAppClick = {
                                val targetPhone = customer?.phone?.takeIf { it.filter { c -> c.isDigit() }.length >= 10 }
                                    ?: reminder.booking.customerPhone.takeIf { it.filter { c -> c.isDigit() }.length >= 10 }
                                    ?: parlourSettings.whatsappNumber
                                val msg = ParlourNotificationHelper.buildCustomerWhatsAppReminderMessage(
                                    booking = reminder.booking,
                                    parlourName = parlourSettings.parlourName
                                )
                                ParlourNotificationHelper.openWhatsAppMessage(context, targetPhone, msg)
                            },
                            onCardClick = onNavigateToBookings
                        )
                    }
                }

                // Notifications Feed Header
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Recent Alerts (${filteredNotifications.size})",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF23191E)
                        )
                        Text(
                            text = "Offers • Bookings • Updates",
                            fontSize = 11.sp,
                            color = Color(0xFF7A6D72)
                        )
                    }
                }

                if (filteredNotifications.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard),
                            border = BorderStroke(1.dp, RoseGoldBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = null,
                                    tint = HotPinkAccent.copy(alpha = 0.6f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No notifications in this filter yet",
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF23191E)
                                )
                                Text(
                                    text = "Offers and booking alerts will show here automatically.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF7A6D72)
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(filteredNotifications, key = { idx, item -> "notif_${item.id}_$idx" }) { _, notif ->
                        NotificationFeedCard(
                            notif = notif,
                            showWhatsAppCustomerButton = false,
                            onMarkRead = { viewModel.markNotificationAsRead(notif.id) },
                            onActionClick = {
                                viewModel.markNotificationAsRead(notif.id)
                                when {
                                    notif.type.equals("REVIEW_REQUEST", true) && notif.bookingId > 0L -> {
                                        onNavigateToReview(notif.bookingId)
                                    }
                                    notif.type.equals("OFFER", true) || notif.type.equals("PROMO", true) -> {
                                        onNavigateToServices()
                                    }
                                    notif.type.equals("BOOKING", true) -> {
                                        onNavigateToBookings()
                                    }
                                }
                            },
                            onWhatsAppClick = {}
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared Notification & Customer WhatsApp Reminder Center for Staff, Admin (Mummy) & Super Admin.
 */
@Composable
fun RoleNotificationsDialog(
    viewModel: ParlourViewModel,
    role: UserRole,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val allNotifications by viewModel.notifications.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val currentStaff by viewModel.currentStaff.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()

    val roleNotifications = remember(allNotifications, role) {
        viewModel.getNotificationsForRole(role)
    }
    val scopedBookingsForRole = remember(bookings, role, currentStaff?.id, currentStaff?.fullName) {
        if (role == UserRole.STAFF) {
            val st = currentStaff
            if (st == null) emptyList()
            else bookings.filter { b ->
                (b.staffId > 0L && b.staffId == st.id) ||
                    (st.fullName.isNotBlank() && b.staffName.equals(st.fullName, ignoreCase = true))
            }
        } else {
            bookings
        }
    }
    val upcomingReminders = remember(scopedBookingsForRole) {
        ParlourNotificationHelper.computeUpcomingReminders(scopedBookingsForRole)
    }
    val roleLabel = when (role) {
        UserRole.STAFF -> "Staff Alerts & Service Reminders"
        UserRole.SALON_OWNER -> "Admin Notifications & Reminders"
        UserRole.ADMIN -> "Super Admin Notification Center"
        UserRole.CUSTOMER -> "Notifications"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFFFFF8FA),
            border = BorderStroke(1.2.dp, RoseGoldBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 28.dp)
                .heightIn(max = 680.dp)
                .testTag("role_notifications_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RosePrimary)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = roleLabel,
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${roleNotifications.count { !it.isRead }} unread • ${upcomingReminders.size} upcoming reminders",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 11.5.sp
                        )
                    }
                    TextButton(onClick = { viewModel.markAllNotificationsAsRead() }) {
                        Text("Read All", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (upcomingReminders.isNotEmpty()) {
                        item {
                            Text(
                                text = "Upcoming Appointments — Send 1-Day / 2-Hr WhatsApp Reminder",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF23191E)
                            )
                        }
                        itemsIndexed(upcomingReminders, key = { idx, item -> "role_rem_${item.booking.id}_$idx" }) { _, reminder ->
                            UpcomingReminderCard(
                                reminder = reminder,
                                whatsappButtonLabel = "WhatsApp Customer Reminder",
                                onWhatsAppClick = {
                                    val msg = ParlourNotificationHelper.buildCustomerWhatsAppReminderMessage(
                                        booking = reminder.booking,
                                        parlourName = parlourSettings.parlourName
                                    )
                                    ParlourNotificationHelper.openWhatsAppMessage(
                                        context = context,
                                        rawPhone = reminder.booking.customerPhone,
                                        message = msg
                                    )
                                },
                                onCardClick = {}
                            )
                        }
                    }

                    item {
                        Text(
                            text = "All Activity Alerts (${roleNotifications.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF23191E)
                        )
                    }

                    if (roleNotifications.isEmpty()) {
                        item {
                            Text(
                                text = "No alerts yet. Bookings, cancellations, new customers, and offers will appear here.",
                                fontSize = 12.5.sp,
                                color = Color(0xFF7A6D72),
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    } else {
                        itemsIndexed(roleNotifications, key = { idx, item -> "role_notif_${item.id}_$idx" }) { _, notif ->
                            NotificationFeedCard(
                                notif = notif,
                                showWhatsAppCustomerButton = notif.customerPhone.filter { it.isDigit() }.length >= 10,
                                onMarkRead = { viewModel.markNotificationAsRead(notif.id) },
                                onActionClick = { viewModel.markNotificationAsRead(notif.id) },
                                onWhatsAppClick = {
                                    val msg = "Namaste from ${parlourSettings.parlourName}! Update: ${notif.title} — ${notif.message}"
                                    ParlourNotificationHelper.openWhatsAppMessage(context, notif.customerPhone, msg)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingReminderCard(
    reminder: UpcomingBookingReminder,
    whatsappButtonLabel: String,
    onWhatsAppClick: () -> Unit,
    onCardClick: () -> Unit
) {
    val accentBg = if (reminder.isUrgentTwoHourWindow) Color(0xFFFFEBEE) else Color(0xFFE8F5E9)
    val accentBorder = if (reminder.isUrgentTwoHourWindow) Color(0xFFE53935) else Color(0xFF43A047)
    val accentText = if (reminder.isUrgentTwoHourWindow) Color(0xFFC62828) else Color(0xFF1B5E20)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.2.dp, accentBorder.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accentBg
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Alarm, contentDescription = null, tint = accentText, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = reminder.reminderLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = accentText
                        )
                    }
                }
                Text(
                    text = reminder.countdownLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentText
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${reminder.booking.serviceName} (${reminder.booking.bookingRef})",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF23191E)
            )
            Text(
                text = "${reminder.booking.customerName} • ${reminder.booking.date} at ${reminder.booking.timeSlot} • Stylist: ${reminder.booking.staffName}",
                fontSize = 12.sp,
                color = Color(0xFF6B5D62)
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onWhatsAppClick,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF25D366)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xFFE8F8EE),
                    contentColor = Color(0xFF1B5E20)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 40.dp)
            ) {
                Icon(Icons.Default.Chat, contentDescription = null, tint = Color(0xFF1B5E20), modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(whatsappButtonLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun NotificationFeedCard(
    notif: NotificationItem,
    showWhatsAppCustomerButton: Boolean,
    onMarkRead: () -> Unit,
    onActionClick: () -> Unit,
    onWhatsAppClick: () -> Unit
) {
    val icon = when (notif.type.uppercase()) {
        "OFFER", "PROMO" -> Icons.Default.LocalOffer
        "BOOKING" -> Icons.Default.CalendarMonth
        "REMINDER" -> Icons.Default.Alarm
        "GALLERY" -> Icons.Default.PhotoLibrary
        "REVIEW_REQUEST", "REVIEW" -> Icons.Default.Star
        else -> Icons.Default.Notifications
    }
    val badgeColor = when (notif.type.uppercase()) {
        "OFFER", "PROMO" -> Color(0xFF2E7D32)
        "BOOKING" -> HotPinkAccent
        "REMINDER" -> Color(0xFFE65100)
        "REVIEW_REQUEST", "REVIEW" -> Color(0xFFF57F17)
        else -> RosePrimary
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notif.isRead) SoftPinkCreamCard.copy(alpha = 0.85f) else Color.White
        ),
        border = BorderStroke(
            width = if (notif.isRead) 0.9.dp else 1.4.dp,
            color = if (notif.isRead) RoseGoldBorder.copy(alpha = 0.55f) else HotPinkAccent.copy(alpha = 0.7f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onActionClick)
    ) {
        Column(modifier = Modifier.padding(13.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(badgeColor.copy(alpha = 0.14f))
                ) {
                    Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = notif.title,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E1A1D),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (!notif.isRead) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(HotPinkAccent)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = notif.message,
                        fontSize = 12.sp,
                        color = Color(0xFF5A4E53),
                        lineHeight = 16.5.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = notif.timestamp,
                                fontSize = 10.5.sp,
                                color = Color(0xFF8C7D82)
                            )
                            if (notif.reminderTag.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SoftPinkCreamAlt
                                ) {
                                    Text(
                                        text = notif.reminderTag,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = HotPinkAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (!notif.isRead) {
                            Text(
                                text = "Mark Read",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = HotPinkAccent,
                                modifier = Modifier.clickable(onClick = onMarkRead)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Read",
                                tint = Color(0xFF4CAF50),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            if (showWhatsAppCustomerButton) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onWhatsAppClick,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFF25D366)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color(0xFFE8F8EE),
                        contentColor = Color(0xFF1B5E20)
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Chat, contentDescription = null, tint = Color(0xFF1B5E20), modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp Customer (${notif.customerPhone})", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
