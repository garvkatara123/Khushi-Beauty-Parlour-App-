package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.model.ServiceItem
import com.example.ui.theme.BlushPeachBgEnd
import com.example.ui.theme.BlushPeachBgMid
import com.example.ui.theme.BlushPeachBgStart
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamCard
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 1. Luxury Blush Pink + Peach Background decorated with Pink Roses & Rose-Gold Silk Shimmer.
 */
@Composable
fun LuxurySalonBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        BlushPeachBgStart,
                        BlushPeachBgMid,
                        Color(0xFFFFF4F6),
                        BlushPeachBgEnd
                    )
                )
            )
    ) {
        // High-res Blush Pink + Peach Floral Pink Roses artwork
        Image(
            painter = painterResource(id = R.drawable.img_floral_blush_bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Soft luminous peach-blush veil so cards & text remain crystal legible while roses glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFE8F0).copy(alpha = 0.22f),
                            Color(0xFFFFF3EC).copy(alpha = 0.34f),
                            Color(0xFFFFF4F8).copy(alpha = 0.28f),
                            Color(0xFFFFDCE8).copy(alpha = 0.16f)
                        )
                    )
                )
        )
        content()
    }
}

/**
 * 2A. Full-Screen Service Image Lightbox with top-right Cross (X) close button.
 */
@Composable
fun FullScreenServiceImageDialog(
    service: ServiceItem,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("fullscreen_service_image_dialog")
        ) {
            // Full View Image
            Image(
                painter = painterResource(id = resolveServiceImageRes(service)),
                contentDescription = service.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 72.dp)
                    .align(Alignment.Center)
            )

            // Top-Right Cross Button
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .size(48.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("fullscreen_image_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close Full Image",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Bottom Service Info Overlay
            Surface(
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                color = Color(0xFF1A1417).copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = service.category.uppercase(Locale.getDefault()),
                            color = Color(0xFFFF80AB),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = service.name,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${service.durationMinutes} mins • ${service.rating} ★",
                            color = Color.White.copy(alpha = 0.78f),
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "₹${service.price.toInt()}",
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

/**
 * 2B. Reusable Interactive Slide Action Bar with Smooth Light-Green Progress Fill.
 * Used for: "Slide to Book", "Slide to Continue", and "Slide to Confirm Booking".
 */
@Composable
fun SlideActionBar(
    leftSummaryText: String,
    rightAmountText: String,
    idlePrompt: String,
    releasePrompt: String,
    onSlideCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    draggingPrompt: String = "Keep Sliding...",
    isLoading: Boolean = false,
    enabled: Boolean = true,
    includeNavBarsPadding: Boolean = false,
    testTagPrefix: String = "slide_to_book",
    originalAmountText: String? = null,
    savingsBadgeText: String? = null
) {
    val density = LocalDensity.current
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val animatedFraction by animateFloatAsState(
        targetValue = dragFraction,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "${testTagPrefix}_progress"
    )

    Surface(
        color = SoftPinkCreamCard.copy(alpha = 0.97f),
        shadowElevation = 14.dp,
        border = BorderStroke(1.2.dp, RoseGoldBorder),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier
            .fillMaxWidth()
            .then(if (includeNavBarsPadding) Modifier.navigationBarsPadding() else Modifier)
            .testTag("${testTagPrefix}_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Selected Summary Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = leftSummaryText,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF5A4E53),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!savingsBadgeText.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFE8F5E9),
                            border = BorderStroke(0.8.dp, Color(0xFF81C784))
                        ) {
                            Text(
                                text = savingsBadgeText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B5E20),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!originalAmountText.isNullOrBlank()) {
                        Text(
                            text = originalAmountText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF8E8085),
                            textDecoration = TextDecoration.LineThrough
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = rightAmountText,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (!originalAmountText.isNullOrBlank()) Color(0xFF2E7D32) else HotPinkAccent
                    )
                }
            }

            // Interactive Slide Track with Light Green Dynamic Fill
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFFFFE8F0))
                    .border(
                        width = 1.4.dp,
                        color = if (animatedFraction > 0.08f) Color(0xFF81C784) else RoseGoldBorder,
                        shape = RoundedCornerShape(28.dp)
                    )
                    .testTag("${testTagPrefix}_track")
            ) {
                val thumbSizeDp = 46.dp
                val paddingDp = 4.dp
                val trackWidthPx = with(density) { maxWidth.toPx() }
                val thumbPx = with(density) { thumbSizeDp.toPx() }
                val padPx = with(density) { paddingDp.toPx() }
                val maxDragPx = (trackWidthPx - thumbPx - padPx * 2f).coerceAtLeast(1f)

                val fillFraction = animatedFraction.coerceIn(0f, 1f)
                val fillWidthPx = (thumbPx + padPx * 2f) + (maxDragPx * fillFraction)

                // Light-Green Dynamic Progress Fill Behind Thumb
                if (fillFraction > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(with(density) { fillWidthPx.toDp() })
                            .clip(RoundedCornerShape(28.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFFC8E6C9),
                                        Color(0xFFA5D6A7),
                                        Color(0xFF81C784)
                                    )
                                )
                            )
                    )
                }

                // Centered Prompt Text or Loading Indicator
                if (isLoading) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.align(Alignment.Center)
                    ) {
                        CircularProgressIndicator(
                            color = HotPinkAccent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Confirming...",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = HotPinkAccent
                        )
                    }
                } else {
                    Text(
                        text = when {
                            fillFraction >= 0.75f -> releasePrompt
                            isDragging -> draggingPrompt
                            else -> idlePrompt
                        },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (fillFraction > 0.35f) Color(0xFF1B5E20) else HotPinkAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(start = 48.dp, end = 16.dp)
                    )
                }

                // Draggable Circular Thumb
                if (!isLoading) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset { IntOffset((padPx + maxDragPx * fillFraction).roundToInt(), padPx.roundToInt()) }
                            .size(thumbSizeDp)
                            .shadow(4.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                if (fillFraction >= 0.75f) Color(0xFF2E7D32) else HotPinkAccent
                            )
                            .pointerInput(maxDragPx, enabled) {
                                if (!enabled) return@pointerInput
                                detectHorizontalDragGestures(
                                    onDragStart = { isDragging = true },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        val deltaFrac = dragAmount / maxDragPx
                                        dragFraction = (dragFraction + deltaFrac).coerceIn(0f, 1f)
                                    },
                                    onDragEnd = {
                                        isDragging = false
                                        if (dragFraction >= 0.75f) {
                                            dragFraction = 0f
                                            onSlideCompleted()
                                        } else {
                                            dragFraction = 0f
                                        }
                                    },
                                    onDragCancel = {
                                        isDragging = false
                                        dragFraction = 0f
                                    }
                                )
                            }
                            .testTag("${testTagPrefix}_thumb")
                    ) {
                        Icon(
                            imageVector = if (fillFraction >= 0.75f) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = idlePrompt,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Convenience wrapper for Slide-to-Book bar on Home & Services screens.
 */
@Composable
fun SlideToBookBar(
    selectedCount: Int,
    totalAmount: Double,
    totalDurationMinutes: Int,
    onSlideCompleted: () -> Unit,
    modifier: Modifier = Modifier,
    originalAmount: Double? = null,
    appliedOfferBadge: String? = null
) {
    SlideActionBar(
        leftSummaryText = if (selectedCount == 1) "1 Service Selected • $totalDurationMinutes mins"
        else "$selectedCount Services Selected • $totalDurationMinutes mins",
        rightAmountText = "₹${totalAmount.toInt()}",
        originalAmountText = originalAmount?.takeIf { it > totalAmount }?.let { "₹${it.toInt()}" },
        savingsBadgeText = appliedOfferBadge,
        idlePrompt = "Slide to Book  >>>",
        releasePrompt = "Release to Book ✓",
        onSlideCompleted = onSlideCompleted,
        modifier = modifier,
        testTagPrefix = "slide_to_book"
    )
}

/**
 * 3. Home Page 2-Row × 4-Column Circular Photo Service Medallions (matching reference image):
 * Circular real salon photo + rose-gold rim + overlapping mini icon badge + blush-cream pill label.
 */
private data class CircularServiceTile(
    val label: String,
    val categoryKey: String?,
    val imageRes: Int,
    val icon: ImageVector
)

@Composable
fun HomeCircularServicesGrid(
    onCategorySelected: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val row1 = remember {
        listOf(
            CircularServiceTile("Hair Care", "Hair Care", R.drawable.img_cat_haircare, Icons.Default.ContentCut),
            CircularServiceTile("Make-up", "Makeup", R.drawable.img_product_makeup, Icons.Default.Brush),
            CircularServiceTile("Facial", "Facial", R.drawable.img_cat_facial, Icons.Default.Spa),
            CircularServiceTile("Nails", "Nails", R.drawable.img_cat_nails, Icons.Default.AutoAwesome)
        )
    }
    val row2 = remember {
        listOf(
            CircularServiceTile("Skin Care", "Skin Care", R.drawable.img_product_skincare, Icons.Default.FaceRetouchingNatural),
            CircularServiceTile("Waxing", "Waxing", R.drawable.img_cat_waxing, Icons.Default.WaterDrop),
            CircularServiceTile("Mehndi", "Mehndi", R.drawable.bridal_look_4, Icons.Default.LocalFlorist),
            CircularServiceTile("More", null, R.drawable.img_cat_spa_more, Icons.Default.GridView)
        )
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        listOf(row1, row2).forEach { rowItems ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                rowItems.forEach { item ->
                    val tagKey = item.label.lowercase().replace("-", "").replace(" ", "_")
                    Box(
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onCategorySelected(item.categoryKey) }
                            .padding(vertical = 2.dp)
                            .testTag("home_circle_$tagKey")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Circular Photo Medallion with crisp white + rose-pink border ring
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(76.dp)
                                    .shadow(
                                        elevation = 6.dp,
                                        shape = CircleShape,
                                        ambientColor = Color(0xFF9C275B).copy(alpha = 0.28f),
                                        spotColor = Color(0xFF9C275B).copy(alpha = 0.28f)
                                    )
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(
                                        width = 2.dp,
                                        brush = Brush.linearGradient(
                                            listOf(Color(0xFFC2185B), Color(0xFFF48FB1), RoseGoldBorder)
                                        ),
                                        shape = CircleShape
                                    )
                                    .padding(2.5.dp)
                                    .clip(CircleShape)
                            ) {
                                Image(
                                    painter = painterResource(id = item.imageRes),
                                    contentDescription = item.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            // Soft Blush-Cream Pill Label tucked right under the overlapping mini icon
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp, start = 1.dp, end = 1.dp)
                                    .shadow(
                                        elevation = 3.dp,
                                        shape = RoundedCornerShape(50),
                                        ambientColor = Color(0xFFD88AA5).copy(alpha = 0.32f),
                                        spotColor = Color(0xFFD88AA5).copy(alpha = 0.32f)
                                    )
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xFFFFFBFC),
                                                Color(0xFFFFE5EE)
                                            )
                                        )
                                    )
                                    .border(
                                        width = 1.dp,
                                        brush = Brush.linearGradient(
                                            listOf(Color.White, Color(0xFFF3B3C8))
                                        ),
                                        shape = RoundedCornerShape(50)
                                    )
                                    .padding(top = 12.dp, bottom = 6.dp, start = 4.dp, end = 4.dp)
                            ) {
                                Text(
                                    text = item.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4A182B),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Overlapping Circular Mini Icon Badge straddling the photo & label pill
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .padding(top = 60.dp)
                                .size(28.dp)
                                .shadow(
                                    elevation = 4.dp,
                                    shape = CircleShape,
                                    ambientColor = Color(0xFF880E4F).copy(alpha = 0.25f)
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.White, Color(0xFFFFE3EC))
                                    )
                                )
                                .border(
                                    width = 1.1.dp,
                                    color = Color(0xFFF5B6CA),
                                    shape = CircleShape
                                )
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = Color(0xFF7B113A),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4. Full Monthly Interactive Calendar (Present Date & Future Dates Only — Past Dates Disabled).
 */
@Composable
fun FullMonthDateCalendar(
    selectedDateKey: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val monthTitleFormatter = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }

    val todayCal = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val todayKey = remember { keyFormatter.format(todayCal.time) }
    val minYear = todayCal.get(Calendar.YEAR)
    val minMonth = todayCal.get(Calendar.MONTH)

    var displayedYear by remember { mutableIntStateOf(minYear) }
    var displayedMonth by remember { mutableIntStateOf(minMonth) }

    val canGoPrev = (displayedYear > minYear) || (displayedYear == minYear && displayedMonth > minMonth)

    val monthCalendar = remember(displayedYear, displayedMonth) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }
    val monthHeaderText = monthTitleFormatter.format(monthCalendar.time)

    // Build 6-week (or 5-week) Monday-first grid
    data class CalendarCell(
        val dayNumber: Int,
        val dateKey: String,
        val isCurrentMonth: Boolean,
        val isSelectable: Boolean,
        val isToday: Boolean
    )

    val cells = remember(displayedYear, displayedMonth) {
        val list = mutableListOf<CalendarCell>()
        val firstDayCal = monthCalendar.clone() as Calendar
        val dow = firstDayCal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2 .. Sat=7
        val mondayOffset = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
        firstDayCal.add(Calendar.DAY_OF_MONTH, -mondayOffset)

        val daysInMonth = monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = if (mondayOffset + daysInMonth > 35) 42 else 35

        for (i in 0 until totalCells) {
            val cellCal = firstDayCal.clone() as Calendar
            val key = keyFormatter.format(cellCal.time)
            val isCurrMonth = cellCal.get(Calendar.MONTH) == displayedMonth &&
                cellCal.get(Calendar.YEAR) == displayedYear
            val isPast = cellCal.before(todayCal)
            list.add(
                CalendarCell(
                    dayNumber = cellCal.get(Calendar.DAY_OF_MONTH),
                    dateKey = key,
                    isCurrentMonth = isCurrMonth,
                    isSelectable = !isPast,
                    isToday = key == todayKey
                )
            )
            firstDayCal.add(Calendar.DAY_OF_MONTH, 1)
        }
        list
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
        border = BorderStroke(1.2.dp, RoseGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("full_month_calendar")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Month Header with Prev / Next Arrows
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = monthHeaderText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF1E1A1D),
                    modifier = Modifier.padding(start = 6.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        enabled = canGoPrev,
                        onClick = {
                            if (displayedMonth == 0) {
                                displayedMonth = 11
                                displayedYear -= 1
                            } else {
                                displayedMonth -= 1
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("calendar_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Previous Month",
                            tint = if (canGoPrev) Color(0xFF1E1A1D) else Color(0xFFD0C6C9)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (displayedMonth == 11) {
                                displayedMonth = 0
                                displayedYear += 1
                            } else {
                                displayedMonth += 1
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("calendar_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Next Month",
                            tint = Color(0xFF1E1A1D)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Weekday Header Row (M T W T F S S)
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF8C7D82),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Calendar Weeks Grid
            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    week.forEach { cell ->
                        val isSelected = cell.dateKey == selectedDateKey
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        isSelected -> Color(0xFF1E1A1D)
                                        cell.isToday -> Color(0xFFFFEDF3)
                                        else -> Color.Transparent
                                    }
                                )
                                .then(
                                    if (cell.isToday && !isSelected) {
                                        Modifier.border(1.2.dp, RosePrimary, RoundedCornerShape(10.dp))
                                    } else Modifier
                                )
                                .clickable(enabled = cell.isSelectable) {
                                    onDateSelected(cell.dateKey)
                                    // If user tapped a future date from next month shown in trailing cells, jump to it
                                    if (!cell.isCurrentMonth) {
                                        val parsed = runCatching { keyFormatter.parse(cell.dateKey) }.getOrNull()
                                        if (parsed != null) {
                                            val c = Calendar.getInstance().apply { time = parsed }
                                            displayedYear = c.get(Calendar.YEAR)
                                            displayedMonth = c.get(Calendar.MONTH)
                                        }
                                    }
                                }
                                .testTag("calendar_day_${cell.dateKey}")
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = cell.dayNumber.toString(),
                                    fontSize = 13.5.sp,
                                    fontWeight = when {
                                        isSelected || cell.isToday -> FontWeight.ExtraBold
                                        cell.isSelectable -> FontWeight.SemiBold
                                        else -> FontWeight.Normal
                                    },
                                    color = when {
                                        isSelected -> Color.White
                                        !cell.isSelectable -> Color(0xFFC5BBC0)
                                        !cell.isCurrentMonth -> Color(0xFF7A6D72)
                                        cell.isToday -> RosePrimary
                                        else -> Color(0xFF1E1A1D)
                                    }
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .width(12.dp)
                                            .height(2.dp)
                                            .clip(RoundedCornerShape(1.dp))
                                            .background(Color.White)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 5. Compact Horizontal Date Calendar Strip (~98dp height) with optional expandable Full Month Calendar,
 * keeping time slots visible immediately below without scrolling.
 */
@Composable
fun CompactDateCalendar(
    selectedDateKey: String,
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val dayNameFormatter = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val monthShortFormatter = remember { SimpleDateFormat("MMM", Locale.getDefault()) }
    val monthHeaderFormatter = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()) }

    data class CompactDateItem(
        val dateKey: String,
        val topLabel: String,
        val dayNumber: String,
        val monthShort: String,
        val isToday: Boolean
    )

    val upcomingDates = remember {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        (0 until 30).map { offset ->
            val itemCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, offset) }
            val key = keyFormatter.format(itemCal.time)
            val label = when (offset) {
                0 -> "Today"
                1 -> "Tmrw"
                else -> dayNameFormatter.format(itemCal.time)
            }
            CompactDateItem(
                dateKey = key,
                topLabel = label,
                dayNumber = itemCal.get(Calendar.DAY_OF_MONTH).toString(),
                monthShort = monthShortFormatter.format(itemCal.time),
                isToday = offset == 0
            )
        }
    }

    val selectedMonthTitle = remember(selectedDateKey) {
        val parsed = runCatching { keyFormatter.parse(selectedDateKey) }.getOrNull()
        if (parsed != null) monthHeaderFormatter.format(parsed)
        else monthHeaderFormatter.format(Calendar.getInstance().time)
    }

    var showFullMonth by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("compact_date_calendar")
    ) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
            border = BorderStroke(1.2.dp, RoseGoldBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = HotPinkAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = selectedMonthTitle,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E1A1D)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFEDF3),
                        border = BorderStroke(0.9.dp, RoseGoldBorder),
                        modifier = Modifier
                            .clickable { showFullMonth = !showFullMonth }
                            .testTag("compact_calendar_expand_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (showFullMonth) "Hide Month" else "Full Month",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = HotPinkAccent
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = if (showFullMonth) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (showFullMonth) "Collapse calendar" else "Expand full calendar",
                                tint = HotPinkAccent,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(upcomingDates, key = { it.dateKey }) { item ->
                        val isSelected = item.dateKey == selectedDateKey
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .width(54.dp)
                                .height(62.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        isSelected -> Color(0xFF1E1A1D)
                                        item.isToday -> Color(0xFFFFEDF3)
                                        else -> Color.White.copy(alpha = 0.85f)
                                    }
                                )
                                .border(
                                    width = if (isSelected || item.isToday) 1.3.dp else 1.dp,
                                    color = when {
                                        isSelected -> Color(0xFF1E1A1D)
                                        item.isToday -> HotPinkAccent
                                        else -> RoseGoldBorder.copy(alpha = 0.7f)
                                    },
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable { onDateSelected(item.dateKey) }
                                .testTag("compact_day_${item.dateKey}")
                        ) {
                            Text(
                                text = item.topLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = when {
                                    isSelected -> Color.White.copy(alpha = 0.85f)
                                    item.isToday -> HotPinkAccent
                                    else -> Color(0xFF7A6D72)
                                },
                                maxLines = 1
                            )
                            Text(
                                text = item.dayNumber,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = when {
                                    isSelected -> Color.White
                                    item.isToday -> HotPinkAccent
                                    else -> Color(0xFF1E1A1D)
                                }
                            )
                            Text(
                                text = item.monthShort,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isSelected) Color(0xFFFF80AB) else Color(0xFF8C7D82),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = showFullMonth) {
            FullMonthDateCalendar(
                selectedDateKey = selectedDateKey,
                onDateSelected = { pickedKey ->
                    onDateSelected(pickedKey)
                    showFullMonth = false
                }
            )
        }
    }
}

