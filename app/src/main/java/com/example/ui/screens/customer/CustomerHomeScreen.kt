package com.example.ui.screens.customer

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.OfferCoupon
import com.example.domain.model.ServiceItem
import com.example.ui.components.FullScreenServiceImageDialog
import com.example.ui.components.HomeCircularServicesGrid
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.components.SlideToBookBar
import com.example.ui.components.ServiceThumbnailImage
import com.example.ui.components.resolveServiceImageRes
import com.example.ui.theme.DeepRoseOfferEnd
import com.example.ui.theme.DeepRoseOfferStart
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.ParlourViewModel

/**
 * [4. HOME] — Exact streamlined Home Screen for Khushi Beauty Parlour:
 * 4 entry paths: [Services], [My Bookings], [Profile], [Offers Banner].
 * Zero AI, zero Shop, zero extra clutter.
 */
@Composable
fun CustomerHomeScreen(
    viewModel: ParlourViewModel,
    onNavigateToServices: (category: String?) -> Unit,
    onNavigateToBookings: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToSlot: () -> Unit,
    onNavigateToNotifications: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customer by viewModel.currentCustomer.collectAsState()
    val services by viewModel.services.collectAsState()
    val selectedServices by viewModel.selectedServices.collectAsState()
    val offerCoupons by viewModel.offerCoupons.collectAsState()
    val appliedPromoCode by viewModel.appliedPromoCode.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()
    val allNotifications by viewModel.notifications.collectAsState()
    val customerUnreadCount = remember(allNotifications) {
        allNotifications.count {
            !it.isRead && (it.audience.equals("ALL", ignoreCase = true) || it.audience.equals("CUSTOMER", ignoreCase = true))
        }
    }

    val activeOffers = remember(offerCoupons) { offerCoupons.filter { it.isActive } }
    val popularServices = remember(services) {
        services.filter { it.isPopular }.ifEmpty { services.take(6) }
    }
    val greetingName = remember(customer) {
        customer?.fullName?.trim()?.takeIf { it.isNotBlank() && !it.equals("Guest", ignoreCase = true) }
            ?: "Guest"
    }

    val selectedSubtotal = selectedServices.sumOf { it.price }
    val appliedOffer = viewModel.getAppliedOffer(appliedPromoCode, offerCoupons)
    val appliedDiscountPct = viewModel.getAppliedDiscountPercent(appliedPromoCode, offerCoupons)
    val appliedDiscountAmt = viewModel.calculateDiscountAmount(selectedSubtotal, appliedPromoCode, offerCoupons)
    val finalSelectedTotal = (selectedSubtotal - appliedDiscountAmt).coerceAtLeast(0.0)

    var fullScreenService by remember { mutableStateOf<ServiceItem?>(null) }

    LuxurySalonBackground(modifier = modifier) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = if (selectedServices.isNotEmpty()) 136.dp else 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 1. Clean Parlour Header + Dynamic Greeting (Transparent so top-right Pink Roses shine)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = SoftPinkCreamCard,
                                border = BorderStroke(1.8.dp, RoseGoldBorder),
                                shadowElevation = 4.dp,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.khushi_logo),
                                    contentDescription = "Khushi Beauty Parlour Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Hello, $greetingName",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF23191E),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = parlourSettings.parlourName,
                                    fontSize = 12.5.sp,
                                    color = HotPinkAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        NotificationBellButton(
                            unreadCount = customerUnreadCount,
                            onClick = onNavigateToNotifications,
                            isDarkHeader = false,
                            showLabel = true,
                            modifier = Modifier.testTag("home_notifications_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Search bar -> opens [5. Service List + Cart]
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = SoftPinkCreamCard.copy(alpha = 0.94f),
                        border = BorderStroke(1.2.dp, RoseGoldBorder),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToServices(null) }
                            .testTag("home_search_services_bar")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = HotPinkAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Search services & bridal packages...",
                                fontSize = 13.5.sp,
                                color = Color(0xFF7D6B71)
                            )
                        }
                    }
                }
            }

            // 2. [Offers Banner] — Clickable Promo Carousel
            if (activeOffers.isNotEmpty()) {
                item {
                    Column {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = "Special Offers",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1A1D)
                            )
                            Text(
                                text = "Tap to apply & book",
                                fontSize = 12.sp,
                                color = RosePrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(activeOffers) { offer ->
                                val isOfferApplied = appliedPromoCode.equals(offer.code, ignoreCase = true)
                                OfferBannerCard(
                                    offer = offer,
                                    isApplied = isOfferApplied,
                                    onApplyClick = {
                                        viewModel.applyPromoCode(offer.code)
                                        val liveSaving = viewModel.calculateDiscountAmount(
                                            selectedSubtotal,
                                            offer.code,
                                            offerCoupons
                                        )
                                        val msg = if (liveSaving > 0) {
                                            "${offer.code} Applied! ₹${liveSaving.toInt()} discount deducted from total."
                                        } else {
                                            "${offer.code} Applied! (${offer.discountPercent}% OFF). Select services to get instant discount."
                                        }
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }

                        if (!appliedPromoCode.isNullOrBlank() && appliedDiscountPct > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFE8F5E9),
                                border = BorderStroke(1.2.dp, Color(0xFF66BB6A)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .testTag("home_applied_offer_banner")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Offer Applied",
                                            tint = Color(0xFF2E7D32),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = if (appliedDiscountAmt > 0) {
                                                    "$appliedPromoCode Applied • Saving ₹${appliedDiscountAmt.toInt()} ($appliedDiscountPct% OFF)"
                                                } else {
                                                    "$appliedPromoCode Applied • $appliedDiscountPct% OFF unlocked"
                                                },
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color(0xFF1B5E20)
                                            )
                                            Text(
                                                text = appliedOffer?.title?.takeIf { it.isNotBlank() }
                                                    ?: "Instant discount active on your booking total",
                                                fontSize = 11.sp,
                                                color = Color(0xFF2E7D32)
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = { viewModel.removePromoCode() },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Remove",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFC62828)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Service Categories -> 2-Row Circular Glossy Grid (matches reference design)
            item {
                Column {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "Our Services",
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E1A1D)
                        )
                        TextButton(onClick = { onNavigateToServices(null) }) {
                            Text("See All", color = RosePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    HomeCircularServicesGrid(
                        onCategorySelected = { category -> onNavigateToServices(category) },
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }

            // 5. Popular Bridal & Beauty Packages
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "Popular Bridal & Beauty Packages",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                }
            }

            itemsIndexed(popularServices, key = { idx, service -> "pop_svc_${service.id}_$idx" }) { _, service ->
                val isSelected = selectedServices.any { it.id == service.id }
                HomePopularServiceCard(
                    service = service,
                    isAdded = isSelected,
                    onToggleAdd = { viewModel.toggleServiceSelection(service) },
                    onImageClick = { fullScreenService = service },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // 6. Parlour Timings & Contact Card
            item {
                val cleanDial = parlourSettings.whatsappNumber.replace(" ", "").replace("-", "")
                val waDigits = cleanDial.filter { it.isDigit() }.ifBlank { "919410448040" }
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
                    border = BorderStroke(1.2.dp, RoseGoldBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Open Daily: ${parlourSettings.businessHours}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1E1A1D)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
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
                                    val msg = Uri.encode("Hello Khushi Beauty Parlour! I'd like to inquire about an appointment.")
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

        // Sticky Slide-to-Book Bar with Light Green Fill when services are selected
        if (selectedServices.isNotEmpty()) {
            SlideToBookBar(
                selectedCount = selectedServices.size,
                totalAmount = finalSelectedTotal,
                originalAmount = if (appliedDiscountAmt > 0) selectedSubtotal else null,
                appliedOfferBadge = if (appliedDiscountAmt > 0 && !appliedPromoCode.isNullOrBlank()) {
                    "✓ $appliedPromoCode ($appliedDiscountPct% OFF) • Saved ₹${appliedDiscountAmt.toInt()}"
                } else null,
                totalDurationMinutes = selectedServices.sumOf { it.durationMinutes },
                onSlideCompleted = onNavigateToSlot,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }

    fullScreenService?.let { svc ->
        FullScreenServiceImageDialog(
            service = svc,
            onDismiss = { fullScreenService = null }
        )
    }
}

@Composable
private fun OfferBannerCard(
    offer: OfferCoupon,
    isApplied: Boolean,
    onApplyClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(
            width = if (isApplied) 2.dp else 1.3.dp,
            color = if (isApplied) Color(0xFF43A047) else RoseGoldBorder
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        modifier = Modifier
            .width(288.dp)
            .height(162.dp)
            .clickable(onClick = onApplyClick)
            .testTag("home_offer_banner_${offer.code}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Deep Rose Pink + Pink Roses floral card artwork
            Image(
                painter = painterResource(id = R.drawable.img_offer_rose_card),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Left-to-right Deep Rose scrim for sharp typography while roses bloom in bottom-right
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                DeepRoseOfferStart.copy(alpha = 0.88f),
                                DeepRoseOfferEnd.copy(alpha = 0.58f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.24f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.35f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.LocalOffer, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "${offer.code} • ${offer.discountPercent}% OFF",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isApplied) Color(0xFF2E7D32) else Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .clickable(onClick = onApplyClick)
                            .testTag("home_offer_apply_btn_${offer.code}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        ) {
                            if (isApplied) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Applied",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Applied",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            } else {
                                Text(
                                    text = "Apply",
                                    color = HotPinkAccent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = offer.title,
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = offer.description,
                        color = Color.White.copy(alpha = 0.94f),
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 52.dp)
                    )
                }

                Text(
                    text = if (isApplied) "✓ Offer Applied — Instant discount active!" else "Tap Apply for instant ${offer.discountPercent}% OFF →",
                    color = if (isApplied) Color(0xFFC8E6C9) else Color(0xFFFFF3E0),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HomePopularServiceCard(
    service: ServiceItem,
    isAdded: Boolean,
    onToggleAdd: () -> Unit,
    onImageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
        border = BorderStroke(1.2.dp, if (isAdded) HotPinkAccent else RoseGoldBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(74.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onImageClick)
                    .testTag("home_service_img_${service.id}")
            ) {
                ServiceThumbnailImage(
                    service = service,
                    contentDescription = "${service.name} full view",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = Icons.Default.ZoomIn,
                        contentDescription = "Full view",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = service.name,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1A1D),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("${service.rating}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF433D40))
                    Text(" • ${service.durationMinutes} min", fontSize = 12.sp, color = Color(0xFF7A6D72))
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "₹${service.price.toInt()}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RosePrimary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onToggleAdd,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAdded) Color(0xFF2E7D32) else RosePrimary,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.heightIn(min = 44.dp)
            ) {
                Icon(
                    imageVector = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (isAdded) "Added" else "Add",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
