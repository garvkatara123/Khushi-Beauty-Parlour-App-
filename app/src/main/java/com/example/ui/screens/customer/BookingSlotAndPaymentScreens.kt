package com.example.ui.screens.customer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Booking
import com.example.ui.components.FullMonthDateCalendar
import com.example.ui.components.KhushiButton
import com.example.ui.components.KhushiTextField
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.components.SlideActionBar
import com.example.ui.components.SlotSelector
import com.example.ui.components.resolveServiceImageRes
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RoseGoldSecondary
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SlotAvailableGreen
import com.example.ui.theme.SoftPinkCreamAlt
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.ParlourViewModel
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * [6. Date + Slot] — Pick appointment date (7 days), stylist, time slot, and optional notes,
 * then proceed to [7. Booking Summary].
 */
@Composable
fun BookingSlotScreen(
    viewModel: ParlourViewModel,
    onNavigateBack: () -> Unit,
    onProceedToSummary: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeService by viewModel.activeService.collectAsState()
    val selectedServices by viewModel.selectedServices.collectAsState()
    val servicesToBook = selectedServices.ifEmpty { listOfNotNull(activeService) }

    val staffList by viewModel.staffList.collectAsState()
    val selectedDate by viewModel.selectedDate.collectAsState()
    val selectedStaffId by viewModel.selectedStaffId.collectAsState()
    val availableSlots by viewModel.availableSlots.collectAsState()
    val selectedSlot by viewModel.selectedSlot.collectAsState()
    val notes by viewModel.customerNotes.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()

    var validationError by remember { mutableStateOf<String?>(null) }

    val formattedDateHeading = remember(selectedDate) {
        val parsed = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDate)
        }.getOrNull()
        if (parsed != null) {
            SimpleDateFormat("EEEE dd MMMM", Locale.getDefault()).format(parsed)
        } else {
            selectedDate
        }
    }

    if (servicesToBook.isEmpty()) {
        LuxurySalonBackground(modifier = modifier.fillMaxSize()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Text("Please select a service first.", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Spacer(modifier = Modifier.height(12.dp))
                KhushiButton(text = "Browse Services", onClick = onNavigateBack)
            }
        }
        return
    }

    val subtotal = servicesToBook.sumOf { it.price }
    val totalDuration = servicesToBook.sumOf { it.durationMinutes }

    LuxurySalonBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 132.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SoftPinkCreamCard.copy(alpha = 0.84f))
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Select Date & Time Slot",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${parlourSettings.parlourName} • ${parlourSettings.businessHours}",
                        fontSize = 11.5.sp,
                        color = Color(0xFF7D7075),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Step Progress Indicator (Services -> Date+Slot -> Summary -> Done)
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                StepIndicatorItem(number = "1", label = "Services", isCompleted = true, isActive = false)
                StepIndicatorLine(isCompleted = true)
                StepIndicatorItem(number = "2", label = "Date & Slot", isCompleted = selectedSlot != null, isActive = true)
                StepIndicatorLine(isCompleted = selectedSlot != null)
                StepIndicatorItem(number = "3", label = "Summary", isCompleted = false, isActive = false)
                StepIndicatorLine(isCompleted = false)
                StepIndicatorItem(number = "4", label = "Done", isCompleted = false, isActive = false)
            }

            // Selected Services Summary Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (servicesToBook.size == 1) "Selected Service" else "Selected Services (${servicesToBook.size})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E1A1D)
                        )
                        Text(
                            text = "$totalDuration mins • ₹${subtotal.toInt()}",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = RosePrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    servicesToBook.forEachIndexed { idx, srv ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Image(
                                painter = painterResource(id = resolveServiceImageRes(srv)),
                                contentDescription = srv.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = srv.name,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E1A1D)
                                )
                                Text(
                                    text = "${srv.durationMinutes} mins",
                                    fontSize = 11.5.sp,
                                    color = Color.Gray
                                )
                            }
                            Text(
                                text = "₹${srv.price.toInt()}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1A1D)
                            )
                            if (servicesToBook.size > 1) {
                                IconButton(
                                    onClick = { viewModel.removeSelectedService(srv.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove ${srv.name}",
                                        tint = Color.Gray,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        if (idx < servicesToBook.lastIndex) {
                            HorizontalDivider(
                                color = Color(0xFFF5ECEF),
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 1. Full Monthly Calendar (Today & Future Dates Only)
            Text(
                text = "1. Select Date",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1A1D),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))

            FullMonthDateCalendar(
                selectedDateKey = selectedDate,
                onDateSelected = { viewModel.setSelectedDate(it) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 2. Stylist Selection (Optional)
            Text(
                text = "2. Preferred Stylist (Optional)",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1A1D),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    val isSelected = selectedStaffId == null
                    Surface(
                        color = if (isSelected) Color(0xFFFFF3E0) else SoftPinkCreamCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (isSelected) Color(0xFFE65100) else RoseGoldBorder
                        ),
                        modifier = Modifier.clickable { viewModel.setSelectedStaffId(null) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = "Any Available Stylist",
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color(0xFFE65100) else Color(0xFF1E1A1D)
                            )
                        }
                    }
                }

                items(staffList.filter { it.isApproved }) { staff ->
                    val isSelected = selectedStaffId == staff.id
                    Surface(
                        color = if (isSelected) RoseContainer else SoftPinkCreamCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.2.dp,
                            if (isSelected) HotPinkAccent else RoseGoldBorder
                        ),
                        modifier = Modifier
                            .clickable { viewModel.setSelectedStaffId(staff.id) }
                            .testTag("staff_chip_${staff.id}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(RosePrimary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = staff.fullName.take(1),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RosePrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = staff.fullName,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) RosePrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${staff.rating} ★",
                                    fontSize = 11.sp,
                                    color = RoseGoldSecondary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SlotSelector(
                    slots = availableSlots,
                    selectedSlot = selectedSlot,
                    selectedDateHeading = formattedDateHeading,
                    onSlotSelected = {
                        viewModel.setSelectedSlot(it)
                        validationError = null
                    }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Optional Notes
            Text(
                text = "Special Notes (Optional)",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1A1D),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            KhushiTextField(
                value = notes,
                onValueChange = { viewModel.setCustomerNotes(it) },
                label = "Notes for Stylist",
                placeholder = "e.g. Sensitive skin, bridal preference",
                modifier = Modifier.padding(horizontal = 16.dp),
                singleLine = false,
                maxLines = 2
            )

            AnimatedVisibility(visible = !validationError.isNullOrBlank()) {
                Text(
                    text = validationError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        // Bottom Sticky Slide CTA -> [7. Booking Summary] with Light Green Fill
        SlideActionBar(
            leftSummaryText = if (selectedSlot != null) "$selectedDate • $selectedSlot" else "Pick an available time slot",
            rightAmountText = "₹${subtotal.toInt()}",
            idlePrompt = "Slide to Continue  >>>",
            releasePrompt = "Release to Continue ✓",
            onSlideCompleted = {
                if (selectedSlot.isNullOrBlank()) {
                    validationError = "Please select an available time slot before continuing."
                } else {
                    validationError = null
                    onProceedToSummary()
                }
            },
            includeNavBarsPadding = true,
            testTagPrefix = "slot_slide_continue",
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * [8. Success Page] — Shown immediately after confirming in [7. Booking Summary].
 * Primary CTA leads straight to My Bookings.
 */
@Composable
fun BookingConfirmationScreen(
    booking: Booking?,
    onNavigateToHome: () -> Unit,
    onNavigateToBookings: () -> Unit,
    modifier: Modifier = Modifier
) {
    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .size(90.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE8F5E9)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Confirmed",
                        tint = SlotAvailableGreen,
                        modifier = Modifier.size(54.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Booking Confirmed!",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    color = SoftPinkCreamCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, RoseGoldBorder),
                    modifier = Modifier.testTag("confirmation_booking_id_badge")
                ) {
                    Text(
                        text = "Booking ID: #${booking?.bookingRef ?: "KB-1001"}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = HotPinkAccent,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                    border = BorderStroke(1.2.dp, RoseGoldBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booking_id_summary_card")
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConfirmRow("Booking ID", "#${booking?.bookingRef ?: "KB-1001"}", HotPinkAccent)
                        ConfirmRow("Service(s)", booking?.serviceName ?: "Beauty Service")
                        ConfirmRow("Date & Slot", "${booking?.date.orEmpty()} at ${booking?.timeSlot.orEmpty()}", HotPinkAccent)
                        ConfirmRow("Stylist", booking?.staffName ?: "Assigned at Parlour")
                        ConfirmRow("Payment", "${booking?.paymentMethod?.name ?: "CASH"} (${booking?.paymentStatus?.name ?: "PENDING"})")
                        HorizontalDivider(color = RoseGoldBorder.copy(alpha = 0.45f))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "Total Payable", color = Color(0xFF1E1A1D), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(
                                text = "₹${booking?.amount?.toInt() ?: 0}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                color = HotPinkAccent
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftPinkCreamAlt.copy(alpha = 0.95f)),
                    border = BorderStroke(1.dp, RoseGoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = HotPinkAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Khushi Beauty Parlour",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = "We look forward to welcoming you!",
                                fontSize = 11.5.sp,
                                color = Color(0xFF6B5D62)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                KhushiButton(
                    text = "Go to My Bookings",
                    onClick = onNavigateToBookings,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "confirmation_view_bookings_button"
                )
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onNavigateToHome,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Back to Home",
                        color = HotPinkAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ConfirmRow(label: String, value: String, valueColor: Color = Color(0xFF1E1A1D)) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = label, color = Color.Gray, fontSize = 13.sp)
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            color = valueColor,
            textAlign = TextAlign.End,
            modifier = Modifier
                .weight(1f)
                .padding(start = 14.dp)
        )
    }
}

@Composable
fun StepIndicatorItem(
    number: String,
    label: String,
    isCompleted: Boolean,
    isActive: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (isCompleted || isActive) RosePrimary else Color(0xFFE0D5D8)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCompleted || isActive) Color.White else Color.Gray
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (isActive || isCompleted) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isActive || isCompleted) RosePrimary else Color.Gray
        )
    }
}

@Composable
fun StepIndicatorLine(isCompleted: Boolean) {
    Box(
        modifier = Modifier
            .width(24.dp)
            .height(2.dp)
            .background(if (isCompleted) RosePrimary else Color(0xFFE5DADE))
    )
}
