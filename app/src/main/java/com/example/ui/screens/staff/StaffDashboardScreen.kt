package com.example.ui.screens.staff

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.ServiceItem
import com.example.domain.model.UserRole
import com.example.domain.model.parseBookingNotesMetadata
import com.example.ui.components.CloudSyncBanner
import com.example.ui.components.RoleProfileDialog
import com.example.ui.components.resolveServiceImageRes
import com.example.ui.screens.customer.NotificationBellButton
import com.example.ui.screens.customer.RoleNotificationsDialog
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SlotAvailableGreen
import com.example.ui.theme.WebsiteCreamBg
import com.example.ui.viewmodel.ParlourViewModel

/**
 * View 2: Staff Panel
 * Power: Apni Appointments dekhna + Start Service / Mark Completed + Duty Clock In/Out
 * + Pinch-to-Zoom Mehndi Pattern viewer for Mehndi bookings.
 */
@Composable
fun StaffDashboardScreen(
    viewModel: ParlourViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentStaff by viewModel.currentStaff.collectAsState()
    val staffList by viewModel.staffList.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val reviews by viewModel.reviews.collectAsState()
    val services by viewModel.services.collectAsState()
    val clockTimestamp by viewModel.staffClockTimestamp.collectAsState()
    val allNotifications by viewModel.notifications.collectAsState()
    val cloudEmail by viewModel.cloudUserEmail.collectAsState()

    val staff = currentStaff ?: staffList.firstOrNull()
    val todayDateKey = remember { currentStaffTodayKey() }
    var selectedTab by remember { mutableStateOf("Today") } // Today | Active | Completed | Reviews
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var zoomedMehndiPattern by remember { mutableStateOf<Pair<String, Int>?>(null) }

    val staffUnreadCount = remember(allNotifications) {
        viewModel.getNotificationsForRole(UserRole.STAFF).count { !it.isRead }
    }

    // Strictly show ONLY appointments assigned to this logged-in staff member (never total parlour bookings)
    val scopedBookings = remember(bookings, staff?.id, staff?.fullName) {
        if (staff == null) emptyList()
        else bookings.filter { b ->
            (b.staffId > 0L && b.staffId == staff.id) ||
                (staff.fullName.isNotBlank() && b.staffName.equals(staff.fullName, ignoreCase = true))
        }
    }
    val todayBookings = remember(scopedBookings, todayDateKey) {
        filterStaffTodayBookings(scopedBookings, todayDateKey)
    }
    val activeBookings = remember(scopedBookings) {
        filterStaffActiveUpcomingBookings(scopedBookings)
    }
    val completedBookings = remember(scopedBookings) {
        filterStaffCompletedBookings(scopedBookings)
    }
    val staffReviews = remember(reviews, scopedBookings, staff?.fullName) {
        filterStaffReviews(
            allReviews = reviews,
            staffBookings = scopedBookings,
            staffFullName = staff?.fullName.orEmpty()
        )
    }
    val displayedList = when (selectedTab) {
        "Today" -> todayBookings
        "Active" -> activeBookings
        "Completed" -> completedBookings
        else -> emptyList()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WebsiteCreamBg)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Staff Header Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(listOf(Color(0xFF880E4F), RosePrimary))
                )
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = (staff?.fullName ?: "S").take(1).uppercase(),
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = staff?.fullName ?: "Parlour Staff",
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Staff Panel • ${staff?.specialization ?: "Stylist"}",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NotificationBellButton(
                            unreadCount = staffUnreadCount,
                            onClick = { showNotificationsDialog = true },
                            isDarkHeader = true,
                            showLabel = false,
                            modifier = Modifier.testTag("staff_notifications_button")
                        )
                        IconButton(
                            onClick = { showProfileDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("staff_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Staff Profile",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                // Duty Clock In / Out Bar
                if (staff != null) {
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Column {
                                Text(
                                    text = if (staff.isAvailable) "On Duty (Clocked In)" else "Off Duty (Clocked Out)",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp
                                )
                                if (!clockTimestamp.isNullOrBlank()) {
                                    Text(
                                        text = "Updated at $clockTimestamp",
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Switch(
                                checked = staff.isAvailable,
                                onCheckedChange = { viewModel.toggleStaffClockIn(staff.id) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = SlotAvailableGreen
                                ),
                                modifier = Modifier.testTag("staff_duty_switch")
                            )
                        }
                    }
                }
            }
        }

        CloudSyncBanner(
            viewModel = viewModel,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)
        )

        // Header label clarifying strict personal appointment scope
        Text(
            text = "My Assigned Appointments (${scopedBookings.size})",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF3E3438),
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                .testTag("staff_my_appointments_header")
        )

        // 4 Clean Scrollable Tabs: Today | Active (Upcoming) | Completed | Reviews
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = selectedTab == "Today",
                    onClick = { selectedTab = "Today" },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Today,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            "Today (${todayBookings.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RosePrimary,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                        containerColor = Color.White
                    ),
                    modifier = Modifier.testTag("staff_tab_today")
                )
            }
            item {
                FilterChip(
                    selected = selectedTab == "Active",
                    onClick = { selectedTab = "Active" },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            "Active (${activeBookings.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RosePrimary,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                        containerColor = Color.White
                    ),
                    modifier = Modifier.testTag("staff_tab_active")
                )
            }
            item {
                FilterChip(
                    selected = selectedTab == "Completed",
                    onClick = { selectedTab = "Completed" },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            "Completed (${completedBookings.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RosePrimary,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                        containerColor = Color.White
                    ),
                    modifier = Modifier.testTag("staff_tab_completed")
                )
            }
            item {
                FilterChip(
                    selected = selectedTab == "Reviews",
                    onClick = { selectedTab = "Reviews" },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.RateReview,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            "Reviews (${staffReviews.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RosePrimary,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                        containerColor = Color.White
                    ),
                    modifier = Modifier.testTag("staff_tab_reviews")
                )
            }
        }

        if (selectedTab == "Reviews") {
            StaffReviewsTabContent(
                reviews = staffReviews,
                staffName = staff?.fullName ?: "You",
                modifier = Modifier.weight(1f)
            )
        } else if (displayedList.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(RoseContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Spa,
                            contentDescription = null,
                            tint = RosePrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = when (selectedTab) {
                            "Today" -> "No Bookings Scheduled for Today"
                            "Active" -> "No Upcoming Active Bookings"
                            else -> "No Completed Services Yet"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (selectedTab == "Today" && activeBookings.isNotEmpty()) {
                            "You have ${activeBookings.size} upcoming booking${if (activeBookings.size == 1) "" else "s"} in the Active tab."
                        } else {
                            "New appointments assigned to you will appear here live."
                        },
                        fontSize = 12.5.sp,
                        color = Color(0xFF7A6D72)
                    )
                    if (selectedTab == "Today" && activeBookings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { selectedTab = "Active" },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RosePrimary)
                        ) {
                            Text("View Upcoming Active (${activeBookings.size})", color = RosePrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(displayedList, key = { idx, booking -> "staff_bk_${booking.id}_$idx" }) { _, booking ->
                    StaffAppointmentCard(
                        booking = booking,
                        services = services,
                        onStartService = {
                            viewModel.updateAppointmentStatus(booking.id, BookingStatus.IN_PROGRESS)
                            Toast.makeText(context, "Started ${booking.serviceName}", Toast.LENGTH_SHORT).show()
                        },
                        onCompleteService = {
                            viewModel.updateAppointmentStatus(booking.id, BookingStatus.COMPLETED)
                            Toast.makeText(context, "Completed ${booking.serviceName}", Toast.LENGTH_SHORT).show()
                        },
                        onCallCustomer = {
                            if (!shouldHideCustomerPhoneForStaff(booking.status)) {
                                val dial = booking.customerPhone.replace(" ", "")
                                if (dial.isNotBlank()) {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dial")))
                                    }
                                }
                            }
                        },
                        onZoomMehndiPattern = { title, imageRes ->
                            zoomedMehndiPattern = title to imageRes
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showNotificationsDialog) {
        RoleNotificationsDialog(
            viewModel = viewModel,
            role = UserRole.STAFF,
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showProfileDialog) {
        RoleProfileDialog(
            viewModel = viewModel,
            role = UserRole.STAFF,
            displayName = staff?.fullName ?: "Parlour Staff",
            phoneNumber = staff?.phone.orEmpty(),
            emailAddress = staff?.email?.takeIf { it.isNotBlank() } ?: cloudEmail.orEmpty(),
            subtitle = staff?.specialization ?: "Stylist",
            logoutTestTag = "staff_logout_button",
            onDismiss = { showProfileDialog = false },
            onLogout = {
                viewModel.logout()
                onLogout()
            }
        )
    }

    zoomedMehndiPattern?.let { (patternTitle, imageRes) ->
        ZoomableMehndiPatternDialog(
            patternTitle = patternTitle,
            imageRes = imageRes,
            onDismiss = { zoomedMehndiPattern = null }
        )
    }
}

@Composable
private fun StaffAppointmentCard(
    booking: Booking,
    services: List<ServiceItem>,
    onStartService: () -> Unit,
    onCompleteService: () -> Unit,
    onCallCustomer: () -> Unit,
    onZoomMehndiPattern: (patternTitle: String, imageRes: Int) -> Unit
) {
    val statusColor = when (booking.status) {
        BookingStatus.PENDING -> Color(0xFFEF6C00)
        BookingStatus.CONFIRMED -> Color(0xFF2E7D32)
        BookingStatus.IN_PROGRESS -> Color(0xFF1565C0)
        BookingStatus.COMPLETED -> Color(0xFF6A1B9A)
        BookingStatus.CANCELLED -> Color(0xFFC62828)
    }

    val staffParsedNotes = remember(booking.notes) { parseBookingNotesMetadata(booking.notes) }
    val isMehndiBooking = remember(booking.serviceName, staffParsedNotes.mehndiPatternName) {
        booking.serviceName.contains("mehndi", ignoreCase = true) ||
            booking.serviceName.contains("mehendi", ignoreCase = true) ||
            staffParsedNotes.mehndiPatternName.isNotBlank()
    }
    val matchedMehndiService = remember(booking.serviceId, booking.serviceName, staffParsedNotes.mehndiPatternName, services) {
        if (!isMehndiBooking) null
        else {
            val patternName = staffParsedNotes.mehndiPatternName
            services.firstOrNull { patternName.isNotBlank() && it.name.equals(patternName, ignoreCase = true) }
                ?: services.firstOrNull { it.id == booking.serviceId && it.category.equals("Mehndi", ignoreCase = true) }
                ?: services.firstOrNull {
                    it.category.equals("Mehndi", ignoreCase = true) &&
                        booking.serviceName.contains(it.name, ignoreCase = true)
                }
                ?: services.firstOrNull { it.category.equals("Mehndi", ignoreCase = true) }
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFF2DCE2)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_booking_card_${booking.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val hideCustomerContact = shouldHideCustomerPhoneForStaff(booking.status)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = booking.customerName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    if (hideCustomerContact) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.testTag("staff_phone_hidden_${booking.id}")
                        ) {
                            Text(
                                text = "#${booking.bookingRef} • ",
                                fontSize = 12.sp,
                                color = Color(0xFF7A6D72)
                            )
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Contact hidden",
                                tint = Color(0xFF8E7B82),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Number hidden after completion",
                                fontSize = 11.5.sp,
                                color = Color(0xFF8E7B82),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else {
                        Text(
                            text = "#${booking.bookingRef} • ${booking.customerPhone}",
                            fontSize = 12.sp,
                            color = Color(0xFF7A6D72)
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!hideCustomerContact) {
                        IconButton(
                            onClick = onCallCustomer,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("staff_call_customer_${booking.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Call,
                                contentDescription = "Call Customer",
                                tint = RosePrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = statusColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = booking.status.name.replace("_", " "),
                            color = statusColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFF3E6EA))

            Text(
                text = booking.serviceName,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = RosePrimary
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = Color(0xFF7A6D72),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = booking.date, fontSize = 12.5.sp, color = Color(0xFF5A5255))
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = Color(0xFF7A6D72),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = booking.timeSlot, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E1A1D))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (staffParsedNotes.hasOfferDiscount && staffParsedNotes.originalAmount > booking.amount.toInt()) {
                        Text(
                            text = "₹${staffParsedNotes.originalAmount}",
                            fontSize = 12.sp,
                            color = Color(0xFF8E8085),
                            textDecoration = TextDecoration.LineThrough
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = "₹${booking.amount.toInt()}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (staffParsedNotes.hasOfferDiscount) Color(0xFF2E7D32) else Color(0xFF1E1A1D)
                    )
                }
            }

            // Zoomable Mehndi Pattern Card for Staff
            if (isMehndiBooking) {
                val patternRes = matchedMehndiService?.let { resolveServiceImageRes(it) } ?: R.drawable.img_cat_mehndi
                val patternTitle = staffParsedNotes.mehndiPatternName
                    .ifBlank { matchedMehndiService?.name ?: booking.serviceName }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFFFF5F8),
                    border = BorderStroke(1.dp, RosePrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onZoomMehndiPattern(patternTitle, patternRes) }
                            .padding(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = patternRes),
                            contentDescription = "Mehndi Pattern $patternTitle",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Selected Mehndi Pattern",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = RosePrimary
                            )
                            Text(
                                text = patternTitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1E1A1D),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Pinch & zoom design details",
                                fontSize = 11.sp,
                                color = Color(0xFF7A6D72)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { onZoomMehndiPattern(patternTitle, patternRes) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .testTag("staff_zoom_mehndi_${booking.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomIn,
                                contentDescription = "Zoom Mehndi Pattern",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Zoom", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (staffParsedNotes.hasOfferDiscount) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFE8F5E9),
                    border = BorderStroke(1.dp, Color(0xFF81C784)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = "Offer Applied",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Offer: ${staffParsedNotes.offerCodeAndTitle} • Discount ₹${staffParsedNotes.discountAmount}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B5E20)
                        )
                    }
                }
            }
            if (staffParsedNotes.mehndiAddress.isNotBlank()) {
                Text(
                    text = "Mehndi Address: ${staffParsedNotes.mehndiAddress}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RosePrimary
                )
            }
            if (staffParsedNotes.customerNotes.isNotBlank()) {
                Text(
                    text = "Note: ${staffParsedNotes.customerNotes}",
                    fontSize = 12.sp,
                    color = Color(0xFF6B6366)
                )
            }

            // Action Buttons: Start Service -> Mark Completed
            when (booking.status) {
                BookingStatus.PENDING, BookingStatus.CONFIRMED -> {
                    Button(
                        onClick = onStartService,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("staff_start_button_${booking.id}")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Start Service", fontWeight = FontWeight.Bold)
                    }
                }
                BookingStatus.IN_PROGRESS -> {
                    Button(
                        onClick = onCompleteService,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SlotAvailableGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("staff_complete_button_${booking.id}")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Mark Completed", fontWeight = FontWeight.Bold)
                    }
                }
                else -> Unit
            }
        }
    }
}

/**
 * Interactive fullscreen Pinch-to-Zoom & Pan dialog for Staff to inspect booked Mehndi patterns clearly.
 */
@Composable
fun ZoomableMehndiPatternDialog(
    patternTitle: String,
    imageRes: Int,
    onDismiss: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF5120D10))
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("zoomable_mehndi_dialog")
        ) {
            // Interactive Zoom & Pan Canvas
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 72.dp, horizontal = 12.dp)
                    .onSizeChanged { containerSize = it }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 5f)
                            scale = newScale
                            if (newScale <= 1f) {
                                offset = Offset.Zero
                            } else {
                                val maxX = (containerSize.width * (newScale - 1f)) / 2f
                                val maxY = (containerSize.height * (newScale - 1f)) / 2f
                                offset = Offset(
                                    x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                                    y = (offset.y + pan.y).coerceIn(-maxY, maxY)
                                )
                            }
                        }
                    }
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = "Zoomable Mehndi Pattern $patternTitle",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                )
            }

            // Top Header with Pattern Name & Close Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color(0xAA000000))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = patternTitle,
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pinch with two fingers or use buttons below • ${(scale * 100).toInt()}%",
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 11.5.sp
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("zoom_mehndi_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Zoom View",
                        tint = Color.White
                    )
                }
            }

            // Bottom Zoom Controls (-, Reset 1x, +)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val next = (scale - 0.5f).coerceAtLeast(1f)
                        scale = next
                        if (next <= 1f) offset = Offset.Zero
                    },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Icon(Icons.Default.ZoomOut, contentDescription = "Zoom Out", tint = Color.White, modifier = Modifier.size(18.dp))
                }

                Button(
                    onClick = {
                        scale = 1f
                        offset = Offset.Zero
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text(
                        "Reset (${String.format(java.util.Locale.US, "%.1fx", scale)})",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        scale = (scale + 0.5f).coerceAtMost(5f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("zoom_mehndi_in_button")
                ) {
                    Icon(Icons.Default.ZoomIn, contentDescription = "Zoom In", tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Zoom In", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
