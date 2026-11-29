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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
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
import com.example.R
import com.example.domain.model.UserRole
import com.example.ui.components.LuxurySalonBackground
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customer by viewModel.currentCustomer.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val reviews by viewModel.reviews.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()

    var showPortalDialog by remember { mutableStateOf(false) }

    val displayName = customer?.fullName?.takeIf { it.isNotBlank() } ?: "Customer"
    val displayPhone = customer?.phone?.takeIf { it.isNotBlank() } ?: "Not added"
    val displayAddress = customer?.address?.takeIf { it.isNotBlank() } ?: "Khushi Beauty Parlour"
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
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = RoseGoldBorder, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(displayAddress, fontSize = 12.sp, color = Color(0xFF7A6B71))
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
                                modifier = Modifier.weight(1f)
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
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text("${reviews.size}", fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = HotPinkAccent)
                                    Text("Reviews", fontSize = 11.5.sp, color = Color(0xFF6B5D62), fontWeight = FontWeight.SemiBold)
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
