package com.example.ui.screens.customer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.domain.model.ServiceItem
import com.example.domain.model.StaffMember
import com.example.ui.components.CategoryChips
import com.example.ui.components.FullScreenServiceImageDialog
import com.example.ui.components.KhushiButton
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.components.ServiceCard
import com.example.ui.components.SlideToBookBar
import com.example.ui.components.StarRatingBar
import com.example.ui.components.ServiceThumbnailImage
import com.example.ui.components.resolveServiceImageRes
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseGoldSecondary
import com.example.ui.theme.RosePrimary
import com.example.ui.viewmodel.ParlourViewModel

enum class MehndiStyleFilter(val label: String) {
    ALL("All Styles"),
    FULL_HAND("Full Hand"),
    HALF_HAND("Half Hand"),
    BHARMA("Bharma"),
    ARABIC("Arabic")
}

enum class MehndiPriceFilter(val label: String) {
    ALL("All Prices"),
    UNDER_1000("Under ₹1000"),
    MID_1000_2500("₹1000 - ₹2500"),
    ABOVE_2500("₹2500+")
}

enum class MehndiPriceSort(val label: String) {
    FEATURED("Featured"),
    LOW_TO_HIGH("Price: Low → High"),
    HIGH_TO_LOW("Price: High → Low")
}

/**
 * Pure filter helper for Mehndi designs so customers can filter by style
 * (Full Hand, Half Hand, Bharma/Bhrema, Arabic), price tier, and price sorting.
 */
fun filterMehndiServices(
    services: List<ServiceItem>,
    style: MehndiStyleFilter,
    price: MehndiPriceFilter,
    sort: MehndiPriceSort
): List<ServiceItem> {
    val styleFiltered = services.filter { svc ->
        val haystack = buildString {
            append(svc.name.lowercase())
            append(' ')
            append(svc.description.lowercase())
            append(' ')
            append(svc.inclusions.joinToString(" ").lowercase())
        }
        when (style) {
            MehndiStyleFilter.ALL -> true
            MehndiStyleFilter.FULL_HAND -> haystack.contains("full hand") || haystack.contains("full-hand")
            MehndiStyleFilter.HALF_HAND -> haystack.contains("half hand") || haystack.contains("half-hand")
            MehndiStyleFilter.BHARMA -> haystack.contains("bharma") || haystack.contains("bhrema") || haystack.contains("bharwa")
            MehndiStyleFilter.ARABIC -> haystack.contains("arabic")
        }
    }

    val priceFiltered = styleFiltered.filter { svc ->
        when (price) {
            MehndiPriceFilter.ALL -> true
            MehndiPriceFilter.UNDER_1000 -> svc.price <= 1000.0
            MehndiPriceFilter.MID_1000_2500 -> svc.price in 1000.0..2500.0
            MehndiPriceFilter.ABOVE_2500 -> svc.price > 2500.0
        }
    }

    return when (sort) {
        MehndiPriceSort.FEATURED -> priceFiltered
        MehndiPriceSort.LOW_TO_HIGH -> priceFiltered.sortedBy { it.price }
        MehndiPriceSort.HIGH_TO_LOW -> priceFiltered.sortedByDescending { it.price }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ServiceCatalogueScreen(
    viewModel: ParlourViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (ServiceItem) -> Unit,
    onNavigateToBooking: (ServiceItem) -> Unit,
    onProceedToBooking: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val filteredServices by viewModel.filteredServices.collectAsState()
    val selectedServices by viewModel.selectedServices.collectAsState()
    val appliedPromoCode by viewModel.appliedPromoCode.collectAsState()
    val offerCoupons by viewModel.offerCoupons.collectAsState()

    val activeOffers = remember(offerCoupons) { offerCoupons.filter { it.isActive } }
    val selectedCount = selectedServices.size
    val totalAmount = selectedServices.sumOf { it.price }
    val appliedDiscountPct = viewModel.getAppliedDiscountPercent(appliedPromoCode, offerCoupons)
    val appliedDiscountAmt = viewModel.calculateDiscountAmount(totalAmount, appliedPromoCode, offerCoupons)
    val finalAmount = (totalAmount - appliedDiscountAmt).coerceAtLeast(0.0)
    val totalDuration = selectedServices.sumOf { it.durationMinutes }
    var fullScreenPreviewService by remember { mutableStateOf<ServiceItem?>(null) }

    // Mehndi Side Filter State (Style: Full Hand, Half Hand, Bharma, Arabic + Price range + Sort)
    val isMehndiView = selectedCategory.equals("Mehndi", ignoreCase = true) ||
        searchQuery.contains("mehndi", ignoreCase = true)
    var showMehndiSideFilter by remember { mutableStateOf(false) }
    var mehndiStyleFilter by remember { mutableStateOf(MehndiStyleFilter.ALL) }
    var mehndiPriceFilter by remember { mutableStateOf(MehndiPriceFilter.ALL) }
    var mehndiPriceSort by remember { mutableStateOf(MehndiPriceSort.FEATURED) }

    LaunchedEffect(isMehndiView) {
        if (!isMehndiView) {
            showMehndiSideFilter = false
        }
    }

    val activeMehndiFilterCount = remember(mehndiStyleFilter, mehndiPriceFilter, mehndiPriceSort) {
        var count = 0
        if (mehndiStyleFilter != MehndiStyleFilter.ALL) count++
        if (mehndiPriceFilter != MehndiPriceFilter.ALL) count++
        if (mehndiPriceSort != MehndiPriceSort.FEATURED) count++
        count
    }

    val displayedServices = remember(
        filteredServices,
        isMehndiView,
        mehndiStyleFilter,
        mehndiPriceFilter,
        mehndiPriceSort
    ) {
        if (isMehndiView) {
            filterMehndiServices(
                services = filteredServices,
                style = mehndiStyleFilter,
                price = mehndiPriceFilter,
                sort = mehndiPriceSort
            )
        } else {
            filteredServices
        }
    }

    LuxurySalonBackground(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
        // Top Header & Search Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
            }
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search 20+ parlour services...", fontSize = 13.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = RosePrimary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RosePrimary,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("catalogue_search_input")
            )
        }

        // Category Filter Chips
        CategoryChips(
            selectedCategory = selectedCategory,
            onCategorySelected = { viewModel.setSelectedCategory(it) },
            modifier = Modifier.padding(start = 16.dp, top = 4.dp, bottom = 8.dp)
        )

        // Mehndi Quick Style Bar + Side Filter Trigger Button
        if (isMehndiView) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(MehndiStyleFilter.entries) { styleOpt ->
                        val selected = mehndiStyleFilter == styleOpt
                        FilterChip(
                            selected = selected,
                            onClick = { mehndiStyleFilter = styleOpt },
                            label = {
                                Text(
                                    text = styleOpt.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RosePrimary,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White
                            ),
                            modifier = Modifier.testTag("mehndi_quick_style_${styleOpt.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = { showMehndiSideFilter = true },
                    shape = RoundedCornerShape(14.dp),
                    color = if (activeMehndiFilterCount > 0) RosePrimary else Color.White,
                    border = BorderStroke(1.2.dp, RosePrimary),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .heightIn(min = 42.dp)
                        .testTag("mehndi_side_filter_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Filter Mehndi Designs",
                            tint = if (activeMehndiFilterCount > 0) Color.White else RosePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (activeMehndiFilterCount > 0) "Filter ($activeMehndiFilterCount)" else "Filter",
                            color = if (activeMehndiFilterCount > 0) Color.White else RosePrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (activeMehndiFilterCount > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    val activeSummary = buildList {
                        if (mehndiStyleFilter != MehndiStyleFilter.ALL) add(mehndiStyleFilter.label)
                        if (mehndiPriceFilter != MehndiPriceFilter.ALL) add(mehndiPriceFilter.label)
                        if (mehndiPriceSort != MehndiPriceSort.FEATURED) add(mehndiPriceSort.label)
                    }.joinToString(" • ")
                    Text(
                        text = "Showing ${displayedServices.size} pattern(s): $activeSummary",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RosePrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Clear",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFC62828),
                        modifier = Modifier
                            .clickable {
                                mehndiStyleFilter = MehndiStyleFilter.ALL
                                mehndiPriceFilter = MehndiPriceFilter.ALL
                                mehndiPriceSort = MehndiPriceSort.FEATURED
                            }
                            .padding(start = 8.dp)
                    )
                }
            }
        }

        // Live Quick Offer Chips right inside Services Catalogue
        if (activeOffers.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                itemsIndexed(activeOffers, key = { idx, offer -> "cat_offer_${offer.id}_$idx" }) { _, offer ->
                    val isApplied = appliedPromoCode.equals(offer.code, ignoreCase = true)
                    FilterChip(
                        selected = isApplied,
                        onClick = {
                            if (isApplied) viewModel.removePromoCode()
                            else viewModel.applyPromoCode(offer.code)
                        },
                        leadingIcon = if (isApplied) {
                            {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Applied",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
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
                        modifier = Modifier.testTag("catalogue_offer_chip_${offer.code}")
                    )
                }
            }
        }

        if (!appliedPromoCode.isNullOrBlank() && appliedDiscountPct > 0) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFE8F5E9),
                border = BorderStroke(1.dp, Color(0xFF66BB6A)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .testTag("catalogue_active_promo_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (appliedDiscountAmt > 0) {
                            "✓ $appliedPromoCode Applied ($appliedDiscountPct% OFF) • Saving ₹${appliedDiscountAmt.toInt()}!"
                        } else {
                            "✓ $appliedPromoCode Applied ($appliedDiscountPct% OFF) • Select services for instant discount"
                        },
                        color = Color(0xFF1B5E20),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Remove",
                        color = Color(0xFFC62828),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable { viewModel.removePromoCode() }
                            .padding(start = 8.dp)
                    )
                }
            }
        }

        // Services List or Empty State
        if (displayedServices.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(RoseContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Spa,
                            contentDescription = null,
                            tint = RosePrimary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (isMehndiView) "No Matching Mehndi Designs" else "No Services Found",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isMehndiView) {
                            "Try changing the Mehndi style or price filter to view more patterns."
                        } else {
                            "Try adjusting your search terms or select another category."
                        },
                        fontSize = 13.sp,
                        color = Color.Gray,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    KhushiButton(
                        text = "Reset Filters",
                        onClick = {
                            mehndiStyleFilter = MehndiStyleFilter.ALL
                            mehndiPriceFilter = MehndiPriceFilter.ALL
                            mehndiPriceSort = MehndiPriceSort.FEATURED
                            viewModel.setSearchQuery("")
                            if (!isMehndiView) viewModel.setSelectedCategory("All")
                        }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (selectedCount > 0) 96.dp else 20.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(displayedServices, key = { idx, service -> "cat_svc_${service.id}_$idx" }) { _, service ->
                    val isAdded = selectedServices.any { it.id == service.id }
                    ServiceCard(
                        service = service,
                        isAdded = isAdded,
                        onToggleAdd = { viewModel.toggleServiceSelection(it) },
                        onImageClick = { fullScreenPreviewService = it },
                        onClick = {
                            viewModel.setActiveService(it)
                            onNavigateToDetail(it)
                        }
                    )
                }
            }
        }
        }

        // Sticky Slide-to-Book Bar with Light-Green Fill when 1+ services are selected
        AnimatedVisibility(
            visible = selectedCount > 0,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            SlideToBookBar(
                selectedCount = selectedCount,
                totalAmount = finalAmount,
                originalAmount = if (appliedDiscountAmt > 0) totalAmount else null,
                appliedOfferBadge = if (appliedDiscountAmt > 0 && !appliedPromoCode.isNullOrBlank()) {
                    "✓ $appliedPromoCode ($appliedDiscountPct% OFF) • Saved ₹${appliedDiscountAmt.toInt()}"
                } else null,
                totalDurationMinutes = totalDuration,
                onSlideCompleted = {
                    if (selectedServices.isNotEmpty()) {
                        viewModel.setActiveService(selectedServices.first())
                    }
                    if (onProceedToBooking != null) {
                        onProceedToBooking()
                    } else if (selectedServices.isNotEmpty()) {
                        onNavigateToBooking(selectedServices.first())
                    }
                }
            )
        }

        // Dim Scrim behind Side Filter Drawer
        AnimatedVisibility(
            visible = showMehndiSideFilter,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x66000000))
                    .clickable { showMehndiSideFilter = false }
            )
        }

        // Slide-Over Right Side Filter Panel for Mehndi Designs
        AnimatedVisibility(
            visible = showMehndiSideFilter,
            enter = slideInHorizontally(initialOffsetX = { it }),
            exit = slideOutHorizontally(targetOffsetX = { it }),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                color = Color.White,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxHeight()
                    .width(276.dp)
                    .navigationBarsPadding()
                    .testTag("mehndi_side_filter_panel")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = RosePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Mehndi Filters",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF23191E)
                            )
                        }
                        IconButton(
                            onClick = { showMehndiSideFilter = false },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close Filter")
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF3E6EA), modifier = Modifier.padding(vertical = 8.dp))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Section 1: Mehndi Pattern Style
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Design Pattern Style",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF23191E)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MehndiStyleFilter.entries.forEach { style ->
                                    val selected = mehndiStyleFilter == style
                                    FilterChip(
                                        selected = selected,
                                        onClick = { mehndiStyleFilter = style },
                                        label = {
                                            Text(
                                                text = style.label,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RosePrimary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("mehndi_drawer_style_${style.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Color(0xFFF3E6EA))

                        // Section 2: Price Range
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Budget / Price Range",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF23191E)
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MehndiPriceFilter.entries.forEach { priceOpt ->
                                    val selected = mehndiPriceFilter == priceOpt
                                    FilterChip(
                                        selected = selected,
                                        onClick = { mehndiPriceFilter = priceOpt },
                                        label = {
                                            Text(
                                                text = priceOpt.label,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Color(0xFF2E7D32),
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.testTag("mehndi_drawer_price_${priceOpt.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Color(0xFFF3E6EA))

                        // Section 3: Sort Order
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Sort Patterns",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF23191E)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                MehndiPriceSort.entries.forEach { sortOpt ->
                                    val selected = mehndiPriceSort == sortOpt
                                    FilterChip(
                                        selected = selected,
                                        onClick = { mehndiPriceSort = sortOpt },
                                        label = {
                                            Text(
                                                text = sortOpt.label,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RosePrimary,
                                            selectedLabelColor = Color.White
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF3E6EA), modifier = Modifier.padding(vertical = 8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                mehndiStyleFilter = MehndiStyleFilter.ALL
                                mehndiPriceFilter = MehndiPriceFilter.ALL
                                mehndiPriceSort = MehndiPriceSort.FEATURED
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("mehndi_filter_reset_button")
                        ) {
                            Text("Reset", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { showMehndiSideFilter = false },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("mehndi_filter_apply_button")
                        ) {
                            Text("Show (${displayedServices.size})", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        fullScreenPreviewService?.let { previewItem ->
            FullScreenServiceImageDialog(
                service = previewItem,
                onDismiss = { fullScreenPreviewService = null }
            )
        }
    }
}

@Composable
fun ServiceDetailScreen(
    service: ServiceItem?,
    staffList: List<StaffMember>,
    onNavigateBack: () -> Unit,
    onBookClick: (ServiceItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (service == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Service not found")
        }
        return
    }

    val eligibleStaff = staffList.filter {
        service.eligibleStaffIds.isEmpty() || service.eligibleStaffIds.contains(it.id)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 90.dp)
        ) {
            // Hero Top with Service Image & Back Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                ServiceThumbnailImage(
                    service = service,
                    contentDescription = service.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.35f), Color.Black.copy(alpha = 0.55f))
                            )
                        )
                )
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .padding(12.dp)
                        .align(Alignment.TopStart)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Surface(
                    color = RosePrimary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = service.category,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Body Content
            Column(modifier = Modifier.padding(20.dp)) {
                // Title and Rating
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = service.name,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    StarRatingBar(rating = service.rating, reviewsCount = service.reviewsCount)
                    Spacer(modifier = Modifier.width(16.dp))
                    Surface(
                        color = Color(0xFFF5EEF0),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${service.durationMinutes} Minutes",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Gray
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Price Section
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Column {
                            Text(
                                text = "Service Price",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "₹${service.price.toInt()}",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = RosePrimary
                                )
                                if (service.originalPrice > service.price) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "₹${service.originalPrice.toInt()}",
                                        fontSize = 15.sp,
                                        color = Color.Gray,
                                        textDecoration = TextDecoration.LineThrough
                                    )
                                }
                            }
                        }

                        val discount = (((service.originalPrice - service.price) / service.originalPrice) * 100).toInt()
                        if (discount > 0) {
                            Surface(
                                color = Color(0xFFE8F5E9),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "SAVE $discount%",
                                    color = Color(0xFF2E7D32),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Description
                Text(
                    text = "Description",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = service.description,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )

                // What's Included
                if (service.inclusions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = "What's Included",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    service.inclusions.forEach { inc ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = inc, fontSize = 13.sp)
                        }
                    }
                }

                // Available Stylists
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Specialist Stylists",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                eligibleStaff.forEach { staff ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(RoseContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = RosePrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = staff.fullName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${staff.specialization} • ${staff.experienceYears}y exp",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }
                }
            }
        }

        // Bottom Fixed CTA Bar
        Surface(
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "Total Payable", fontSize = 11.sp, color = Color.Gray)
                    Text(
                        text = "₹${service.price.toInt()}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                KhushiButton(
                    text = "Select Date & Slot",
                    onClick = { onBookClick(service) },
                    testTag = "detail_book_slot_button",
                    leadingIcon = Icons.Default.CalendarMonth
                )
            }
        }
    }
}
