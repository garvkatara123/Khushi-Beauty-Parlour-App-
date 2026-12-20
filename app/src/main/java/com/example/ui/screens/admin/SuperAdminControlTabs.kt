package com.example.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.BookingStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentStatus
import com.example.domain.model.UserRole
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SlotAvailableGreen
import com.example.ui.viewmodel.ParlourViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Super Admin Tab 4: Offers Management (Add / Toggle Active / Delete coupons).
 */
@Composable
fun SuperAdminOffersTab(viewModel: ParlourViewModel) {
    val context = LocalContext.current
    val coupons by viewModel.offerCoupons.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Offers & Promo Codes (${coupons.size})", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("super_admin_add_offer_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Offer", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        itemsIndexed(coupons, key = { idx, coupon -> "sa_offer_${coupon.id}_$idx" }) { _, coupon ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF2DCE2)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(14.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = RoseContainer, shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = coupon.code,
                                    color = RosePrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${coupon.discountPercent}% OFF",
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1B5E20),
                                fontSize = 13.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(coupon.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(coupon.description, fontSize = 11.5.sp, color = Color(0xFF7A6D72))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = coupon.isActive,
                            onCheckedChange = { viewModel.toggleCouponActive(coupon.id) },
                            colors = SwitchDefaults.colors(checkedTrackColor = SlotAvailableGreen)
                        )
                        IconButton(
                            onClick = {
                                viewModel.deleteOfferCoupon(coupon.id)
                                Toast.makeText(context, "Removed ${coupon.code}", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Offer", tint = Color(0xFFC62828))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        var code by remember { mutableStateOf("") }
        var title by remember { mutableStateOf("") }
        var discountText by remember { mutableStateOf("15") }
        var desc by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = Color.White,
            title = { Text("Create Promo Offer", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.uppercase(Locale.getDefault()).filter { c -> c.isLetterOrDigit() }.take(12) },
                        label = { Text("Promo Code (e.g. FESTIVE15)") },
                        leadingIcon = { Icon(Icons.Default.LocalOffer, contentDescription = null, tint = RosePrimary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Offer Title") },
                        placeholder = { Text("Festive Glow Discount") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { discountText = it.filter { c -> c.isDigit() }.take(2) },
                        label = { Text("Discount %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pct = discountText.toIntOrNull() ?: 10
                        if (code.length >= 3 && title.isNotBlank()) {
                            viewModel.addOfferCoupon(
                                code = code,
                                title = title.trim(),
                                discountPercent = pct.coerceIn(1, 90),
                                category = "All",
                                validTill = "31 Dec",
                                minSpend = 299.0,
                                description = desc.trim().ifBlank { "$pct% OFF on parlour services" }
                            )
                            Toast.makeText(context, "Offer $code created!", Toast.LENGTH_SHORT).show()
                            showAddDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                ) {
                    Text("Create Offer", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showAddDialog = false }) { Text("Cancel") } }
        )
    }
}

/**
 * Super Admin Tab 5: Reports, Customer Reviews & Audit Log.
 */
@Composable
fun SuperAdminReportsTab(viewModel: ParlourViewModel) {
    val bookings by viewModel.bookings.collectAsState()
    val reviews by viewModel.reviews.collectAsState()
    val auditLogs by viewModel.auditLogs.collectAsState()

    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
    val paidBookings = remember(bookings) { bookings.filter { it.paymentStatus == PaymentStatus.PAID && it.status != BookingStatus.CANCELLED } }
    val totalRevenue = remember(paidBookings) { paidBookings.sumOf { it.amount } }
    val cashRevenue = remember(paidBookings) { paidBookings.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.amount } }
    val upiRevenue = remember(paidBookings) { paidBookings.filter { it.paymentMethod != PaymentMethod.CASH }.sumOf { it.amount } }
    val todayRevenue = remember(paidBookings, todayStr) { paidBookings.filter { it.date == todayStr }.sumOf { it.amount } }
    val completedCount = remember(bookings) { bookings.count { it.status == BookingStatus.COMPLETED } }
    val cancelledCount = remember(bookings) { bookings.count { it.status == BookingStatus.CANCELLED } }

    val topServices = remember(bookings) {
        bookings.filter { it.status != BookingStatus.CANCELLED }
            .groupBy { it.serviceName }
            .map { (name, list) -> Triple(name, list.size, list.sumOf { it.amount }) }
            .sortedByDescending { it.second }
            .take(5)
    }

    val avgRating = remember(reviews) {
        if (reviews.isEmpty()) 0.0 else reviews.map { it.rating }.average()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Revenue & KPI Overview
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF2DCE2)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Business Revenue Report", fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ReportKpiBox("Total Paid", "₹${totalRevenue.toInt()}", Color(0xFFE8F5E9), Color(0xFF1B5E20), Modifier.weight(1f))
                        ReportKpiBox("Today", "₹${todayRevenue.toInt()}", RoseContainer, RosePrimary, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ReportKpiBox("Cash", "₹${cashRevenue.toInt()}", Color(0xFFF3E5F5), Color(0xFF6A1B9A), Modifier.weight(1f))
                        ReportKpiBox("UPI / Online", "₹${upiRevenue.toInt()}", Color(0xFFE3F2FD), Color(0xFF0D47A1), Modifier.weight(1f))
                    }
                    HorizontalDivider(color = Color(0xFFF3E6EA))
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Total Bookings: ${bookings.size}", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Text("Completed: $completedCount", fontSize = 12.5.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.SemiBold)
                        Text("Cancelled: $cancelledCount", fontSize = 12.5.sp, color = Color(0xFFC62828), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Top Services
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF2DCE2)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Top Performing Services", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    if (topServices.isEmpty()) {
                        Text("No service bookings recorded yet.", fontSize = 12.5.sp, color = Color(0xFF7A6D72))
                    } else {
                        topServices.forEach { (name, count, sum) ->
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text("$count bookings • ₹${sum.toInt()}", fontSize = 12.5.sp, color = RosePrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Customer Reviews
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF2DCE2)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Customer Reviews (${reviews.size})", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        if (reviews.isNotEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(String.format(Locale.getDefault(), "%.1f", avgRating), fontWeight = FontWeight.ExtraBold, fontSize = 13.5.sp)
                            }
                        }
                    }
                    if (reviews.isEmpty()) {
                        Text("Customer reviews after completed services will show here.", fontSize = 12.5.sp, color = Color(0xFF7A6D72))
                    } else {
                        reviews.take(12).forEach { rev ->
                            val isGoogleReview = rev.reviewSource.contains("Google", ignoreCase = true)
                            val reviewPhotoBitmap = remember(rev.photoBase64) {
                                decodeBase64ToImageBitmap(rev.photoBase64)
                            }
                            Surface(color = Color(0xFFFAF7F8), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                            Text(rev.customerName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = if (isGoogleReview) Color(0xFFE3F2FD) else RoseContainer
                                            ) {
                                                Text(
                                                    text = if (isGoogleReview) "Google Business" else "App Review",
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isGoogleReview) Color(0xFF1565C0) else RosePrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text("${rev.rating} ★", color = Color(0xFFE65100), fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp)
                                    }
                                    Text("${rev.serviceName} (${rev.staffName})", fontSize = 11.5.sp, color = RosePrimary)
                                    if (rev.comment.isNotBlank()) {
                                        Text("\"${rev.comment}\"", fontSize = 12.sp, color = Color(0xFF3E3539))
                                    }
                                    if (reviewPhotoBitmap != null) {
                                        Image(
                                            bitmap = reviewPhotoBitmap,
                                            contentDescription = "Customer review photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(140.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Audit Log
        item {
            Text("Recent Audit Log (${auditLogs.size})", fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
        itemsIndexed(auditLogs.take(20), key = { idx, log -> "sa_log_${log.id}_$idx" }) { _, log ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFF2DCE2)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(log.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(log.actorRole, fontSize = 11.sp, color = RosePrimary, fontWeight = FontWeight.SemiBold)
                    }
                    Text(log.details, fontSize = 12.sp, color = Color(0xFF5A5255))
                    Text(log.timestamp, fontSize = 10.5.sp, color = Color(0xFF8C8084))
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ReportKpiBox(label: String, value: String, bg: Color, fg: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = bg, modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, fontSize = 11.sp, color = fg.copy(alpha = 0.85f))
            Text(value, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = fg)
        }
    }
}

/**
 * Super Admin Tab 6: Parlour Settings + Admin (Mummy) Access Control & PINs.
 */
@Composable
fun SuperAdminSettingsAccessTab(viewModel: ParlourViewModel) {
    val context = LocalContext.current
    val settings by viewModel.parlourSettings.collectAsState()

    var parlourName by remember(settings.parlourName) { mutableStateOf(settings.parlourName) }
    var businessHours by remember(settings.businessHours) { mutableStateOf(settings.businessHours) }
    var whatsappNumber by remember(settings.whatsappNumber) { mutableStateOf(settings.whatsappNumber) }

    var isSimpleAdminEnabled by remember(settings.isSimpleAdminEnabled) { mutableStateOf(settings.isSimpleAdminEnabled) }
    var isPinTestingEnabled by remember(settings.isPinTestingEnabled) { mutableStateOf(settings.isPinTestingEnabled) }
    var simpleAdminName by remember(settings.simpleAdminName) { mutableStateOf(settings.simpleAdminName) }
    var allowAdminCancel by remember(settings.allowAdminCancelBooking) { mutableStateOf(settings.allowAdminCancelBooking) }
    var allowAdminPayment by remember(settings.allowAdminCollectPayment) { mutableStateOf(settings.allowAdminCollectPayment) }

    var superAdminPhone by remember(settings.superAdminLoginPhone) { mutableStateOf(settings.superAdminLoginPhone) }
    var superAdminPassword by remember { mutableStateOf("") }
    var adminPhone by remember(settings.adminLoginPhone) { mutableStateOf(settings.adminLoginPhone) }
    var adminPassword by remember { mutableStateOf("") }

    var ownerPin by remember(settings.ownerPin) { mutableStateOf(settings.ownerPin) }
    var staffPin by remember(settings.staffPin) { mutableStateOf(settings.staffPin) }
    var superAdminPin by remember(settings.superAdminPin) { mutableStateOf(settings.superAdminPin) }
    var adminEmailsText by remember(settings.adminEmails) {
        mutableStateOf(settings.adminEmails.joinToString(", "))
    }
    var parlourUpiId by remember(settings.parlourUpiId) {
        mutableStateOf(settings.parlourUpiId)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Card 0: Portal Login Security — Phone + Password Credentials & Testing PIN Kill Switch
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.3.dp, RosePrimary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("super_admin_portal_security_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Portal Security (Phone + Password)", fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Testing PIN Kill Switch
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isPinTestingEnabled) Color(0xFFFFF8E1) else Color(0xFFE8F5E9),
                        border = BorderStroke(
                            1.dp,
                            if (isPinTestingEnabled) Color(0xFFFFE082) else Color(0xFFA5D6A7)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPinTestingEnabled) "Testing PIN Login: ON" else "Testing PIN Login: OFF (Secured)",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = if (isPinTestingEnabled) Color(0xFFE65100) else Color(0xFF1B5E20)
                                )
                                Text(
                                    text = if (isPinTestingEnabled) {
                                        "Turn OFF before launching to customers so nobody can guess portal PINs."
                                    } else {
                                        "PIN login is hidden & blocked. Only Phone + Password works (5-attempt lockout active)."
                                    },
                                    fontSize = 11.5.sp,
                                    color = Color(0xFF5A5255)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = isPinTestingEnabled,
                                onCheckedChange = { enabled ->
                                    isPinTestingEnabled = enabled
                                    viewModel.setPinTestingEnabled(enabled)
                                    Toast.makeText(
                                        context,
                                        if (enabled) "Testing PIN enabled" else "Testing PIN disabled — Phone + Password only!",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                colors = SwitchDefaults.colors(
                                    checkedTrackColor = Color(0xFFFFA000),
                                    uncheckedTrackColor = SlotAvailableGreen.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.testTag("toggle_pin_testing_enabled")
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF3E6EA))

                    // Super Admin Phone + Password Setup
                    Text(
                        text = if (settings.superAdminPasswordHash.isNotBlank()) {
                            "Super Admin Login (Configured: +91 ${settings.superAdminLoginPhone})"
                        } else {
                            "Super Admin Login (Not set yet)"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (settings.superAdminPasswordHash.isNotBlank()) Color(0xFF1B5E20) else Color(0xFF1E1A1D)
                    )
                    OutlinedTextField(
                        value = superAdminPhone,
                        onValueChange = { superAdminPhone = it.filter { c -> c.isDigit() }.take(10) },
                        label = { Text("Super Admin 10-Digit Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_admin_phone_cred_input")
                    )
                    OutlinedTextField(
                        value = superAdminPassword,
                        onValueChange = { superAdminPassword = it },
                        label = { Text("New Super Admin Password (min 6 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("super_admin_pass_cred_input")
                    )
                    Button(
                        onClick = {
                            val res = viewModel.savePortalCredentials(
                                role = UserRole.ADMIN,
                                phone = superAdminPhone,
                                newPassword = superAdminPassword,
                                actorRole = "Super Admin"
                            )
                            res.fold(
                                onSuccess = {
                                    superAdminPassword = ""
                                    Toast.makeText(context, "Super Admin Phone + Password saved!", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = {
                                    Toast.makeText(context, it.message ?: "Invalid credentials", Toast.LENGTH_SHORT).show()
                                }
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1A1D)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_super_admin_creds_button")
                    ) {
                        Text("Save Super Admin Phone + Password", fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider(color = Color(0xFFF3E6EA))

                    // Admin (Mummy) Phone + Password Setup
                    Text(
                        text = if (settings.adminPasswordHash.isNotBlank()) {
                            "${settings.simpleAdminName} Login (Configured: +91 ${settings.adminLoginPhone})"
                        } else {
                            "${settings.simpleAdminName} Login (Not set yet)"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (settings.adminPasswordHash.isNotBlank()) Color(0xFF1B5E20) else Color(0xFF1E1A1D)
                    )
                    OutlinedTextField(
                        value = adminPhone,
                        onValueChange = { adminPhone = it.filter { c -> c.isDigit() }.take(10) },
                        label = { Text("Admin (Mummy) 10-Digit Phone") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_phone_cred_input")
                    )
                    OutlinedTextField(
                        value = adminPassword,
                        onValueChange = { adminPassword = it },
                        label = { Text("New Admin Password (min 6 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pass_cred_input")
                    )
                    Button(
                        onClick = {
                            val res = viewModel.savePortalCredentials(
                                role = UserRole.SALON_OWNER,
                                phone = adminPhone,
                                newPassword = adminPassword,
                                actorRole = "Super Admin"
                            )
                            res.fold(
                                onSuccess = {
                                    adminPassword = ""
                                    Toast.makeText(context, "Admin Phone + Password saved!", Toast.LENGTH_SHORT).show()
                                },
                                onFailure = {
                                    Toast.makeText(context, it.message ?: "Invalid credentials", Toast.LENGTH_SHORT).show()
                                }
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_admin_creds_button")
                    ) {
                        Text("Save Admin (Mummy) Phone + Password", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Card 1: Admin (Mummy) Access Control
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.2.dp, Color(0xFFF3C7D5)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("super_admin_access_control_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Security, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Admin (Mummy) Access Control", fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Simple Admin Login", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Text("Turn off to pause Admin panel access anytime", fontSize = 11.5.sp, color = Color(0xFF7A6D72))
                        }
                        Switch(
                            checked = isSimpleAdminEnabled,
                            onCheckedChange = { isSimpleAdminEnabled = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = SlotAvailableGreen),
                            modifier = Modifier.testTag("toggle_simple_admin_enabled")
                        )
                    }

                    OutlinedTextField(
                        value = simpleAdminName,
                        onValueChange = { simpleAdminName = it },
                        label = { Text("Simple Admin Label") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Admin to Cancel Bookings", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = allowAdminCancel,
                            onCheckedChange = { allowAdminCancel = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = RosePrimary)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Admin to Collect Cash/UPI", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = allowAdminPayment,
                            onCheckedChange = { allowAdminPayment = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = RosePrimary)
                        )
                    }

                    if (isPinTestingEnabled) {
                        HorizontalDivider(color = Color(0xFFF3E6EA))
                        Text("Testing PINs (Temporary)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ownerPin,
                                onValueChange = { ownerPin = it.filter { c -> c.isDigit() }.take(6) },
                                label = { Text("Admin PIN") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = staffPin,
                                onValueChange = { staffPin = it.filter { c -> c.isDigit() }.take(6) },
                                label = { Text("Staff PIN") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = superAdminPin,
                                onValueChange = { superAdminPin = it.filter { c -> c.isDigit() }.take(6) },
                                label = { Text("Super PIN") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF3E6EA))
                    Text("Authorized Admin Google Emails (Live Sync)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = adminEmailsText,
                        onValueChange = { adminEmailsText = it },
                        label = { Text("Admin Emails (comma separated)") },
                        placeholder = { Text("kataragarv388@gmail.com, seemakatarasbd@gmail.com") },
                        supportingText = {
                            Text(
                                text = "Add Mummy's Gmail here so Admin device receives live bookings & can edit services/prices.",
                                fontSize = 11.sp
                            )
                        },
                        maxLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_emails_input")
                    )

                    Button(
                        onClick = {
                            val parsedEmails = adminEmailsText
                                .split(",", ";", "\n")
                                .map { it.trim().lowercase(Locale.US) }
                                .filter { it.contains("@") && it.length >= 5 }
                                .distinct()
                            viewModel.updateAdminAccessSettings(
                                isSimpleAdminEnabled = isSimpleAdminEnabled,
                                simpleAdminName = simpleAdminName,
                                ownerPin = ownerPin,
                                staffPin = staffPin,
                                superAdminPin = superAdminPin,
                                allowAdminCancelBooking = allowAdminCancel,
                                allowAdminCollectPayment = allowAdminPayment,
                                adminEmails = parsedEmails,
                                isPinTestingEnabled = isPinTestingEnabled
                            )
                            Toast.makeText(context, "Admin access & security settings saved!", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_admin_access_button")
                    ) {
                        Text("Save Access & Security Settings", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Card 2: Parlour Business Settings
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF2DCE2)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Parlour Details & Business Hours", fontSize = 15.5.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = parlourName,
                        onValueChange = { parlourName = it },
                        label = { Text("Parlour Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = businessHours,
                        onValueChange = { businessHours = it },
                        label = { Text("Business Hours") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = whatsappNumber,
                        onValueChange = { whatsappNumber = it },
                        label = { Text("WhatsApp / Call Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = parlourUpiId,
                        onValueChange = { parlourUpiId = it.replace(" ", "") },
                        label = { Text("Parlour Receiving UPI ID (for QR & UPI Pay)") },
                        placeholder = { Text("e.g. khushiparlour@okhdfcbank or 9410448040@ybl") },
                        supportingText = {
                            Text(
                                text = "Customers ke QR code aur UPI payments isi UPI ID par aayenge.",
                                fontSize = 11.sp
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("parlour_upi_id_input")
                    )
                    Button(
                        onClick = {
                            val cleanUpi = parlourUpiId.trim()
                            if (cleanUpi.isNotBlank() && !com.example.payments.UpiPaymentHelper.isValidUpiId(cleanUpi)) {
                                Toast.makeText(context, "Valid UPI ID daalein (jaise name@okhdfcbank)", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            viewModel.updateParlourSettings(
                                parlourName = parlourName,
                                businessHours = businessHours,
                                whatsappNumber = whatsappNumber,
                                staffPin = staffPin,
                                ownerPin = ownerPin,
                                parlourUpiId = cleanUpi
                            )
                            Toast.makeText(context, "Parlour settings & UPI ID updated!", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E1A1D)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_parlour_settings_button")
                    ) {
                        Text("Save Parlour Settings", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Card 2b: Customer App Download QR Code (Printable & Shareable)
        item {
            com.example.ui.components.AppDownloadQrSettingsCard(
                viewModel = viewModel
            )
        }

        // Card 3: Google Business Profile, Fixed Parlour Map Address & Review Integration
        item {
            GoogleBusinessProfileIntegrationCard(
                viewModel = viewModel,
                actorRole = "Super Admin"
            )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
