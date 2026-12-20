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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Booking
import com.example.domain.model.parseBookingNotesMetadata
import com.example.ui.components.CompactDateCalendar
import com.example.ui.components.KhushiButton
import com.example.ui.components.KhushiTextField
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.components.SlideActionBar
import com.example.ui.components.SlotSelector
import com.example.ui.components.ServiceThumbnailImage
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

    val selectedDate by viewModel.selectedDate.collectAsState()
    val availableSlots by viewModel.availableSlots.collectAsState()
    val selectedSlot by viewModel.selectedSlot.collectAsState()
    val notes by viewModel.customerNotes.collectAsState()
    val serviceAddress by viewModel.serviceAddress.collectAsState()
    val appliedPromoCode by viewModel.appliedPromoCode.collectAsState()
    val offerCoupons by viewModel.offerCoupons.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()

    val isMehndiBooking = viewModel.isMehndiBooking(servicesToBook)
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isMehndiBooking) {
        if (isMehndiBooking) {
            viewModel.prefillServiceAddressFromProfile()
        }
    }

    LaunchedEffect(selectedDate) {
        viewModel.refreshSlots()
    }

    val isTodaySelected = remember(selectedDate) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(java.util.Date())
        selectedDate.trim() == today
    }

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
    val discountAmt = viewModel.calculateDiscountAmount(subtotal, appliedPromoCode, offerCoupons)
    val finalTotal = (subtotal - discountAmt).coerceAtLeast(0.0)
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
                    .padding(horizontal = 24.dp, vertical = 8.dp)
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "$totalDuration mins • ",
                                fontSize = 12.sp,
                                color = Color(0xFF7D7075)
                            )
                            if (discountAmt > 0) {
                                Text(
                                    text = "₹${subtotal.toInt()}",
                                    fontSize = 12.sp,
                                    color = Color(0xFF8E8085),
                                    textDecoration = TextDecoration.LineThrough
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                            }
                            Text(
                                text = "₹${finalTotal.toInt()}",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (discountAmt > 0) Color(0xFF2E7D32) else RosePrimary
                            )
                        }
                    }
                    if (discountAmt > 0 && !appliedPromoCode.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFE8F5E9),
                            border = BorderStroke(0.8.dp, Color(0xFF81C784))
                        ) {
                            Text(
                                text = "✓ Offer $appliedPromoCode Applied • Saving ₹${discountAmt.toInt()}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B5E20),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    servicesToBook.forEachIndexed { idx, srv ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            ServiceThumbnailImage(
                                service = srv,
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

            Spacer(modifier = Modifier.height(12.dp))

            // 1. Compact Date Calendar (horizontal strip + expandable full month so time slots stay visible immediately)
            Text(
                text = "1. Select Date",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1A1D),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))

            CompactDateCalendar(
                selectedDateKey = selectedDate,
                onDateSelected = { viewModel.setSelectedDate(it) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Select Time Slot (visible immediately without scrolling)
            Text(
                text = "2. Select Time Slot",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1A1D),
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))

            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                SlotSelector(
                    slots = availableSlots,
                    selectedSlot = selectedSlot,
                    selectedDateHeading = formattedDateHeading,
                    emptyMessage = if (isTodaySelected) {
                        "Aaj ke sabhi time slots nikal chuke hain. Kripya kal ya aage ki date select karein."
                    } else {
                        "Is date par koi available slot nahi mila. Kripya doosri date try karein."
                    },
                    onSlotSelected = {
                        viewModel.setSelectedSlot(it)
                        validationError = null
                    }
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            if (isMehndiBooking) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.98f)),
                    border = BorderStroke(1.4.dp, HotPinkAccent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = HotPinkAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Mehndi Service Address (Compulsory *)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1A1D)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Mehndi booking ke liye apna complete home / venue address daalna zaroori hai.",
                            fontSize = 12.sp,
                            color = Color(0xFF6B5D62)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = serviceAddress,
                            onValueChange = {
                                viewModel.setServiceAddress(it)
                                validationError = null
                            },
                            label = { Text("Complete Address *") },
                            placeholder = { Text("House No., Gali/Colony, Landmark, City") },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = HotPinkAccent,
                                unfocusedBorderColor = RoseGoldBorder,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mehndi_address_input")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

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
            rightAmountText = "₹${finalTotal.toInt()}",
            originalAmountText = if (discountAmt > 0) "₹${subtotal.toInt()}" else null,
            savingsBadgeText = if (discountAmt > 0 && !appliedPromoCode.isNullOrBlank()) {
                "✓ $appliedPromoCode • Saved ₹${discountAmt.toInt()}"
            } else null,
            idlePrompt = "Slide to Continue  >>>",
            releasePrompt = "Release to Continue ✓",
            onSlideCompleted = {
                val cleanMehndiAddress = viewModel.sanitizeCustomerAddress(serviceAddress)
                when {
                    selectedSlot.isNullOrBlank() -> {
                        validationError = "Please select an available time slot before continuing."
                    }
                    isMehndiBooking && cleanMehndiAddress.length < 8 -> {
                        validationError = "Mehndi booking ke liye apna complete address daalna compulsory hai."
                    }
                    else -> {
                        validationError = null
                        onProceedToSummary()
                    }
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
    parlourName: String = "Khushi Beauty Parlour",
    parlourAddress: String = "Khushi Beauty Parlour, Hathras, Uttar Pradesh",
    parlourMapsUrl: String = "",
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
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
                Spacer(modifier = Modifier.height(12.dp))

                com.example.ui.components.AnimatedGreenSuccessTick(size = 118.dp)

                Spacer(modifier = Modifier.height(14.dp))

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
                        val parsedNotes = remember(booking?.notes) {
                            parseBookingNotesMetadata(booking?.notes.orEmpty())
                        }
                        ConfirmRow("Booking ID", "#${booking?.bookingRef ?: "KB-1001"}", HotPinkAccent)
                        ConfirmRow("Service(s)", booking?.serviceName ?: "Beauty Service")
                        ConfirmRow("Date & Slot", "${booking?.date.orEmpty()} at ${booking?.timeSlot.orEmpty()}", HotPinkAccent)
                        ConfirmRow("Stylist", booking?.staffName ?: "Assigned at Parlour")
                        if (parsedNotes.mehndiAddress.isNotBlank()) {
                            ConfirmRow("Mehndi Address", parsedNotes.mehndiAddress, HotPinkAccent)
                        }
                        if (parsedNotes.hasOfferDiscount) {
                            if (parsedNotes.originalAmount > 0) {
                                ConfirmRow("Original Price", "₹${parsedNotes.originalAmount}")
                            }
                            ConfirmRow("Offer Applied", parsedNotes.offerCodeAndTitle, Color(0xFF2E7D32))
                            ConfirmRow("Discount Saved", "- ₹${parsedNotes.discountAmount}", Color(0xFF2E7D32))
                        }
                        ConfirmRow("Payment", "${booking?.paymentMethod?.name ?: "CASH"} (${booking?.paymentStatus?.name ?: "PENDING"})")
                        if (parsedNotes.upiTransactionRef.isNotBlank()) {
                            ConfirmRow("UPI Ref / UTR", parsedNotes.upiTransactionRef, Color(0xFF2E7D32))
                        }
                        if (parsedNotes.payerUpiId.isNotBlank()) {
                            ConfirmRow("Payer UPI ID", parsedNotes.payerUpiId)
                        }
                        HorizontalDivider(color = RoseGoldBorder.copy(alpha = 0.45f))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(text = "Total Payable", color = Color(0xFF1E1A1D), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (parsedNotes.originalAmount > (booking?.amount?.toInt() ?: 0)) {
                                    Text(
                                        text = "₹${parsedNotes.originalAmount}",
                                        fontSize = 13.sp,
                                        color = Color(0xFF8E8085),
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                                Text(
                                    text = "₹${booking?.amount?.toInt() ?: 0}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 17.sp,
                                    color = if (parsedNotes.hasOfferDiscount) Color(0xFF2E7D32) else HotPinkAccent
                                )
                            }
                        }
                        if (parsedNotes.hasOfferDiscount) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFFE8F5E9),
                                border = BorderStroke(1.dp, Color(0xFF81C784)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("confirmation_offer_savings_banner")
                            ) {
                                Text(
                                    text = "✓ You saved ₹${parsedNotes.discountAmount} with ${parsedNotes.offerCodeAndTitle}!",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1B5E20),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftPinkCreamAlt.copy(alpha = 0.96f)),
                    border = BorderStroke(1.2.dp, RoseGoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = HotPinkAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = parlourName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color(0xFF1E1A1D)
                                )
                                Text(
                                    text = parlourAddress.ifBlank { "Khushi Beauty Parlour, Hathras, Uttar Pradesh" },
                                    fontSize = 12.sp,
                                    color = Color(0xFF6B5D62)
                                )
                            }
                        }
                        Button(
                            onClick = {
                                com.example.notifications.ParlourNotificationHelper.openParlourDirections(
                                    context = context,
                                    parlourName = parlourName,
                                    parlourAddress = parlourAddress,
                                    customMapsUrl = parlourMapsUrl
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("confirmation_directions_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Get Directions on Google Maps",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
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
