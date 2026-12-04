package com.example.ui.screens.customer

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import com.example.R
import com.example.domain.model.BookingStatus
import com.example.domain.model.UserRole
import com.example.notifications.ParlourNotificationHelper
import com.example.ui.components.CloudSyncBanner
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.screens.admin.decodeBase64ToImageBitmap
import com.example.ui.screens.auth.PortalRoleLoginDialog
import com.example.ui.theme.DeepRoseOfferEnd
import com.example.ui.theme.DeepRoseOfferStart
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamAlt
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.ParlourViewModel

/**
 * Customer Profile Screen -> [10. Profile Edit], My Bookings, Contact Parlour, Logout,
 * and discreet Staff / Admin / Super Admin Portal Login.
 * Zero AI, zero Shop, zero Rewards clutter.
 */
@Composable
fun CustomerProfileScreen(
    viewModel: ParlourViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToProfileEdit: () -> Unit,
    onNavigateToBookings: () -> Unit,
    onLogout: () -> Unit,
    onPortalAuthenticated: (UserRole) -> Unit,
    onNavigateToAboutParlour: () -> Unit = {},
    onNavigateToParlourGallery: () -> Unit = {},
    onNavigateToReview: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customer by viewModel.currentCustomer.collectAsState()
    val cloudEmail by viewModel.cloudUserEmail.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val reviews by viewModel.reviews.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()
    val galleryPhotos by viewModel.galleryPhotos.collectAsState()

    var showPortalDialog by remember { mutableStateOf(false) }
    var showReviewsDialog by remember { mutableStateOf(false) }

    val displayName = customer?.fullName?.takeIf { it.isNotBlank() } ?: "Customer"
    val displayPhone = customer?.phone?.takeIf { it.isNotBlank() } ?: "Not added"
    val displayEmail = customer?.email?.takeIf { it.isNotBlank() }
        ?: cloudEmail?.takeIf { it.isNotBlank() }
        ?: ""
    val displayAddress = viewModel.sanitizeCustomerAddress(customer?.address.orEmpty())
    val cleanDial = parlourSettings.whatsappNumber.replace(" ", "").replace("-", "")
    val waDigits = cleanDial.filter { it.isDigit() }.ifBlank { "919410448040" }

    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
        // Transparent Header so Blush Pink + Peach & Top-Right Pink Roses glow behind title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Transparent)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = SoftPinkCreamCard.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, RoseGoldBorder),
                modifier = Modifier.size(44.dp)
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = HotPinkAccent)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text("My Profile", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF23191E))
                Text(parlourSettings.parlourName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = HotPinkAccent)
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Luxury Floral Profile Summary Card (Soft Pink + Cream with Rose Gold Border & Deep Rose Banner)
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.4.dp, RoseGoldBorder),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Deep Rose Pink + Pink Roses Hero Banner Strip with Centered Avatar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(114.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_offer_rose_card),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                DeepRoseOfferStart.copy(alpha = 0.72f),
                                                DeepRoseOfferEnd.copy(alpha = 0.42f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = SoftPinkCreamAlt,
                            border = BorderStroke(2.5.dp, RoseGoldBorder),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(78.dp)
                                .align(Alignment.BottomCenter)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = HotPinkAccent,
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)
                    ) {
                        Text(displayName, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF23191E))
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(displayPhone, fontSize = 13.5.sp, color = Color(0xFF5A4E53), fontWeight = FontWeight.SemiBold)
                        }
                        if (displayEmail.isNotBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Email, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(displayEmail, fontSize = 12.5.sp, color = Color(0xFF5A4E53), fontWeight = FontWeight.Medium)
                            }
                        }
                        if (displayAddress.isNotBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = RoseGoldBorder, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(displayAddress, fontSize = 12.sp, color = Color(0xFF7A6B71))
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Stats pills row in Soft Pink + Cream with Rose Gold border
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SoftPinkCreamAlt,
                                border = BorderStroke(1.dp, RoseGoldBorder.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onNavigateToBookings() }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text("${bookings.size}", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = HotPinkAccent)
                                    Text("Bookings", fontSize = 11.5.sp, color = Color(0xFF6B5D62), fontWeight = FontWeight.SemiBold)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SoftPinkCreamAlt,
                                border = BorderStroke(1.dp, RoseGoldBorder.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { showReviewsDialog = true }
                                    .testTag("profile_reviews_stat_pill")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text("${reviews.size}", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = HotPinkAccent)
                                    Text("Reviews ★", fontSize = 11.5.sp, color = Color(0xFF6B5D62), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // [10. Profile Edit] CTA in Hot Pink
                        Button(
                            onClick = onNavigateToProfileEdit,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HotPinkAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("profile_edit_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Edit Profile", fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        }
                    }
                }
            }

            CloudSyncBanner(
                viewModel = viewModel,
                showOnlyWhenDisconnected = true
            )

            // Menu Options Card (Soft Pink + Cream with Rose Gold Border)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    ProfileMenuItem(
                        icon = Icons.Default.CalendarMonth,
                        title = "My Bookings",
                        subtitle = "View upcoming, completed & cancelled appointments",
                        onClick = onNavigateToBookings,
                        modifier = Modifier.testTag("profile_bookings_row")
                    )
                    HorizontalDivider(color = RoseGoldBorder.copy(alpha = 0.35f))
                    ProfileMenuItem(
                        icon = Icons.Default.Storefront,
                        title = "About Parlour",
                        subtitle = "Know about ${parlourSettings.parlourName}, address & details",
                        onClick = onNavigateToAboutParlour,
                        modifier = Modifier.testTag("profile_about_parlour_row")
                    )
                    HorizontalDivider(color = RoseGoldBorder.copy(alpha = 0.35f))
                    ProfileMenuItem(
                        icon = Icons.Default.PhotoLibrary,
                        title = "Parlour Gallery",
                        subtitle = "Explore ${galleryPhotos.size} photos of our parlour work",
                        onClick = onNavigateToParlourGallery,
                        modifier = Modifier.testTag("profile_parlour_gallery_row")
                    )
                    HorizontalDivider(color = RoseGoldBorder.copy(alpha = 0.35f))
                    ProfileMenuItem(
                        icon = Icons.Default.Schedule,
                        title = "Parlour Hours",
                        subtitle = parlourSettings.businessHours,
                        onClick = {}
                    )
                    HorizontalDivider(color = RoseGoldBorder.copy(alpha = 0.35f))
                    ProfileMenuItem(
                        icon = Icons.Default.Call,
                        title = "Call Parlour",
                        subtitle = parlourSettings.whatsappNumber,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanDial")))
                            }
                        }
                    )
                    HorizontalDivider(color = RoseGoldBorder.copy(alpha = 0.35f))
                    ProfileMenuItem(
                        icon = Icons.Default.Chat,
                        title = "WhatsApp Parlour",
                        subtitle = "Quick appointment support",
                        onClick = {
                            val msg = Uri.encode("Hello Khushi Beauty Parlour! I need help with my booking.")
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waDigits?text=$msg")))
                            }
                        }
                    )
                }
            }

            // Dedicated Fixed Parlour Map Address & One-Tap Directions Section
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.97f)),
                border = BorderStroke(1.3.dp, RoseGoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_parlour_location_card")
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFE8F0FE),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFF1A73E8),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Parlour Map Address & Directions",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF23191E)
                            )
                            Text(
                                text = parlourSettings.parlourAddress.ifBlank { "Khushi Beauty Parlour, Hathras, Uttar Pradesh" },
                                fontSize = 12.5.sp,
                                color = Color(0xFF5A4E53)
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
                            .testTag("profile_parlour_directions_button")
                    ) {
                        Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Get Directions on Google Maps", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                    }

                    val googleProfileLink = parlourSettings.googleBusinessProfileUrl.ifBlank { parlourSettings.googleReviewUrl }
                    if (googleProfileLink.isNotBlank()) {
                        OutlinedButton(
                            onClick = { ParlourNotificationHelper.openExternalUrl(context, googleProfileLink) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RosePrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                        ) {
                            Icon(Icons.Default.OpenInNew, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("View Our Google Business Profile", color = RosePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }

            // Logout Button
            OutlinedButton(
                onClick = onLogout,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = SoftPinkCreamCard.copy(alpha = 0.92f)
                ),
                border = BorderStroke(1.3.dp, Color(0xFFC62828)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("profile_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Logout", color = Color(0xFFC62828), fontWeight = FontWeight.Bold)
            }

            // Discreet Staff / Admin / Super Admin Portal Login
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftPinkCreamCard.copy(alpha = 0.95f),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPortalDialog = true }
                    .testTag("profile_portal_login_row")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp)
                ) {
                    Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Staff / Admin / Super Admin Portal",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF4A3D42)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
    }

    if (showPortalDialog) {
        PortalRoleLoginDialog(
            viewModel = viewModel,
            onDismiss = { showPortalDialog = false },
            onPortalAuthenticated = { role ->
                showPortalDialog = false
                onPortalAuthenticated(role)
            }
        )
    }

    if (showReviewsDialog) {
        val reviewedBookingIds = remember(reviews) { reviews.map { it.bookingId }.toSet() }
        val pendingReviewBookings = remember(bookings, reviewedBookingIds) {
            bookings.filter { it.status == BookingStatus.COMPLETED && it.id !in reviewedBookingIds }
        }
        AlertDialog(
            onDismissRequest = { showReviewsDialog = false },
            containerColor = Color.White,
            title = {
                Text("My Service Reviews & Photos", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (pendingReviewBookings.isNotEmpty()) {
                        Text(
                            text = "Completed Services — Write Review (Optional Photo)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = HotPinkAccent
                        )
                        pendingReviewBookings.forEach { b ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFFF8E1),
                                border = BorderStroke(1.dp, Color(0xFFFFE082)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(b.serviceName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
                                        Text("${b.date} • ${b.bookingRef}", fontSize = 11.sp, color = Color(0xFF6B5D62))
                                    }
                                    Button(
                                        onClick = {
                                            showReviewsDialog = false
                                            onNavigateToReview(b.id)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = HotPinkAccent),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.RateReview, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Review", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    if (reviews.isEmpty()) {
                        Text(
                            text = "No reviews submitted yet. After a service is completed, you'll get a notification to rate & attach an optional photo!",
                            fontSize = 12.5.sp,
                            color = Color(0xFF6B5D62)
                        )
                    } else {
                        Text(
                            text = "Submitted Reviews (${reviews.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF23191E)
                        )
                        reviews.forEach { rev ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SoftPinkCreamAlt,
                                border = BorderStroke(1.dp, RoseGoldBorder.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(rev.serviceName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D), modifier = Modifier.weight(1f))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
                                            Text(" ${rev.rating}/5", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
                                        }
                                    }
                                    if (rev.comment.isNotBlank()) {
                                        Text("\"${rev.comment}\"", fontSize = 12.sp, color = Color(0xFF4A3D42))
                                    }
                                    val bmp = remember(rev.photoBase64) { decodeBase64ToImageBitmap(rev.photoBase64) }
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "Review photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(120.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showReviewsDialog = false }) {
                    Text("Close", fontWeight = FontWeight.Bold, color = HotPinkAccent)
                }
            }
        )
    }
}

@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = RoseContainer,
            border = BorderStroke(1.dp, RoseGoldBorder.copy(alpha = 0.6f)),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(19.dp))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E1A1D))
            Text(subtitle, fontSize = 12.sp, color = Color(0xFF7A6D72))
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RoseGoldBorder)
    }
}
