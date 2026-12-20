package com.example.ui.screens.salon

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Booking
import com.example.domain.model.parseBookingNotesMetadata
import com.example.domain.model.BookingStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import com.example.domain.model.ServiceItem
import com.example.domain.model.StaffMember
import com.example.domain.model.UserRole
import com.example.ui.components.CloudSyncBanner
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.components.RoleProfileDialog
import com.example.ui.screens.admin.AdminSettingsTab
import com.example.ui.screens.admin.BusinessGalleryManagementTab
import com.example.ui.screens.admin.ManageServicesAndPricingTab
import com.example.ui.screens.admin.ManageStaffAndServicesTab
import com.example.ui.screens.admin.TotalCustomersDirectoryTab
import com.example.ui.screens.customer.NotificationBellButton
import com.example.ui.screens.customer.RoleNotificationsDialog
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SlotAvailableGreen
import com.example.ui.viewmodel.ParlourViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminPortalTab(val label: String, val icon: ImageVector) {
    DAILY("Daily Desk", Icons.Default.Storefront),
    CUSTOMERS("Customers", Icons.Default.People),
    GALLERY("Business Gallery", Icons.Default.PhotoLibrary),
    SERVICES("Services & Price", Icons.Default.Spa),
    STAFF("Staff & Services", Icons.Default.Group),
    SETTINGS("Settings", Icons.Default.Settings)
}

/**
 * View 3: Admin (Mummy)
 * Power: Roz ka kaam (Bookings, Walk-in, Payment, Aaj Ki Kamai)
 *        + Full Edit Power for Services, ₹ Prices, New Staff & Staff Services/Prices.
 */
@Composable
fun SalonOwnerPortalScreen(
    viewModel: ParlourViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val parlourSettings by viewModel.parlourSettings.collectAsState()
    val allNotifications by viewModel.notifications.collectAsState()
    val cloudEmail by viewModel.cloudUserEmail.collectAsState()
    var activeTab by remember { mutableStateOf(AdminPortalTab.DAILY) }
    var showWalkInDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    val actorName = parlourSettings.simpleAdminName.ifBlank { "Admin" }
    val adminUnreadCount = remember(allNotifications) {
        viewModel.getNotificationsForRole(UserRole.SALON_OWNER).count { !it.isRead }
    }

    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Admin Top Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(Color(0xFF880E4F), RosePrimary)))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = actorName,
                            color = Color.White,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Bookings, Walk-in, Kamai • Edit Services, Prices & Staff",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NotificationBellButton(
                            unreadCount = adminUnreadCount,
                            onClick = { showNotificationsDialog = true },
                            isDarkHeader = true,
                            showLabel = false,
                            modifier = Modifier.testTag("admin_notifications_button")
                        )
                        IconButton(
                            onClick = { showProfileDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("admin_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Admin Profile",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            if (!parlourSettings.isSimpleAdminEnabled) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFFFCDD2))
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = "Admin Access Paused",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC62828)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Super Admin ne abhi Admin access band kiya hai.",
                                fontSize = 13.sp,
                                color = Color(0xFF5A5255)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    viewModel.logout()
                                    onLogout()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                            ) {
                                Text("Back to Login")
                            }
                        }
                    }
                }
                return@Column
            }

            CloudSyncBanner(
                viewModel = viewModel,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )

            // 3-Tab Strip giving Admin full editing power over Services, Prices & Staff
            Surface(
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(AdminPortalTab.entries) { tab ->
                        val selected = activeTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { activeTab = tab },
                            leadingIcon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(tab.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RosePrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = Color(0xFFFAF5F7)
                            ),
                            modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            // Active Tab Content
            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    AdminPortalTab.DAILY -> DailyOperationsDeskContent(
                        viewModel = viewModel,
                        actorRole = actorName,
                        allowCancelBooking = parlourSettings.allowAdminCancelBooking,
                        allowCollectPayment = parlourSettings.allowAdminCollectPayment,
                        onOpenWalkInDialog = { showWalkInDialog = true },
                        onOpenTotalCustomers = { activeTab = AdminPortalTab.CUSTOMERS }
                    )
                    AdminPortalTab.CUSTOMERS -> TotalCustomersDirectoryTab(
                        viewModel = viewModel,
                        actorRole = actorName,
                        onOpenWalkIn = { showWalkInDialog = true }
                    )
                    AdminPortalTab.GALLERY -> BusinessGalleryManagementTab(
                        viewModel = viewModel,
                        actorRole = actorName,
                        showBusinessAboutSection = false,
                        showGoogleBusinessCard = false
                    )
                    AdminPortalTab.SERVICES -> ManageServicesAndPricingTab(
                        viewModel = viewModel,
                        actorRole = actorName
                    )
                    AdminPortalTab.STAFF -> ManageStaffAndServicesTab(
                        viewModel = viewModel,
                        actorRole = actorName
                    )
                    AdminPortalTab.SETTINGS -> AdminSettingsTab(
                        viewModel = viewModel,
                        actorRole = actorName,
                        isSuperAdmin = false,
                        onNavigateToStaff = { activeTab = AdminPortalTab.STAFF },
                        onNavigateToServices = { activeTab = AdminPortalTab.SERVICES }
                    )
                }
            }
        }
    }

    if (showWalkInDialog) {
        WalkInBookingDialog(
            viewModel = viewModel,
            actorRole = actorName,
            onDismiss = { showWalkInDialog = false }
        )
    }

    if (showNotificationsDialog) {
        RoleNotificationsDialog(
            viewModel = viewModel,
            role = UserRole.SALON_OWNER,
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showProfileDialog) {
        RoleProfileDialog(
            viewModel = viewModel,
            role = UserRole.SALON_OWNER,
            displayName = actorName,
            phoneNumber = parlourSettings.whatsappNumber,
            emailAddress = cloudEmail.orEmpty()
                .ifBlank { parlourSettings.googleBusinessEmail }
                .ifBlank { parlourSettings.adminEmails.firstOrNull().orEmpty() },
            subtitle = parlourSettings.parlourName,
            logoutTestTag = "simple_admin_logout_button",
            onDismiss = { showProfileDialog = false },
            onLogout = {
                viewModel.logout()
                onLogout()
            }
        )
    }
}

internal val ADMIN_DESK_BOOKING_FILTERS = listOf("Today", "Today Completed", "Pending", "Completed")

internal fun effectiveBookingCompletedDate(booking: Booking): String {
    return booking.completedDate.trim().ifBlank { booking.date.trim() }
}

/**
 * Shared booking filter logic for BOTH Admin and Super Admin Daily Desk:
 * - "Today": Today's active bookings (PENDING, CONFIRMED, IN_PROGRESS)
 * - "Today Completed": Bookings completed today (automatically moves to "Completed" the next day)
 * - "Pending": All active/upcoming pending bookings (PENDING, CONFIRMED, IN_PROGRESS)
 * - "Completed": All completed bookings EXCEPT today's completed bookings
 */
internal fun filterAdminDeskBookings(
    bookings: List<Booking>,
    filter: String,
    todayStr: String
): List<Booking> {
    return when (filter) {
        "Today" -> bookings.filter {
            it.date.trim() == todayStr &&
                (it.status == BookingStatus.PENDING ||
                    it.status == BookingStatus.CONFIRMED ||
                    it.status == BookingStatus.IN_PROGRESS)
        }
        "Today Completed" -> bookings.filter {
            it.status == BookingStatus.COMPLETED &&
                effectiveBookingCompletedDate(it) == todayStr
        }
        "Pending" -> bookings.filter {
            it.status == BookingStatus.PENDING ||
                it.status == BookingStatus.CONFIRMED ||
                it.status == BookingStatus.IN_PROGRESS
        }
        "Completed" -> bookings.filter {
            it.status == BookingStatus.COMPLETED &&
                effectiveBookingCompletedDate(it) != todayStr
        }
        else -> bookings.filter {
            it.date.trim() == todayStr &&
                (it.status == BookingStatus.PENDING ||
                    it.status == BookingStatus.CONFIRMED ||
                    it.status == BookingStatus.IN_PROGRESS)
        }
    }
}

/**
 * Reusable Daily Operations Desk shared by:
 * - View 3: Admin (Simple — Mummy)
 * - View 4: Super Admin (Tu) -> Daily Desk tab
 */
@Composable
fun DailyOperationsDeskContent(
    viewModel: ParlourViewModel,
    actorRole: String,
    allowCancelBooking: Boolean,
    allowCollectPayment: Boolean,
    onOpenWalkInDialog: () -> Unit,
    onOpenTotalCustomers: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val bookings by viewModel.bookings.collectAsState()
    val staffList by viewModel.staffList.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val savedCustomerCount = remember(customers) { customers.count { it.accountStatus != "GUEST" } }

    // Keep todayStr live so the next calendar day automatically rolls Today Completed -> Completed
    var todayStr by remember { mutableStateOf(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val refreshed = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                if (refreshed != todayStr) {
                    todayStr = refreshed
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var deskSubTab by remember { mutableStateOf("Bookings") } // Bookings | Kamai
    var bookingFilter by remember { mutableStateOf("Today") } // Today | Today Completed | Pending | Completed

    val activeBookings = remember(bookings) { bookings.filter { it.status != BookingStatus.CANCELLED } }
    val todayPaidBookings = remember(bookings, todayStr) {
        bookings.filter { booking ->
            booking.paymentStatus == PaymentStatus.PAID &&
                booking.status != BookingStatus.CANCELLED &&
                (booking.date.trim() == todayStr ||
                    (booking.status == BookingStatus.COMPLETED && effectiveBookingCompletedDate(booking) == todayStr))
        }
    }
    val aajKiKamai = remember(todayPaidBookings) { todayPaidBookings.sumOf { it.amount } }
    val aajCash = remember(todayPaidBookings) {
        todayPaidBookings.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amount }
    }
    val aajUpi = remember(todayPaidBookings) {
        todayPaidBookings.filter { it.paymentMethod != PaymentMethod.CASH }.sumOf { it.amount }
    }
    val pendingPaymentBookings = remember(activeBookings) {
        activeBookings.filter { it.paymentStatus != PaymentStatus.PAID }
    }
    val pendingPaymentTotal = remember(pendingPaymentBookings) { pendingPaymentBookings.sumOf { it.amount } }

    val todayActiveList = remember(bookings, todayStr) {
        filterAdminDeskBookings(bookings, "Today", todayStr)
    }
    val todayCompletedList = remember(bookings, todayStr) {
        filterAdminDeskBookings(bookings, "Today Completed", todayStr)
    }
    val pendingList = remember(bookings, todayStr) {
        filterAdminDeskBookings(bookings, "Pending", todayStr)
    }
    val pastCompletedList = remember(bookings, todayStr) {
        filterAdminDeskBookings(bookings, "Completed", todayStr)
    }

    val filteredBookings = remember(bookingFilter, todayActiveList, todayCompletedList, pendingList, pastCompletedList) {
        when (bookingFilter) {
            "Today" -> todayActiveList
            "Today Completed" -> todayCompletedList
            "Pending" -> pendingList
            "Completed" -> pastCompletedList
            else -> todayActiveList
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // 1. Aaj Ki Kamai Hero Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.2.dp, Color(0xFFF3D5DF)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("aaj_ki_kamai_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Text(
                                text = "Aaj Ki Kamai ($todayStr)",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF7A6D72)
                            )
                            Text(
                                text = "₹${aajKiKamai.toInt()}",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1B5E20)
                            )
                        }
                        Button(
                            onClick = onOpenWalkInDialog,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("add_walkin_booking_button")
                        ) {
                            Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Walk-in", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        KamaiMiniPill("Cash", "₹${aajCash.toInt()}", Color(0xFFE8F5E9), Color(0xFF1B5E20), Modifier.weight(1f))
                        KamaiMiniPill("UPI/Online", "₹${aajUpi.toInt()}", Color(0xFFE3F2FD), Color(0xFF0D47A1), Modifier.weight(1f))
                        KamaiMiniPill("Pending", "₹${pendingPaymentTotal.toInt()}", Color(0xFFFFF3E0), Color(0xFFE65100), Modifier.weight(1f))
                    }
                }
            }
        }

        // 1B. Prominent "Total Customers" Button (Admin & Super Admin Only)
        if (onOpenTotalCustomers != null) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.2.dp, Color(0xFFF3D5DF)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenTotalCustomers)
                        .testTag("dashboard_total_customers_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(RoseContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.People,
                                    contentDescription = "Total Customers",
                                    tint = RosePrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Total Customers",
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E1A1D)
                                )
                                Text(
                                    text = "$savedCustomerCount connected customers • View details, join date & notes",
                                    fontSize = 12.sp,
                                    color = Color(0xFF7A6D72),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RosePrimary
                            ) {
                                Text(
                                    text = "$savedCustomerCount",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Open Total Customers",
                                tint = RosePrimary
                            )
                        }
                    }
                }
            }
        }

        // 2. Desk Sub-Tabs: Bookings & Walk-in | Payments & Kamai
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = deskSubTab == "Bookings",
                    onClick = { deskSubTab = "Bookings" },
                    label = { Text("Bookings (${bookings.size})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RosePrimary,
                        selectedLabelColor = Color.White,
                        containerColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("desk_tab_bookings")
                )
                FilterChip(
                    selected = deskSubTab == "Kamai",
                    onClick = { deskSubTab = "Kamai" },
                    label = { Text("Payments (${pendingPaymentBookings.size} due)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Color(0xFF1B5E20),
                        selectedLabelColor = Color.White,
                        containerColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("desk_tab_payments")
                )
            }
        }

        if (deskSubTab == "Bookings") {
            // Filter Pills: Today | Today Completed | Pending | Completed (All removed)
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ADMIN_DESK_BOOKING_FILTERS) { filter ->
                        val count = when (filter) {
                            "Today" -> todayActiveList.size
                            "Today Completed" -> todayCompletedList.size
                            "Pending" -> pendingList.size
                            "Completed" -> pastCompletedList.size
                            else -> 0
                        }
                        val tag = "desk_filter_${filter.lowercase().replace(" ", "_")}"
                        FilterChip(
                            selected = bookingFilter == filter,
                            onClick = { bookingFilter = filter },
                            label = {
                                Text(
                                    text = "$filter ($count)",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoseContainer,
                                selectedLabelColor = RosePrimary,
                                containerColor = Color.White
                            ),
                            modifier = Modifier.testTag(tag)
                        )
                    }
                }
            }

            if (filteredBookings.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        ) {
                            Text("No bookings in \"$bookingFilter\"", fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Tap \"Walk-in\" above to add a walk-in customer.", fontSize = 12.5.sp, color = Color(0xFF7A6D72))
                        }
                    }
                }
            } else {
                itemsIndexed(filteredBookings, key = { idx, booking -> "desk_${booking.id}_$idx" }) { _, booking ->
                    DeskBookingCard(
                        booking = booking,
                        staffList = staffList.filter { it.isApproved },
                        allowCancel = allowCancelBooking,
                        allowCollectPayment = allowCollectPayment,
                        onConfirm = {
                            viewModel.updateAppointmentStatus(booking.id, BookingStatus.CONFIRMED)
                            Toast.makeText(context, "Confirmed #${booking.bookingRef}", Toast.LENGTH_SHORT).show()
                        },
                        onComplete = {
                            viewModel.updateAppointmentStatus(booking.id, BookingStatus.COMPLETED)
                            Toast.makeText(context, "Marked completed #${booking.bookingRef}", Toast.LENGTH_SHORT).show()
                        },
                        onCancel = {
                            viewModel.cancelBooking(booking.id)
                            Toast.makeText(context, "Cancelled #${booking.bookingRef}", Toast.LENGTH_SHORT).show()
                        },
                        onAssignStaff = { staffId ->
                            viewModel.assignStaffToBooking(booking.id, staffId)
                            Toast.makeText(context, "Stylist updated", Toast.LENGTH_SHORT).show()
                        },
                        onCollectPayment = { method ->
                            viewModel.markBookingPaymentPaid(booking.id, method, actorRole)
                            Toast.makeText(context, "₹${booking.amount.toInt()} received (${method.name})", Toast.LENGTH_SHORT).show()
                        },
                        onCall = {
                            val dial = booking.customerPhone.replace(" ", "")
                            if (dial.isNotBlank()) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dial")))
                                }
                            }
                        }
                    )
                }
            }
        } else {
            // Payments & Aaj Ki Kamai Ledger
            item {
                Text(
                    text = "Pending Payments (${pendingPaymentBookings.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1A1D)
                )
            }
            if (pendingPaymentBookings.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFE8F5E9),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "All active bookings are paid!",
                            color = Color(0xFF1B5E20),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                itemsIndexed(pendingPaymentBookings, key = { idx, booking -> "pay_${booking.id}_$idx" }) { _, booking ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, Color(0xFFFFE0B2)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(booking.customerName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text("${booking.serviceName} • ${booking.date} ${booking.timeSlot}", fontSize = 12.sp, color = Color(0xFF7A6D72))
                                }
                                Text("₹${booking.amount.toInt()}", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE65100))
                            }
                            if (allowCollectPayment) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(
                                        onClick = {
                                            viewModel.markBookingPaymentPaid(booking.id, PaymentMethod.CASH, actorRole)
                                            Toast.makeText(context, "Cash ₹${booking.amount.toInt()} collected", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 46.dp)
                                            .testTag("collect_cash_${booking.id}")
                                    ) {
                                        Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Paid Cash", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.markBookingPaymentPaid(booking.id, PaymentMethod.UPI, actorRole)
                                            Toast.makeText(context, "UPI ₹${booking.amount.toInt()} collected", Toast.LENGTH_SHORT).show()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 46.dp)
                                            .testTag("collect_upi_${booking.id}")
                                    ) {
                                        Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Paid UPI", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    }
                                }
                            } else {
                                Text("Payment collection disabled by Super Admin", fontSize = 11.5.sp, color = Color(0xFFC62828))
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Paid Today (${todayPaidBookings.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1A1D)
                )
            }
            if (todayPaidBookings.isEmpty()) {
                item {
                    Text("No paid entries recorded today yet.", fontSize = 13.sp, color = Color(0xFF7A6D72))
                }
            } else {
                itemsIndexed(todayPaidBookings, key = { idx, booking -> "paid_${booking.id}_$idx" }) { _, booking ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFC8E6C9)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(booking.customerName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("${booking.serviceName} • ${booking.paymentMethod.name}", fontSize = 11.5.sp, color = Color(0xFF5A5255))
                            }
                            Text(
                                text = "+₹${booking.amount.toInt()}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = Color(0xFF1B5E20)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun KamaiMiniPill(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(text = label, fontSize = 10.5.sp, color = fg.copy(alpha = 0.85f), maxLines = 1)
            Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = fg, maxLines = 1)
        }
    }
}

@Composable
private fun DeskBookingCard(
    booking: Booking,
    staffList: List<StaffMember>,
    allowCancel: Boolean,
    allowCollectPayment: Boolean,
    onConfirm: () -> Unit,
    onComplete: () -> Unit,
    onCancel: () -> Unit,
    onAssignStaff: (Long) -> Unit,
    onCollectPayment: (PaymentMethod) -> Unit,
    onCall: () -> Unit
) {
    var showStaffMenu by remember { mutableStateOf(false) }

    val statusColor = when (booking.status) {
        BookingStatus.PENDING -> Color(0xFFEF6C00)
        BookingStatus.CONFIRMED -> Color(0xFF2E7D32)
        BookingStatus.IN_PROGRESS -> Color(0xFF1565C0)
        BookingStatus.COMPLETED -> Color(0xFF6A1B9A)
        BookingStatus.CANCELLED -> Color(0xFFC62828)
    }
    val isPaid = booking.paymentStatus == PaymentStatus.PAID

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFF2DCE2)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("desk_booking_card_${booking.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(booking.customerName, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
                        if (booking.notes.contains("Walk-in", ignoreCase = true)) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(color = Color(0xFFFFF3E0), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    "WALK-IN",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFFE65100),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text("#${booking.bookingRef} • ${booking.customerPhone}", fontSize = 11.5.sp, color = Color(0xFF7A6D72))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCall, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.Default.Call, contentDescription = "Call", tint = RosePrimary, modifier = Modifier.size(18.dp))
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = statusColor.copy(alpha = 0.14f)) {
                        Text(
                            text = booking.status.name.replace("_", " "),
                            color = statusColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(booking.serviceName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RosePrimary)

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("${booking.date} • ${booking.timeSlot}", fontSize = 12.sp, color = Color(0xFF5A5255))
                val adminParsedNotes = remember(booking.notes) { parseBookingNotesMetadata(booking.notes) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isPaid) Color(0xFFE8F5E9) else Color(0xFFFFF3E0)
                    ) {
                        Text(
                            text = if (isPaid) "PAID (${booking.paymentMethod.name})" else "UNPAID",
                            color = if (isPaid) Color(0xFF1B5E20) else Color(0xFFE65100),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    if (adminParsedNotes.hasOfferDiscount && adminParsedNotes.originalAmount > booking.amount.toInt()) {
                        Text(
                            text = "₹${adminParsedNotes.originalAmount}",
                            fontSize = 12.sp,
                            color = Color(0xFF8E8085),
                            textDecoration = TextDecoration.LineThrough
                        )
                    }
                    Text(
                        text = "₹${booking.amount.toInt()}",
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (adminParsedNotes.hasOfferDiscount) Color(0xFF2E7D32) else Color(0xFF1E1A1D)
                    )
                }
            }

            val ownerParsedNotes = remember(booking.notes) { parseBookingNotesMetadata(booking.notes) }
            if (ownerParsedNotes.hasOfferDiscount) {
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
                            contentDescription = "Offer Discount",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Offer: ${ownerParsedNotes.offerCodeAndTitle} • Discount ₹${ownerParsedNotes.discountAmount}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B5E20)
                        )
                    }
                }
            }

            // Staff Assignment Row
            Box {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFFAF5F7),
                    border = BorderStroke(1.dp, Color(0xFFEEDBE1)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showStaffMenu = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text("Stylist: ${booking.staffName}", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF3E3539))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Assign", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = RosePrimary)
                        }
                    }
                }
                DropdownMenu(expanded = showStaffMenu, onDismissRequest = { showStaffMenu = false }) {
                    staffList.forEach { staff ->
                        DropdownMenuItem(
                            text = { Text("${staff.fullName} (${staff.specialization})") },
                            onClick = {
                                onAssignStaff(staff.id)
                                showStaffMenu = false
                            }
                        )
                    }
                }
            }

            // Action Buttons Row (Status + Payment)
            if (booking.status != BookingStatus.CANCELLED) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (booking.status == BookingStatus.PENDING) {
                        Button(
                            onClick = onConfirm,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SlotAvailableGreen),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Confirm", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (booking.status == BookingStatus.CONFIRMED || booking.status == BookingStatus.IN_PROGRESS) {
                        Button(
                            onClick = onComplete,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6A1B9A)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Complete", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (!isPaid && allowCollectPayment) {
                        OutlinedButton(
                            onClick = { onCollectPayment(PaymentMethod.CASH) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF2E7D32)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Text("Cash", color = Color(0xFF2E7D32), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onCollectPayment(PaymentMethod.UPI) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFF1565C0)),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier.heightIn(min = 44.dp)
                        ) {
                            Text("UPI", color = Color(0xFF1565C0), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (allowCancel && booking.status != BookingStatus.COMPLETED) {
                        IconButton(
                            onClick = onCancel,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel Booking", tint = Color(0xFFC62828))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable Walk-in Booking Modal for Admin (Mummy) & Super Admin (Tu).
 */
@Composable
fun WalkInBookingDialog(
    viewModel: ParlourViewModel,
    actorRole: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val services by viewModel.services.collectAsState()
    val staffList by viewModel.staffList.collectAsState()
    val approvedStaff = remember(staffList) { staffList.filter { it.isApproved } }

    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val slots = listOf("10:00 AM", "11:00 AM", "12:00 PM", "01:30 PM", "03:00 PM", "04:30 PM", "06:00 PM", "07:00 PM")

    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var selectedServiceIds by remember { mutableStateOf(setOf<Long>()) }
    var selectedStaffId by remember { mutableStateOf(approvedStaff.firstOrNull()?.id ?: 1L) }
    var selectedSlot by remember { mutableStateOf(slots.first()) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var markPaidNow by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedServices: List<ServiceItem> = services.filter { it.id in selectedServiceIds }
    val totalAmount = selectedServices.sumOf { it.price }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Column {
                Text("New Walk-in Booking", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Today ($todayStr) • Instant Entry", fontSize = 12.sp, color = Color(0xFF7A6D72))
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it; errorMsg = null },
                    label = { Text("Customer Name") },
                    placeholder = { Text("e.g. Sunita Devi") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("walkin_name_input")
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text("Phone (Optional)") },
                    placeholder = { Text("10-digit mobile") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("walkin_phone_input")
                )

                Text("Select Service(s):", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    services.take(12).forEach { srv ->
                        val checked = srv.id in selectedServiceIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedServiceIds = if (checked) selectedServiceIds - srv.id else selectedServiceIds + srv.id
                                    errorMsg = null
                                }
                                .padding(vertical = 2.dp)
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selectedServiceIds = if (checked) selectedServiceIds - srv.id else selectedServiceIds + srv.id
                                    errorMsg = null
                                },
                                colors = CheckboxDefaults.colors(checkedColor = RosePrimary)
                            )
                            Text(srv.name, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("₹${srv.price.toInt()}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = RosePrimary)
                        }
                    }
                }

                Text("Assign Stylist:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(approvedStaff) { staff ->
                        FilterChip(
                            selected = selectedStaffId == staff.id,
                            onClick = { selectedStaffId = staff.id },
                            label = { Text(staff.fullName.substringBefore(" "), fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RosePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Text("Time Slot:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(slots) { slot ->
                        FilterChip(
                            selected = selectedSlot == slot,
                            onClick = { selectedSlot = slot },
                            label = { Text(slot, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RosePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                Text("Payment Mode:", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = paymentMethod == PaymentMethod.CASH,
                        onClick = { paymentMethod = PaymentMethod.CASH },
                        label = { Text("Cash", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF2E7D32),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = paymentMethod == PaymentMethod.UPI,
                        onClick = { paymentMethod = PaymentMethod.UPI },
                        label = { Text("UPI", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF1565C0),
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Payment Received Now?", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = markPaidNow,
                        onCheckedChange = { markPaidNow = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = SlotAvailableGreen)
                    )
                }

                if (selectedServices.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RoseContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Text("Walk-in Total (${selectedServices.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("₹${totalAmount.toInt()}", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = RosePrimary)
                        }
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    Text(errorMsg.orEmpty(), color = Color(0xFFC62828), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (customerName.trim().length < 2) {
                        errorMsg = "Please enter customer name."
                        return@Button
                    }
                    if (selectedServices.isEmpty()) {
                        errorMsg = "Please select at least one service."
                        return@Button
                    }
                    val res = viewModel.createWalkInBooking(
                        customerName = customerName.trim(),
                        customerPhone = customerPhone.trim(),
                        services = selectedServices,
                        staffId = selectedStaffId,
                        date = todayStr,
                        timeSlot = selectedSlot,
                        paymentMethod = paymentMethod,
                        markPaidNow = markPaidNow,
                        actorRole = actorRole
                    )
                    res.fold(
                        onSuccess = {
                            Toast.makeText(context, "Walk-in saved (#${it.bookingRef})", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        },
                        onFailure = { errorMsg = it.message ?: "Failed to save walk-in." }
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                modifier = Modifier.testTag("walkin_save_button")
            ) {
                Text("Save Walk-in", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
