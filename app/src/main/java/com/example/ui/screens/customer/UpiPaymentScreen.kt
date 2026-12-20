package com.example.ui.screens.customer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.Booking
import com.example.notifications.ParlourNotificationHelper
import com.example.payments.UPI_PAYMENT_WINDOW_MILLIS
import com.example.payments.UpiPaymentHelper
import com.example.payments.UpiPaymentMode
import com.example.payments.UpiSessionStatus
import com.example.ui.components.AnimatedGreenSuccessTick
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.ParlourViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpiPaymentScreen(
    viewModel: ParlourViewModel,
    onNavigateBack: () -> Unit,
    onPaymentConfirmed: (Booking) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val session by viewModel.upiPaymentSession.collectAsState()

    var selectedMode by remember { mutableStateOf(UpiPaymentMode.QR_CODE) }
    var customerUpiInput by remember(session?.sessionId) { mutableStateOf(session?.customerUpiId.orEmpty()) }
    var upiRequestBanner by remember(session?.sessionId) { mutableStateOf<String?>(null) }
    var localError by remember(session?.sessionId) { mutableStateOf<String?>(null) }
    var remainingMillis by remember(session?.sessionId) {
        mutableLongStateOf(session?.remainingMillis() ?: UPI_PAYMENT_WINDOW_MILLIS)
    }

    BackHandler {
        if (session?.status != UpiSessionStatus.PAID_CONFIRMED) {
            viewModel.clearUpiPaymentSession()
            onNavigateBack()
        }
    }

    // On real UPI SUCCESS: fire instant phone notification, show aesthetic green tick fill, then navigate!
    LaunchedEffect(session?.status, session?.confirmedBooking?.id) {
        val confirmed = session?.confirmedBooking
        if (session?.status == UpiSessionStatus.PAID_CONFIRMED && confirmed != null) {
            ParlourNotificationHelper.showInstantNotification(
                context = context,
                notificationId = (confirmed.id.toInt() and 0x0FFFFFFF) + 5000,
                title = "Payment Successful • Booking Confirmed!",
                message = "₹${confirmed.amount.toInt()} paid via UPI. ${confirmed.serviceName} booked for ${confirmed.date} at ${confirmed.timeSlot} (#${confirmed.bookingRef})."
            )
            delay(1500L)
            onPaymentConfirmed(confirmed)
        }
    }

    // Wall-clock 10-minute countdown ticker (accurate even if customer switches to GPay/PhonePe)
    LaunchedEffect(session?.sessionId, session?.status) {
        val activeSession = session ?: return@LaunchedEffect
        while (activeSession.status == UpiSessionStatus.AWAITING_PAYMENT ||
            activeSession.status == UpiSessionStatus.FAILED_PAYMENT
        ) {
            val left = activeSession.remainingMillis()
            remainingMillis = left
            if (left <= 0L) {
                viewModel.checkAndExpireUpiSessionIfTimedOut()
                break
            }
            delay(1000L)
        }
    }

    // Immediately re-check wall-clock expiry on returning from UPI apps
    DisposableEffect(lifecycleOwner, session?.sessionId) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                session?.let { s ->
                    remainingMillis = s.remainingMillis()
                    if (s.isExpired()) {
                        viewModel.checkAndExpireUpiSessionIfTimedOut()
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Real Android UPI App Intent Launcher (GPay / PhonePe / Paytm / BHIM)
    // Auto-books ONLY when UPI app returns Status=SUCCESS. Failure/cancel NEVER books.
    val upiAppLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val rawResponse = result.data?.getStringExtra("response")
            ?: result.data?.getStringExtra("Status")?.let { "Status=$it" }
        viewModel.handleUpiIntentResult(rawResponse)
    }

    val activeSession = session
    if (activeSession == null) {
        LuxurySalonBackground(modifier = modifier.fillMaxSize()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                Text(
                    text = "No active UPI payment session.",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E1A1D)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onNavigateBack,
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Back to Booking Summary", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    // Aesthetic Green Circle Fill + Right Tick Confirmation State (instant on UPI SUCCESS)
    val confirmedBooking = activeSession.confirmedBooking
    if (activeSession.status == UpiSessionStatus.PAID_CONFIRMED && confirmedBooking != null) {
        LuxurySalonBackground(modifier = modifier.fillMaxSize()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(24.dp)
            ) {
                AnimatedVisibility(
                    visible = true,
                    enter = fadeIn() + scaleIn(initialScale = 0.88f)
                ) {
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, Color(0xFFA5D6A7)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_success_overlay_card")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp)
                        ) {
                            AnimatedGreenSuccessTick(size = 128.dp)
                            Text(
                                text = "Payment Successful!",
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1B5E20),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Booking Confirmed Automatically",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF388E3C),
                                textAlign = TextAlign.Center
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFE8F5E9),
                                border = BorderStroke(1.dp, Color(0xFF81C784))
                            ) {
                                Text(
                                    text = "₹${confirmedBooking.amount.toInt()} PAID • #${confirmedBooking.bookingRef}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1B5E20),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                            Text(
                                text = "${confirmedBooking.serviceName}\n${confirmedBooking.date} • ${confirmedBooking.timeSlot}",
                                fontSize = 13.sp,
                                color = Color(0xFF4A3B40),
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF3F8F4)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = "Notification sent",
                                        tint = Color(0xFF2E7D32),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Confirmation notification sent!",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val qrBitmap = remember(activeSession.upiUri) {
        UpiPaymentHelper.generateQrCodeBitmap(activeSession.upiUri, 640)
    }

    val isExpired = activeSession.status == UpiSessionStatus.FAILED_EXPIRED || remainingMillis <= 0L
    val isProcessing = activeSession.status == UpiSessionStatus.PROCESSING
    val timerProgress = (remainingMillis.toFloat() / UPI_PAYMENT_WINDOW_MILLIS.toFloat()).coerceIn(0f, 1f)
    val timerColor = when {
        isExpired || remainingMillis <= 60_000L -> Color(0xFFC62828)
        remainingMillis <= 120_000L -> Color(0xFFE65100)
        else -> Color(0xFF2E7D32)
    }

    LuxurySalonBackground(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SoftPinkCreamCard.copy(alpha = 0.88f))
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                IconButton(
                    onClick = {
                        viewModel.clearUpiPaymentSession()
                        onNavigateBack()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("upi_payment_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF1E1A1D)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "UPI Payment",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    Text(
                        text = "${activeSession.date} • ${activeSession.timeSlot}",
                        fontSize = 12.sp,
                        color = Color(0xFF7A6D72),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RosePrimary,
                    modifier = Modifier.padding(end = 8.dp)
                ) {
                    Text(
                        text = "₹${activeSession.amount.toInt()}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                // 10-Minute Live Countdown Banner
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isExpired) Color(0xFFFFEBEE) else SoftPinkCreamCard.copy(alpha = 0.98f)
                    ),
                    border = BorderStroke(1.3.dp, if (isExpired) Color(0xFFE53935) else timerColor.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upi_countdown_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (isExpired) Icons.Default.ErrorOutline else Icons.Default.Timer,
                                    contentDescription = "Payment Timer",
                                    tint = timerColor,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isExpired) "Payment Window Expired" else "Complete UPI Payment Within 10 Min",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isExpired) Color(0xFFB71C1C) else Color(0xFF1E1A1D)
                                    )
                                    Text(
                                        text = activeSession.serviceSummary,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF6B5D62),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = timerColor.copy(alpha = 0.14f),
                                modifier = Modifier.testTag("upi_timer_text")
                            ) {
                                Text(
                                    text = if (isExpired) "00:00" else UpiPaymentHelper.formatCountdown(remainingMillis),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = timerColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { if (isExpired) 0f else timerProgress },
                            color = timerColor,
                            trackColor = timerColor.copy(alpha = 0.16f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }

                // PROCESSING state while booking auto-confirms after UPI SUCCESS
                if (isProcessing) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.3.dp, Color(0xFF81C784)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp)
                        ) {
                            CircularProgressIndicator(
                                color = Color(0xFF2E7D32),
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "Payment Verified! Booking Confirm Ho Rahi Hai...",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B5E20),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (isExpired) {
                    // EXPIRED -> Payment Failed State (NO Booking Created)
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, Color(0xFFEF9A9A)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upi_payment_failed_card")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(22.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(68.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFEBEE))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = "Payment Failed",
                                    tint = Color(0xFFC62828),
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                            Text(
                                text = "Payment Failed (Time Expired)",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFB71C1C),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "10 minute ke andar UPI payment complete nahi hua, isliye yeh payment fail ho gaya hai aur booking confirm nahi hui. Naya 10-minute session start karke dobara pay karein.",
                                fontSize = 13.sp,
                                color = Color(0xFF5D4D52),
                                textAlign = TextAlign.Center,
                                lineHeight = 19.sp
                            )
                            Button(
                                onClick = {
                                    localError = null
                                    upiRequestBanner = null
                                    viewModel.retryUpiPaymentSession()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("upi_retry_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Retry UPI Payment (New 10 Min)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.clearUpiPaymentSession()
                                    onNavigateBack()
                                },
                                border = BorderStroke(1.2.dp, RosePrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("upi_back_to_summary_button")
                            ) {
                                Text("Back to Booking Summary", color = RosePrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    // Payment Mode Toggle: [Scan QR Code] | [Your UPI ID]
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        UpiModeTabButton(
                            title = "Scan QR Code",
                            icon = Icons.Default.QrCode2,
                            selected = selectedMode == UpiPaymentMode.QR_CODE,
                            onClick = {
                                selectedMode = UpiPaymentMode.QR_CODE
                                localError = null
                            },
                            testTag = "upi_mode_qr_tab",
                            modifier = Modifier.weight(1f)
                        )
                        UpiModeTabButton(
                            title = "Your UPI ID",
                            icon = Icons.Default.AccountBalanceWallet,
                            selected = selectedMode == UpiPaymentMode.UPI_ID,
                            onClick = {
                                selectedMode = UpiPaymentMode.UPI_ID
                                localError = null
                            },
                            testTag = "upi_mode_vpa_tab",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (selectedMode == UpiPaymentMode.QR_CODE) {
                        // MODE 1: Dynamic Scannable UPI QR Code + Instant Pay via UPI App
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.4.dp, RoseGoldBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upi_qr_card")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(18.dp)
                            ) {
                                Text(
                                    text = "Scan & Pay ₹${activeSession.amount.toInt()}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E1A1D)
                                )
                                Text(
                                    text = "GPay • PhonePe • Paytm • BHIM UPI se pay karein — payment successful hote hi booking automatic confirm ho jayegi.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF7A6D72),
                                    textAlign = TextAlign.Center
                                )

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White,
                                    border = BorderStroke(2.dp, RosePrimary.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .size(230.dp)
                                        .padding(4.dp)
                                        .testTag("upi_qr_image_box")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(10.dp)
                                    ) {
                                        if (qrBitmap != null) {
                                            Image(
                                                bitmap = qrBitmap.asImageBitmap(),
                                                contentDescription = "UPI Payment QR Code for ${activeSession.parlourName}",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Text(
                                                text = "Unable to render QR",
                                                color = Color.Gray,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SoftPinkCreamCard,
                                    border = BorderStroke(1.dp, RoseGoldBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = activeSession.parlourName,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF1E1A1D)
                                            )
                                            Text(
                                                text = "UPI ID: ${activeSession.parlourUpiId}",
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = HotPinkAccent
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                clipboard?.setPrimaryClip(
                                                    ClipData.newPlainText("Parlour UPI ID", activeSession.parlourUpiId)
                                                )
                                                Toast.makeText(context, "Parlour UPI ID copied!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("upi_copy_parlour_id_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy Parlour UPI ID",
                                                tint = RosePrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                // Direct Launch UPI App -> Auto-Books strictly on SUCCESS
                                Button(
                                    onClick = {
                                        if (viewModel.checkAndExpireUpiSessionIfTimedOut()) return@Button
                                        val intent = UpiPaymentHelper.buildUpiIntent(context, activeSession.upiUri)
                                        if (intent != null) {
                                            localError = null
                                            upiAppLauncher.launch(intent)
                                        } else {
                                            localError = "Is phone me koi UPI app install nahi mila. GPay / PhonePe / Paytm install karein aur Pay via UPI App use karein."
                                        }
                                    },
                                    enabled = !isProcessing,
                                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("upi_open_app_button")
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Pay ₹${activeSession.amount.toInt()} via UPI App",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp
                                    )
                                }
                            }
                        }
                    } else {
                        // MODE 2: Customer Enters Their Own UPI ID
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.4.dp, RoseGoldBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upi_vpa_card")
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = "Pay Using Your UPI ID",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E1A1D)
                                )
                                Text(
                                    text = "Apni UPI ID daalein (jaise name@okhdfcbank ya mobile@ybl). UPI app me payment successful hote hi booking automatically confirm ho jayegi.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF6B5D62),
                                    lineHeight = 17.sp
                                )

                                OutlinedTextField(
                                    value = customerUpiInput,
                                    onValueChange = {
                                        customerUpiInput = it.replace(" ", "")
                                        viewModel.updateUpiCustomerVpa(customerUpiInput)
                                        localError = null
                                    },
                                    label = { Text("Enter Your UPI ID") },
                                    placeholder = { Text("e.g. priya@okhdfcbank or 9876543210@ybl") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = RosePrimary,
                                        unfocusedBorderColor = RoseGoldBorder,
                                        focusedContainerColor = Color.White,
                                        unfocusedContainerColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("upi_customer_vpa_input")
                                )

                                val isValidVpa = UpiPaymentHelper.isValidUpiId(customerUpiInput)
                                if (customerUpiInput.isNotBlank()) {
                                    Text(
                                        text = if (isValidVpa) {
                                            "✓ Valid UPI ID format"
                                        } else {
                                            "Sahi format: username@bank (jaise @okaxis, @ybl, @paytm)"
                                        },
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isValidVpa) Color(0xFF2E7D32) else Color(0xFFC62828)
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    listOf("@okhdfcbank", "@okaxis", "@ybl", "@paytm", "@ibl", "@upi").forEach { handle ->
                                        SuggestionChip(
                                            onClick = {
                                                val prefix = customerUpiInput.substringBefore("@").trim()
                                                customerUpiInput = if (prefix.isNotBlank()) "$prefix$handle" else handle
                                                viewModel.updateUpiCustomerVpa(customerUpiInput)
                                                localError = null
                                            },
                                            label = { Text(handle, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold) },
                                            colors = SuggestionChipDefaults.suggestionChipColors(
                                                containerColor = SoftPinkCreamCard,
                                                labelColor = RosePrimary
                                            )
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (viewModel.checkAndExpireUpiSessionIfTimedOut()) return@Button
                                        val cleanVpa = customerUpiInput.trim()
                                        if (!UpiPaymentHelper.isValidUpiId(cleanVpa)) {
                                            localError = "Pehle apni valid UPI ID daalein (jaise name@okhdfcbank ya number@ybl)."
                                            return@Button
                                        }
                                        viewModel.updateUpiCustomerVpa(cleanVpa)
                                        val targetPkg = UpiPaymentHelper.resolveTargetUpiPackage(cleanVpa)
                                        val intent = UpiPaymentHelper.buildUpiIntent(
                                            context = context,
                                            upiUriString = activeSession.upiUri,
                                            preferredPackage = targetPkg
                                        )
                                        if (intent != null) {
                                            localError = null
                                            upiRequestBanner = "₹${activeSession.amount.toInt()} payment request opened for $cleanVpa. Approve payment in your UPI app — success hote hi booking automatically confirm ho jayegi!"
                                            upiAppLauncher.launch(intent)
                                        } else {
                                            localError = "Is phone me UPI app nahi mila. Kripya GPay / PhonePe / Paytm install karein."
                                        }
                                    },
                                    enabled = !isProcessing,
                                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .testTag("upi_send_vpa_request_button")
                                ) {
                                    Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Pay ₹${activeSession.amount.toInt()} via UPI App",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp
                                    )
                                }

                                AnimatedVisibility(visible = !upiRequestBanner.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFE8F5E9),
                                        border = BorderStroke(1.dp, Color(0xFF81C784)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = upiRequestBanner.orEmpty(),
                                            fontSize = 12.sp,
                                            color = Color(0xFF1B5E20),
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Status / Error Feedback Message (strictly shows payment failure if cancelled/failed)
                    val feedbackMsg = localError ?: activeSession.statusMessage.takeIf { it.isNotBlank() }
                    if (!feedbackMsg.isNullOrBlank()) {
                        val isErrorFeedback = localError != null ||
                            activeSession.status == UpiSessionStatus.FAILED_PAYMENT ||
                            feedbackMsg.contains("fail", ignoreCase = true) ||
                            feedbackMsg.contains("cancel", ignoreCase = true) ||
                            feedbackMsg.contains("sahi format", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isErrorFeedback) Color(0xFFFFEBEE) else SoftPinkCreamCard,
                            border = BorderStroke(1.dp, if (isErrorFeedback) Color(0xFFEF9A9A) else RoseGoldBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("upi_status_feedback_banner")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                if (isErrorFeedback) {
                                    Icon(
                                        imageVector = Icons.Default.ErrorOutline,
                                        contentDescription = "Payment Not Completed",
                                        tint = Color(0xFFC62828),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = feedbackMsg,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isErrorFeedback) Color(0xFFB71C1C) else Color(0xFF4A3B40)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = RoseGoldBorder.copy(alpha = 0.4f))
                    Text(
                        text = "Txn Ref: ${activeSession.sessionId} • Auto-confirms only on UPI SUCCESS",
                        fontSize = 11.sp,
                        color = Color(0xFF7D7075),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun UpiModeTabButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) RosePrimary else SoftPinkCreamCard.copy(alpha = 0.95f),
        border = BorderStroke(1.2.dp, if (selected) RosePrimary else RoseGoldBorder),
        modifier = modifier
            .heightIn(min = 50.dp)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) Color.White else RosePrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(7.dp))
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) Color.White else Color(0xFF1E1A1D),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
