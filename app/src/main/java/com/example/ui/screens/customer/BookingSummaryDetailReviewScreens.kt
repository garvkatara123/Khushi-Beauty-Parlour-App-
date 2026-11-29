package com.example.ui.screens.customer

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import com.example.ui.components.CloudSyncBanner
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.components.SlideActionBar
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SlotAvailableGreen
import com.example.ui.theme.SoftPinkCreamAlt
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.BookingUiState
import com.example.ui.viewmodel.ParlourViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * [7. Booking Summary] — Dedicated Booking Summary & Confirmation screen before [8. Success Page].
 */
@Composable
fun BookingSummaryScreen(
    viewModel: ParlourViewModel,
    onNavigateBack: () -> Unit,
    onBookingConfirmed: (Booking) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeService by viewModel.activeService.collectAsState()
    val selectedServices by viewModel.selectedServices.collectAsState()
    val servicesToBook = selectedServices.ifEmpty { listOfNotNull(activeService) }

    val selectedDate by viewModel.selectedDate.collectAsState()
    val selectedSlot by viewModel.selectedSlot.collectAsState()
    val selectedStaffId by viewModel.selectedStaffId.collectAsState()
    val staffList by viewModel.staffList.collectAsState()
    val notes by viewModel.customerNotes.collectAsState()
    val promoCodeInput by viewModel.promoCodeInput.collectAsState()
    val appliedPromoCode by viewModel.appliedPromoCode.collectAsState()
    val promoFeedback by viewModel.promoFeedback.collectAsState()
    val offerCoupons by viewModel.offerCoupons.collectAsState()
    val selectedPaymentMethod by viewModel.selectedPaymentMethod.collectAsState()
    val bookingState by viewModel.bookingUiState.collectAsState()

    val chosenStaffName = remember(selectedStaffId, staffList) {
        staffList.firstOrNull { it.id == selectedStaffId }?.fullName ?: "Any Available Stylist"
    }
    val activeOffers = remember(offerCoupons) { offerCoupons.filter { it.isActive } }

    LaunchedEffect(bookingState) {
        if (bookingState is BookingUiState.Success) {
            onBookingConfirmed((bookingState as BookingUiState.Success).booking)
        }
    }

    val subtotal = servicesToBook.sumOf { it.price }
    val totalDuration = servicesToBook.sumOf { it.durationMinutes }
    val discountPct = viewModel.getAppliedDiscountPercent()
    val discountAmt = viewModel.calculateDiscountAmount(subtotal)
    val finalTotal = (subtotal - discountAmt).coerceAtLeast(0.0)

    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 140.dp)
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
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF1E1A1D)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Booking Summary",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    Text(
                        text = "Step 3 of 3 • Review & Confirm",
                        fontSize = 12.sp,
                        color = Color(0xFF7A6D72)
                    )
                }
            }

            CloudSyncBanner(
                viewModel = viewModel,
                showOnlyWhenDisconnected = true,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Appointment Date & Slot Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Appointment Schedule",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "$selectedDate • ${selectedSlot ?: "Select Slot"}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E1A1D))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Stylist: $chosenStaffName", fontSize = 13.sp, color = Color(0xFF5A5255))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccessTime, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Total Duration: $totalDuration mins", fontSize = 13.sp, color = Color(0xFF5A5255))
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Selected Services Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Selected Services (${servicesToBook.size})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    servicesToBook.forEach { svc ->
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = svc.name, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E1A1D))
                                Text(text = "${svc.durationMinutes} mins • ${svc.category}", fontSize = 11.5.sp, color = Color(0xFF7A6D72))
                            }
                            Text(text = "₹${svc.price.toInt()}", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = RosePrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Promo Code Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalOffer, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Apply Offer / Promo Code", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
                    }

                    if (activeOffers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(activeOffers) { offer ->
                                val isApplied = appliedPromoCode.equals(offer.code, ignoreCase = true)
                                FilterChip(
                                    selected = isApplied,
                                    onClick = { viewModel.applyPromoCode(offer.code) },
                                    label = { Text("${offer.code} (${offer.discountPercent}% OFF)", fontSize = 11.5.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RosePrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = promoCodeInput,
                            onValueChange = { viewModel.setPromoCodeInput(it) },
                            placeholder = { Text("Enter code e.g. GLOW10", fontSize = 13.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("summary_promo_input")
                        )
                        Button(
                            onClick = { viewModel.applyPromoCode() },
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("summary_apply_promo_button")
                        ) {
                            Text("Apply", fontWeight = FontWeight.Bold)
                        }
                    }

                    promoFeedback?.let { (success, message) ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = message,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (success) Color(0xFF2E7D32) else Color(0xFFC62828),
                                modifier = Modifier.weight(1f)
                            )
                            if (appliedPromoCode != null) {
                                TextButton(onClick = { viewModel.removePromoCode() }) {
                                    Text("Remove", fontSize = 12.sp, color = Color(0xFF7A6D72))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Payment Method & Notes
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Payment Option", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))

                    listOf(
                        PaymentMethod.CASH to "Pay at Parlour (Cash)",
                        PaymentMethod.UPI to "UPI (GPay / PhonePe / Paytm)"
                    ).forEach { (method, label) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedPaymentMethod == method) RoseContainer.copy(alpha = 0.55f) else Color(0xFFFAF7F8),
                            border = BorderStroke(1.dp, if (selectedPaymentMethod == method) RosePrimary else Color(0xFFEAE0E4)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setSelectedPaymentMethod(method) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                RadioButton(
                                    selected = selectedPaymentMethod == method,
                                    onClick = { viewModel.setSelectedPaymentMethod(method) },
                                    colors = RadioButtonDefaults.colors(selectedColor = RosePrimary)
                                )
                                Text(text = label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E1A1D))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { viewModel.setCustomerNotes(it) },
                        label = { Text("Special Note (Optional)", fontSize = 12.sp) },
                        placeholder = { Text("e.g. Sensitive skin, bridal trial", fontSize = 12.5.sp) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bill Details Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Price Breakdown", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Services Subtotal", fontSize = 13.5.sp, color = Color(0xFF6B6366))
                        Text("₹${subtotal.toInt()}", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (discountAmt > 0) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("Offer Discount ($appliedPromoCode • $discountPct%)", fontSize = 13.5.sp, color = Color(0xFF2E7D32))
                            Text("- ₹${discountAmt.toInt()}", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                        }
                    }
                    HorizontalDivider(color = Color(0xFFF0E4E8))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Total Payable", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1E1A1D))
                        Text("₹${finalTotal.toInt()}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = RosePrimary)
                    }
                }
            }

            if (bookingState is BookingUiState.Error) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = (bookingState as BookingUiState.Error).message,
                    color = Color(0xFFC62828),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        }

        // Sticky Bottom Slide to Confirm Booking with Light Green Fill
        SlideActionBar(
            leftSummaryText = "Total Payable",
            rightAmountText = "₹${finalTotal.toInt()}",
            idlePrompt = "Slide to Confirm Booking  >>>",
            releasePrompt = "Release to Confirm ✓",
            onSlideCompleted = { viewModel.confirmBooking() },
            isLoading = bookingState is BookingUiState.Loading,
            enabled = bookingState !is BookingUiState.Loading,
            includeNavBarsPadding = true,
            testTagPrefix = "summary_slide_confirm",
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

/**
 * [9. Booking Detail] — Shows complete booking info + Cancel / Reschedule + Write Review (if COMPLETED).
 */
@Composable
fun BookingDetailScreen(
    viewModel: ParlourViewModel,
    bookingId: Long?,
    onNavigateBack: () -> Unit,
    onNavigateToReview: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bookings by viewModel.bookings.collectAsState()
    val reviews by viewModel.reviews.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()

    val booking = remember(bookings, bookingId) {
        bookings.firstOrNull { it.id == bookingId } ?: bookings.firstOrNull()
    }
    val existingReview = remember(reviews, booking?.id) {
        booking?.let { b -> reviews.firstOrNull { it.bookingId == b.id } }
    }

    var showCancelConfirm by remember { mutableStateOf(false) }
    var showRescheduleDialog by remember { mutableStateOf(false) }

    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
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
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF1E1A1D))
            }
            Column {
                Text("Booking Details", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
                if (booking != null) {
                    Text("ID: ${booking.bookingRef}", fontSize = 12.sp, color = RosePrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (booking == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Booking not found.", color = Color(0xFF6B6366))
            }
            return@Column
        }

        val statusColor = when (booking.status) {
            BookingStatus.CONFIRMED -> Color(0xFF2E7D32)
            BookingStatus.IN_PROGRESS -> Color(0xFF1565C0)
            BookingStatus.COMPLETED -> Color(0xFF6A1B9A)
            BookingStatus.CANCELLED -> Color(0xFFC62828)
            BookingStatus.PENDING -> Color(0xFFEF6C00)
        }
        val canModify = booking.status == BookingStatus.PENDING || booking.status == BookingStatus.CONFIRMED

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Status Banner Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(booking.bookingRef, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1E1A1D))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = statusColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = booking.status.name.replace("_", " "),
                                color = statusColor,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF3E6EA))

                    DetailRow(label = "Services", value = booking.serviceName)
                    DetailRow(label = "Date", value = booking.date)
                    DetailRow(label = "Time Slot", value = booking.timeSlot)
                    DetailRow(label = "Stylist", value = booking.staffName)
                    DetailRow(label = "Duration", value = "${booking.serviceDurationMinutes} mins")
                    DetailRow(
                        label = "Payment",
                        value = "${booking.paymentMethod.name} (${booking.paymentStatus.name})"
                    )
                    if (booking.notes.isNotBlank()) {
                        DetailRow(label = "Notes", value = booking.notes)
                    }

                    HorizontalDivider(color = Color(0xFFF3E6EA))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Total Amount", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
                        Text("₹${booking.amount.toInt()}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = RosePrimary)
                    }
                }
            }

            // Action Section: Cancel / Reschedule (for Upcoming)
            if (canModify) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { showRescheduleDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, RosePrimary),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_reschedule_button")
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reschedule", color = RosePrimary, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showCancelConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, Color(0xFFC62828)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("detail_cancel_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cancel", color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Review Section (Only after COMPLETED -> [11. Review])
            if (booking.status == BookingStatus.COMPLETED) {
                if (existingReview == null) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                        border = BorderStroke(1.dp, Color(0xFFFFE082)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Icon(Icons.Default.RateReview, contentDescription = null, tint = Color(0xFFE65100), modifier = Modifier.size(30.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Service Completed! Share Your Experience",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1A1D),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Rate ${booking.serviceName} & help us serve you even better.",
                                fontSize = 12.5.sp,
                                color = Color(0xFF5D4037),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onNavigateToReview(booking.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("detail_write_review_button")
                            ) {
                                Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Write a Review", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                        border = BorderStroke(1.dp, Color(0xFFA5D6A7)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Your Submitted Review", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1B5E20))
                                Row {
                                    repeat(5) { idx ->
                                        Icon(
                                            imageVector = if (idx < existingReview.rating) Icons.Default.Star else Icons.Outlined.StarOutline,
                                            contentDescription = null,
                                            tint = Color(0xFFFFB300),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            if (existingReview.tags.isNotEmpty()) {
                                Text(
                                    text = existingReview.tags.joinToString(" • "),
                                    fontSize = 12.sp,
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (existingReview.comment.isNotBlank()) {
                                Text(
                                    text = "\"${existingReview.comment}\"",
                                    fontSize = 13.sp,
                                    color = Color(0xFF1E1A1D)
                                )
                            }
                        }
                    }
                }
            }

            // Contact Parlour Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    val cleanDial = parlourSettings.whatsappNumber.replace(" ", "").replace("-", "")
                    val waDigits = cleanDial.filter { it.isDigit() }.ifBlank { "919410448040" }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanDial")))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Call Parlour", color = RosePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Button(
                        onClick = {
                            val msg = Uri.encode("Hello Khushi Beauty Parlour! Regarding my booking ${booking.bookingRef} (${booking.serviceName}) on ${booking.date} at ${booking.timeSlot}.")
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waDigits?text=$msg")))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("WhatsApp", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
        }
    }

    if (showCancelConfirm && booking != null) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            containerColor = Color.White,
            title = { Text("Cancel Booking?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to cancel booking ${booking.bookingRef} (${booking.serviceName})?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.cancelBooking(booking.id)
                        showCancelConfirm = false
                        Toast.makeText(context, "Booking ${booking.bookingRef} cancelled.", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                ) {
                    Text("Yes, Cancel")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) {
                    Text("Keep Booking")
                }
            }
        )
    }

    if (showRescheduleDialog && booking != null) {
        val next7Days = remember {
            val cal = Calendar.getInstance()
            val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val lblFmt = SimpleDateFormat("EEE, dd MMM", Locale.getDefault())
            (0..6).map {
                val pair = keyFmt.format(cal.time) to lblFmt.format(cal.time)
                cal.add(Calendar.DAY_OF_YEAR, 1)
                pair
            }
        }
        val slots = remember {
            (600..1200 step 15).map { totalMins ->
                val h = totalMins / 60
                val m = totalMins % 60
                val amPm = if (h < 12) "AM" else "PM"
                val h12 = if (h == 0) 12 else if (h > 12) h - 12 else h
                String.format(Locale.US, "%02d:%02d %s", h12, m, amPm)
            }
        }
        var pickedDate by remember { mutableStateOf(next7Days.first().first) }
        var pickedSlot by remember { mutableStateOf(booking.timeSlot) }

        AlertDialog(
            onDismissRequest = { showRescheduleDialog = false },
            containerColor = Color.White,
            title = { Text("Reschedule Appointment", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pick New Date", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(next7Days) { (key, label) ->
                            FilterChip(
                                selected = pickedDate == key,
                                onClick = { pickedDate = key },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RosePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    Text("Pick New Time Slot", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(slots) { slot ->
                            FilterChip(
                                selected = pickedSlot == slot,
                                onClick = { pickedSlot = slot },
                                label = { Text(slot, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RosePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.rescheduleBooking(booking.id, pickedDate, pickedSlot)
                        showRescheduleDialog = false
                        Toast.makeText(context, "Rescheduled to $pickedDate at $pickedSlot", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                ) {
                    Text("Save New Slot")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRescheduleDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text = label, fontSize = 13.sp, color = Color(0xFF7A6D72))
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1E1A1D),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * [10. Profile Edit] — Dedicated clean screen to edit customer details.
 */
@Composable
fun ProfileEditScreen(
    viewModel: ParlourViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customer by viewModel.currentCustomer.collectAsState()

    var fullName by remember(customer?.id) { mutableStateOf(customer?.fullName.orEmpty()) }
    var phone by remember(customer?.id) { mutableStateOf(customer?.phone.orEmpty()) }
    var email by remember(customer?.id) { mutableStateOf(customer?.email.orEmpty()) }
    var address by remember(customer?.id) { mutableStateOf(customer?.address.orEmpty()) }
    var dob by remember(customer?.id) { mutableStateOf(customer?.dateOfBirth.orEmpty()) }
    var gender by remember(customer?.id) { mutableStateOf(customer?.gender?.ifBlank { "Female" } ?: "Female") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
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
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF1E1A1D))
            }
            Text("Edit Profile", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; errorMsg = null },
                        label = { Text("Full Name") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_edit_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMsg = null },
                        label = { Text("Mobile Number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_edit_phone_input")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email (Optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Address / Area") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dob,
                        onValueChange = { dob = it },
                        label = { Text("Birthday (Optional, e.g. 15 Aug)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Female", "Male", "Other").forEach { g ->
                            FilterChip(
                                selected = gender.equals(g, ignoreCase = true),
                                onClick = { gender = g },
                                label = { Text(g, fontSize = 12.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RosePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Text(errorMsg.orEmpty(), color = Color(0xFFC62828), fontSize = 12.5.sp)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            if (fullName.trim().length < 2) {
                                errorMsg = "Please enter your full name."
                                return@Button
                            }
                            val cust = customer
                            if (cust != null && cust.id > 0L) {
                                viewModel.updateCustomerProfile(
                                    id = cust.id,
                                    name = fullName.trim(),
                                    email = email.trim(),
                                    phone = phone.trim(),
                                    address = address.trim(),
                                    gender = gender,
                                    dob = dob.trim()
                                )
                            } else {
                                viewModel.completeFirstTimeCustomerName(phone, fullName.trim())
                            }
                            Toast.makeText(context, "Profile updated successfully!", Toast.LENGTH_SHORT).show()
                            onNavigateBack()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("profile_edit_save_button")
                    ) {
                        Text("Save Changes", fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        }
    }
}

/**
 * [11. Review] — Dedicated Review Screen after a Booking is COMPLETED.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewBookingScreen(
    viewModel: ParlourViewModel,
    bookingId: Long?,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bookings by viewModel.bookings.collectAsState()
    val booking = remember(bookings, bookingId) {
        bookings.firstOrNull { it.id == bookingId }
    }

    var selectedRating by remember { mutableIntStateOf(5) }
    var selectedTags by remember { mutableStateOf(setOf("Great Results")) }
    var commentInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val availableTags = listOf("Great Results", "Polite Staff", "Clean Parlour", "On Time", "Value for Money")
    val ratingLabels = mapOf(
        1 to "Needs Improvement",
        2 to "Fair",
        3 to "Good",
        4 to "Very Good",
        5 to "Loved It!"
    )

    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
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
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF1E1A1D))
            }
            Text("Write a Review", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
        }

        if (booking == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Completed booking not found.", color = Color(0xFF6B6366))
            }
            return@Column
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(20.dp)
                ) {
                    Surface(shape = CircleShape, color = RoseContainer, modifier = Modifier.size(56.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Spa, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(28.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = booking.serviceName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Stylist: ${booking.staffName} • ${booking.date}",
                        fontSize = 12.5.sp,
                        color = Color(0xFF7A6D72)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Tap a star to rate your experience",
                        fontSize = 13.sp,
                        color = Color(0xFF5A5255)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (star in 1..5) {
                            IconButton(
                                onClick = { selectedRating = star },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("review_star_$star")
                            ) {
                                Icon(
                                    imageVector = if (star <= selectedRating) Icons.Default.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "$star stars",
                                    tint = if (star <= selectedRating) Color(0xFFFFB300) else Color(0xFFCCC0C4),
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = ratingLabels[selectedRating].orEmpty(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = RosePrimary
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "What did you love most?",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1E1A1D),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        availableTags.forEach { tag ->
                            val isSelected = selectedTags.contains(tag)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedTags = if (isSelected) selectedTags - tag else selectedTags + tag
                                },
                                label = { Text(tag, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RosePrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = commentInput,
                        onValueChange = { commentInput = it; errorMsg = null },
                        label = { Text("Share your feedback (Optional)") },
                        placeholder = { Text("Tell us about your visit to Khushi Beauty Parlour...") },
                        minLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("review_comment_input")
                    )

                    if (!errorMsg.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(errorMsg.orEmpty(), color = Color(0xFFC62828), fontSize = 12.5.sp)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            val res = viewModel.submitBookingReview(
                                bookingId = booking.id,
                                rating = selectedRating,
                                tags = selectedTags.toList(),
                                comment = commentInput
                            )
                            res.fold(
                                onSuccess = {
                                    Toast.makeText(context, "Thank you for your review!", Toast.LENGTH_SHORT).show()
                                    onNavigateBack()
                                },
                                onFailure = { err ->
                                    errorMsg = err.message ?: "Could not submit review."
                                }
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("review_submit_button")
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Submit Review", fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        }
    }
}
