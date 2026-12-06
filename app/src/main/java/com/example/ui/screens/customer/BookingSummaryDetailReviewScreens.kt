package com.example.ui.screens.customer

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import com.example.domain.model.parseBookingNotesMetadata
import com.example.notifications.ParlourNotificationHelper
import com.example.ui.components.CloudSyncBanner
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.components.SlideActionBar
import com.example.ui.screens.admin.compressPhotoUriToBase64
import com.example.ui.screens.admin.decodeBase64ToImageBitmap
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
    onProceedToUpiPayment: () -> Unit = {},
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
    val serviceAddress by viewModel.serviceAddress.collectAsState()
    val promoCodeInput by viewModel.promoCodeInput.collectAsState()
    val appliedPromoCode by viewModel.appliedPromoCode.collectAsState()
    val promoFeedback by viewModel.promoFeedback.collectAsState()
    val offerCoupons by viewModel.offerCoupons.collectAsState()
    val selectedPaymentMethod by viewModel.selectedPaymentMethod.collectAsState()
    val bookingState by viewModel.bookingUiState.collectAsState()

    val isMehndiBooking = viewModel.isMehndiBooking(servicesToBook)
    var localAddressError by remember { mutableStateOf<String?>(null) }

    val chosenStaffName = remember(selectedStaffId, staffList) {
        staffList.firstOrNull { it.id == selectedStaffId }?.fullName ?: "Any Available Stylist"
    }
    val activeOffers = remember(offerCoupons) { offerCoupons.filter { it.isActive } }

    LaunchedEffect(isMehndiBooking) {
        if (isMehndiBooking) {
            viewModel.prefillServiceAddressFromProfile()
        }
    }

    LaunchedEffect(bookingState) {
        if (bookingState is BookingUiState.Success) {
            onBookingConfirmed((bookingState as BookingUiState.Success).booking)
        }
    }

    val subtotal = servicesToBook.sumOf { it.price }
    val totalDuration = servicesToBook.sumOf { it.durationMinutes }
    val appliedOffer = viewModel.getAppliedOffer(appliedPromoCode, offerCoupons)
    val discountPct = viewModel.getAppliedDiscountPercent(appliedPromoCode, offerCoupons)
    val discountAmt = viewModel.calculateDiscountAmount(subtotal, appliedPromoCode, offerCoupons)
    val finalTotal = (subtotal - discountAmt).coerceAtLeast(0.0)
    val isCurrentCodeApplied = !appliedPromoCode.isNullOrBlank() &&
        promoCodeInput.trim().equals(appliedPromoCode, ignoreCase = true)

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

            if (isMehndiBooking) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.98f)),
                    border = BorderStroke(1.4.dp, HotPinkAccent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Mehndi Service Address (Compulsory *)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1A1D)
                            )
                        }
                        OutlinedTextField(
                            value = serviceAddress,
                            onValueChange = {
                                viewModel.setServiceAddress(it)
                                localAddressError = null
                            },
                            label = { Text("Complete Home / Venue Address *") },
                            placeholder = { Text("House No., Street, Landmark, City") },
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
                                .testTag("summary_mehndi_address_input")
                        )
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
                                    leadingIcon = if (isApplied) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Applied",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    label = {
                                        Text(
                                            text = if (isApplied) "${offer.code} • Applied" else "${offer.code} (${offer.discountPercent}% OFF)",
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isApplied) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(0xFF2E7D32),
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("summary_offer_chip_${offer.code}")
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
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCurrentCodeApplied) Color(0xFF2E7D32) else RosePrimary,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("summary_apply_promo_button")
                        ) {
                            if (isCurrentCodeApplied) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Applied",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Applied", fontWeight = FontWeight.Bold)
                            } else {
                                Text("Apply", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    if (!appliedPromoCode.isNullOrBlank() && discountAmt > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFE8F5E9),
                            border = BorderStroke(1.dp, Color(0xFF81C784)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("summary_applied_offer_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "✓ ${appliedPromoCode} Applied • ₹${discountAmt.toInt()} OFF!",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF1B5E20)
                                    )
                                    Text(
                                        text = appliedOffer?.title?.takeIf { it.isNotBlank() }
                                            ?: "$discountPct% instant discount applied on total",
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                                TextButton(onClick = { viewModel.removePromoCode() }) {
                                    Text("Remove", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                                }
                            }
                        }
                    } else {
                        promoFeedback?.let { (success, message) ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = message,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (success) Color(0xFF2E7D32) else Color(0xFFC62828),
                                modifier = Modifier.fillMaxWidth()
                            )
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
                                Column {
                                    Text(text = label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E1A1D))
                                    if (method == PaymentMethod.UPI) {
                                        Text(
                                            text = "QR Code scan karein ya UPI ID se pay karein • 10 min timer",
                                            fontSize = 11.sp,
                                            color = Color(0xFF7A6D72)
                                        )
                                    }
                                }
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
                    if (discountAmt > 0 && !appliedPromoCode.isNullOrBlank()) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Offer Discount ($appliedPromoCode • $discountPct% OFF)",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D32)
                                )
                                appliedOffer?.title?.takeIf { it.isNotBlank() }?.let { title ->
                                    Text(
                                        text = title,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF388E3C)
                                    )
                                }
                            }
                            Text("- ₹${discountAmt.toInt()}", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF2E7D32))
                        }
                    }
                    HorizontalDivider(color = Color(0xFFF0E4E8))
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Total Payable", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1E1A1D))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (discountAmt > 0) {
                                Text(
                                    text = "₹${subtotal.toInt()}",
                                    fontSize = 13.5.sp,
                                    color = Color(0xFF8E8085),
                                    textDecoration = TextDecoration.LineThrough
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = "₹${finalTotal.toInt()}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (discountAmt > 0) Color(0xFF2E7D32) else RosePrimary
                            )
                        }
                    }
                }
            }

            val activeError = localAddressError ?: (bookingState as? BookingUiState.Error)?.message
            if (!activeError.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = activeError,
                    color = Color(0xFFC62828),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )
            }
        }

        val isUpiSelected = selectedPaymentMethod == PaymentMethod.UPI
        // Sticky Bottom Slide to Confirm Booking / Pay via UPI
        SlideActionBar(
            leftSummaryText = "Total Payable",
            rightAmountText = "₹${finalTotal.toInt()}",
            originalAmountText = if (discountAmt > 0) "₹${subtotal.toInt()}" else null,
            savingsBadgeText = if (discountAmt > 0 && !appliedPromoCode.isNullOrBlank()) {
                "✓ $appliedPromoCode • Saved ₹${discountAmt.toInt()}"
            } else null,
            idlePrompt = if (isUpiSelected) "Slide to Pay via UPI  >>>" else "Slide to Confirm Booking  >>>",
            releasePrompt = if (isUpiSelected) "Release to Pay via UPI ✓" else "Release to Confirm ✓",
            onSlideCompleted = {
                val cleanMehndiAddress = viewModel.sanitizeCustomerAddress(serviceAddress)
                if (isMehndiBooking && cleanMehndiAddress.length < 8) {
                    localAddressError = "Mehndi booking ke liye apna complete address daalna compulsory hai."
                } else {
                    localAddressError = null
                    if (isUpiSelected) {
                        if (viewModel.startUpiPaymentSession()) {
                            onProceedToUpiPayment()
                        }
                    } else {
                        viewModel.confirmBooking()
                    }
                }
            },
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

                    val parsedNotes = remember(booking.notes) { parseBookingNotesMetadata(booking.notes) }

                    DetailRow(label = "Services", value = booking.serviceName)
                    DetailRow(label = "Date", value = booking.date)
                    DetailRow(label = "Time Slot", value = booking.timeSlot)
                    DetailRow(label = "Stylist", value = booking.staffName)
                    DetailRow(label = "Duration", value = "${booking.serviceDurationMinutes} mins")
                    if (parsedNotes.mehndiAddress.isNotBlank()) {
                        DetailRow(label = "Mehndi Address", value = parsedNotes.mehndiAddress)
                    }
                    DetailRow(
                        label = "Payment",
                        value = "${booking.paymentMethod.name} (${booking.paymentStatus.name})"
                    )
                    if (parsedNotes.upiTransactionRef.isNotBlank()) {
                        DetailRow(label = "UPI Ref / UTR", value = parsedNotes.upiTransactionRef)
                    }
                    if (parsedNotes.payerUpiId.isNotBlank()) {
                        DetailRow(label = "Payer UPI ID", value = parsedNotes.payerUpiId)
                    }
                    if (parsedNotes.customerNotes.isNotBlank()) {
                        DetailRow(label = "Notes", value = parsedNotes.customerNotes)
                    }

                    if (parsedNotes.hasOfferDiscount) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFE8F5E9),
                            border = BorderStroke(1.dp, Color(0xFF81C784)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_offer_discount_box")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.LocalOffer,
                                        contentDescription = null,
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Offer Discount Applied",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF1B5E20)
                                    )
                                }
                                Text(
                                    text = "Offer: ${parsedNotes.offerCodeAndTitle}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF2E7D32)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (parsedNotes.originalAmount > 0) {
                                            "Original Price: ₹${parsedNotes.originalAmount}"
                                        } else {
                                            "Discount Received"
                                        },
                                        fontSize = 12.sp,
                                        color = Color(0xFF2E7D32)
                                    )
                                    Text(
                                        text = "Saved ₹${parsedNotes.discountAmount}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF1B5E20)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF3E6EA))

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Total Amount", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (parsedNotes.originalAmount > booking.amount.toInt()) {
                                Text(
                                    text = "₹${parsedNotes.originalAmount}",
                                    fontSize = 14.sp,
                                    color = Color(0xFF8E8085),
                                    textDecoration = TextDecoration.LineThrough
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = "₹${booking.amount.toInt()}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (parsedNotes.hasOfferDiscount) Color(0xFF2E7D32) else RosePrimary
                            )
                        }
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
                            val reviewPhotoBitmap = remember(existingReview.photoBase64) {
                                decodeBase64ToImageBitmap(existingReview.photoBase64)
                            }
                            if (reviewPhotoBitmap != null) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Image(
                                    bitmap = reviewPhotoBitmap,
                                    contentDescription = "Customer review photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }
                        }
                    }
                }
            }

            // Parlour Directions & Contact Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(parlourSettings.parlourName, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color(0xFF1E1A1D))
                            Text(
                                text = parlourSettings.parlourAddress.ifBlank { "Khushi Beauty Parlour, Hathras, Uttar Pradesh" },
                                fontSize = 11.5.sp,
                                color = Color(0xFF6B5D62)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            ParlourNotificationHelper.openParlourDirections(
                                context = context,
                                parlourName = parlourSettings.parlourName,
                                parlourAddress = parlourSettings.parlourAddress,
                                customMapsUrl = parlourSettings.parlourMapsUrl
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("detail_directions_button")
                    ) {
                        Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Get Directions to Parlour", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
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
    val cloudEmail by viewModel.cloudUserEmail.collectAsState()

    var fullName by remember(customer?.id) {
        mutableStateOf(customer?.fullName.orEmpty())
    }
    var phone by remember(customer?.id) {
        mutableStateOf(customer?.phone.orEmpty().filter { it.isDigit() }.takeLast(10))
    }
    var email by remember(customer?.id) {
        mutableStateOf(
            customer?.email?.takeIf { it.isNotBlank() }
                ?: cloudEmail.orEmpty()
        )
    }
    var address by remember(customer?.id) {
        mutableStateOf(viewModel.sanitizeCustomerAddress(customer?.address.orEmpty()))
    }
    var dob by remember(customer?.id) { mutableStateOf(customer?.dateOfBirth.orEmpty()) }
    var gender by remember(customer?.id) { mutableStateOf(customer?.gender?.ifBlank { "Female" } ?: "Female") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Keep fields populated if customer/cloud profile finishes syncing after screen opens
    LaunchedEffect(customer, cloudEmail) {
        if (fullName.isBlank() && !customer?.fullName.isNullOrBlank()) {
            fullName = customer?.fullName.orEmpty()
        }
        if (phone.isBlank() && !customer?.phone.isNullOrBlank()) {
            phone = customer?.phone.orEmpty().filter { it.isDigit() }.takeLast(10)
        }
        if (email.isBlank()) {
            val loadedEmail = customer?.email?.takeIf { it.isNotBlank() } ?: cloudEmail.orEmpty()
            if (loadedEmail.isNotBlank()) email = loadedEmail
        }
        if (address.isBlank()) {
            val cleanAddr = viewModel.sanitizeCustomerAddress(customer?.address.orEmpty())
            if (cleanAddr.isNotBlank()) address = cleanAddr
        }
    }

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
                    Text(
                        text = "Name, Mobile Number aur Email teeno compulsory hain (*)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HotPinkAccent
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; errorMsg = null },
                        label = { Text("Full Name *") },
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, tint = RosePrimary)
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_edit_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { raw ->
                            phone = raw.filter { it.isDigit() }.take(10)
                            errorMsg = null
                        },
                        label = { Text("10-Digit Mobile Number *") },
                        prefix = { Text("+91 ", fontWeight = FontWeight.Bold) },
                        leadingIcon = {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = RosePrimary)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_edit_phone_input")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; errorMsg = null },
                        label = { Text("Email Address *") },
                        placeholder = { Text("e.g. priya@gmail.com") },
                        leadingIcon = {
                            Icon(Icons.Default.Email, contentDescription = null, tint = RosePrimary)
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_edit_email_input")
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it; errorMsg = null },
                        label = { Text("Home Address (Optional — compulsory for Mehndi)") },
                        placeholder = { Text("House No., Colony, City") },
                        leadingIcon = {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = RosePrimary)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_edit_address_input")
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
                        Text(errorMsg.orEmpty(), color = Color(0xFFC62828), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            val cleanName = fullName.trim()
                            val cleanPhone = phone.filter { it.isDigit() }
                            val cleanEmail = email.trim()
                            val cleanAddress = viewModel.sanitizeCustomerAddress(address)

                            if (cleanName.length < 2) {
                                errorMsg = "Please enter your full name (at least 2 letters)."
                                return@Button
                            }
                            if (cleanPhone.length != 10) {
                                errorMsg = "Please enter a valid 10-digit mobile number."
                                return@Button
                            }
                            if (!viewModel.isValidCustomerEmail(cleanEmail)) {
                                errorMsg = "Please enter a valid email address (e.g. name@gmail.com)."
                                return@Button
                            }

                            val formattedPhone = "+91 ${cleanPhone.substring(0, 5)} ${cleanPhone.substring(5)}"
                            val cust = customer
                            if (cust != null && cust.id > 0L) {
                                viewModel.updateCustomerProfile(
                                    id = cust.id,
                                    name = cleanName,
                                    email = cleanEmail,
                                    phone = formattedPhone,
                                    address = cleanAddress,
                                    gender = gender,
                                    dob = dob.trim()
                                )
                            } else {
                                viewModel.completeFirstTimeCustomerName(cleanPhone, cleanName, cleanEmail)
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
    val parlourSettings by viewModel.parlourSettings.collectAsState()
    val booking = remember(bookings, bookingId) {
        bookings.firstOrNull { it.id == bookingId }
    }

    var selectedRating by remember { mutableIntStateOf(5) }
    var selectedTags by remember { mutableStateOf(setOf("Great Results")) }
    var commentInput by remember { mutableStateOf("") }
    var optionalPhotoBase64 by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = compressPhotoUriToBase64(context, uri)
            if (!encoded.isNullOrBlank()) {
                optionalPhotoBase64 = encoded
                Toast.makeText(context, "Service photo attached!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not read selected photo.", Toast.LENGTH_SHORT).show()
            }
        }
    }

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

                    Spacer(modifier = Modifier.height(14.dp))

                    // Optional Service Photo Upload (Zero-Permission Android Photo Picker)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, RoseGoldBorder.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "Add Service Photo (Optional)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1A1D)
                            )
                            Text(
                                text = "Apne makeover, mehndi ya hairstyle ki photo review ke sath attach kar sakte hain.",
                                fontSize = 11.5.sp,
                                color = Color(0xFF6B5D62)
                            )
                            val previewBitmap = remember(optionalPhotoBase64) {
                                decodeBase64ToImageBitmap(optionalPhotoBase64)
                            }
                            if (previewBitmap != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                ) {
                                    Image(
                                        bitmap = previewBitmap,
                                        contentDescription = "Selected review photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xCC000000),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(36.dp)
                                    ) {
                                        IconButton(
                                            onClick = { optionalPhotoBase64 = "" },
                                            modifier = Modifier.testTag("review_remove_photo_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Remove photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.1.dp, HotPinkAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("review_add_photo_button")
                            ) {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (optionalPhotoBase64.isBlank()) "Attach Photo (Optional)" else "Change Photo",
                                    color = HotPinkAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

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
                                comment = commentInput,
                                photoBase64 = optionalPhotoBase64
                            )
                            res.fold(
                                onSuccess = { submittedReview ->
                                    val googleTarget = parlourSettings.googleReviewUrl.ifBlank {
                                        parlourSettings.googleBusinessProfileUrl
                                    }
                                    if (googleTarget.isNotBlank()) {
                                        val launched = ParlourNotificationHelper.forwardReviewDirectlyToGoogleBusiness(
                                            context = context,
                                            reviewUrl = googleTarget,
                                            customerName = submittedReview.customerName,
                                            rating = submittedReview.rating,
                                            serviceName = submittedReview.serviceName,
                                            tags = submittedReview.tags,
                                            comment = submittedReview.comment
                                        )
                                        Toast.makeText(
                                            context,
                                            if (launched) {
                                                "Review saved & forwarded to Google Business (name & review copied)!"
                                            } else {
                                                "Thank you for your review!"
                                            },
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } else {
                                        Toast.makeText(context, "Thank you for your review!", Toast.LENGTH_SHORT).show()
                                    }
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
