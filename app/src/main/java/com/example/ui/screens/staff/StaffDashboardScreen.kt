package com.example.ui.screens.staff

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.ui.components.CloudSyncBanner
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SlotAvailableGreen
import com.example.ui.theme.WebsiteCreamBg
import com.example.ui.viewmodel.ParlourViewModel

/**
 * View 2: Staff Panel
 * Power: Apni Appointments dekhna + Start Service / Mark Completed + Duty Clock In/Out.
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
    val clockTimestamp by viewModel.staffClockTimestamp.collectAsState()

    val staff = currentStaff ?: staffList.firstOrNull()
    var selectedTab by remember { mutableStateOf("Active") } // Active | Completed
    var showAllParlourBookings by remember { mutableStateOf(true) }

    val scopedBookings = remember(bookings, staff?.id, showAllParlourBookings) {
        if (showAllParlourBookings || staff == null) bookings
        else bookings.filter { it.staffId == staff.id || it.staffId == 0L }
    }
    val activeBookings = remember(scopedBookings) {
        scopedBookings.filter {
            it.status == BookingStatus.PENDING ||
                it.status == BookingStatus.CONFIRMED ||
                it.status == BookingStatus.IN_PROGRESS
        }
    }
    val completedBookings = remember(scopedBookings) {
        scopedBookings.filter { it.status == BookingStatus.COMPLETED }
    }
    val displayedList = if (selectedTab == "Active") activeBookings else completedBookings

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

                    IconButton(
                        onClick = {
                            viewModel.logout()
                            onLogout()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("staff_logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Logout",
                            tint = Color.White
                        )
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

        // Scope Toggle: All Parlour Live Bookings vs My Assigned Bookings
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp)
        ) {
            FilterChip(
                selected = showAllParlourBookings,
                onClick = { showAllParlourBookings = true },
                label = {
                    Text(
                        "All Parlour (${bookings.size})",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RoseContainer,
                    selectedLabelColor = RosePrimary,
                    containerColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("staff_scope_all")
            )
            FilterChip(
                selected = !showAllParlourBookings,
                onClick = { showAllParlourBookings = false },
                label = {
                    val assignedCount = if (staff == null) bookings.size else bookings.count { it.staffId == staff.id || it.staffId == 0L }
                    Text(
                        "Assigned to Me ($assignedCount)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RoseContainer,
                    selectedLabelColor = RosePrimary,
                    containerColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("staff_scope_mine")
            )
        }

        // Quick Count Summary + Filter Tabs
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            FilterChip(
                selected = selectedTab == "Active",
                onClick = { selectedTab = "Active" },
                label = {
                    Text(
                        "Active (${activeBookings.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RosePrimary,
                    selectedLabelColor = Color.White,
                    containerColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("staff_tab_active")
            )
            FilterChip(
                selected = selectedTab == "Completed",
                onClick = { selectedTab = "Completed" },
                label = {
                    Text(
                        "Completed (${completedBookings.size})",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = RosePrimary,
                    selectedLabelColor = Color.White,
                    containerColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("staff_tab_completed")
            )
        }

        if (displayedList.isEmpty()) {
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
                        text = if (selectedTab == "Active") "No Active Appointments" else "No Completed Services Yet",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "New appointments assigned to you will appear here live.",
                        fontSize = 12.5.sp,
                        color = Color(0xFF7A6D72)
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayedList, key = { it.id }) { booking ->
                    StaffAppointmentCard(
                        booking = booking,
                        onStartService = {
                            viewModel.updateAppointmentStatus(booking.id, BookingStatus.IN_PROGRESS)
                            Toast.makeText(context, "Started ${booking.serviceName}", Toast.LENGTH_SHORT).show()
                        },
                        onCompleteService = {
                            viewModel.updateAppointmentStatus(booking.id, BookingStatus.COMPLETED)
                            Toast.makeText(context, "Completed ${booking.serviceName}", Toast.LENGTH_SHORT).show()
                        },
                        onCallCustomer = {
                            val dial = booking.customerPhone.replace(" ", "")
                            if (dial.isNotBlank()) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dial")))
                                }
                            }
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun StaffAppointmentCard(
    booking: Booking,
    onStartService: () -> Unit,
    onCompleteService: () -> Unit,
    onCallCustomer: () -> Unit
) {
    val statusColor = when (booking.status) {
        BookingStatus.PENDING -> Color(0xFFEF6C00)
        BookingStatus.CONFIRMED -> Color(0xFF2E7D32)
        BookingStatus.IN_PROGRESS -> Color(0xFF1565C0)
        BookingStatus.COMPLETED -> Color(0xFF6A1B9A)
        BookingStatus.CANCELLED -> Color(0xFFC62828)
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
                    Text(
                        text = "#${booking.bookingRef} • ${booking.customerPhone}",
                        fontSize = 12.sp,
                        color = Color(0xFF7A6D72)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onCallCustomer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Call Customer",
                            tint = RosePrimary,
                            modifier = Modifier.size(18.dp)
                        )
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
                Text(
                    text = "₹${booking.amount.toInt()}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1E1A1D)
                )
            }

            if (booking.notes.isNotBlank()) {
                Text(
                    text = "Note: ${booking.notes}",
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
