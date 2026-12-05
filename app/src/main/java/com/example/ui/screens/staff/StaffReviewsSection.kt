package com.example.ui.screens.staff

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Booking
import com.example.domain.model.BookingReview
import com.example.domain.model.BookingStatus
import com.example.ui.screens.admin.decodeBase64ToImageBitmap
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamAlt
import com.example.ui.theme.SoftPinkCreamCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun currentStaffTodayKey(now: Date = Date()): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)
}

/**
 * Automatically returns this staff member's active bookings scheduled for today's date.
 */
internal fun filterStaffTodayBookings(
    staffBookings: List<Booking>,
    todayDateKey: String = currentStaffTodayKey()
): List<Booking> {
    return staffBookings
        .filter { booking ->
            booking.date.trim() == todayDateKey &&
                (booking.status == BookingStatus.PENDING ||
                    booking.status == BookingStatus.CONFIRMED ||
                    booking.status == BookingStatus.IN_PROGRESS)
        }
        .sortedBy { it.timeSlot }
}

/**
 * Returns all upcoming/active bookings for this staff member (sorted chronologically).
 */
internal fun filterStaffActiveUpcomingBookings(
    staffBookings: List<Booking>
): List<Booking> {
    return staffBookings
        .filter { booking ->
            booking.status == BookingStatus.PENDING ||
                booking.status == BookingStatus.CONFIRMED ||
                booking.status == BookingStatus.IN_PROGRESS
        }
        .sortedWith(compareBy<Booking> { it.date }.thenBy { it.timeSlot })
}

/**
 * Returns all completed bookings for this staff member.
 */
internal fun filterStaffCompletedBookings(
    staffBookings: List<Booking>
): List<Booking> {
    return staffBookings
        .filter { it.status == BookingStatus.COMPLETED }
        .sortedByDescending { it.id }
}

/**
 * Privacy rule: Hide customer phone numbers from Staff once a booking is Completed (or Cancelled)
 * so customers are never contacted privately outside the parlour after service completion.
 */
internal fun shouldHideCustomerPhoneForStaff(status: BookingStatus): Boolean {
    return status == BookingStatus.COMPLETED || status == BookingStatus.CANCELLED
}

/**
 * Returns customer reviews specifically for this logged-in staff member.
 */
internal fun filterStaffReviews(
    allReviews: List<BookingReview>,
    staffBookings: List<Booking>,
    staffFullName: String
): List<BookingReview> {
    val cleanStaffName = staffFullName.trim()
    val staffBookingIds = staffBookings.map { it.id }.toSet()
    return allReviews
        .filter { review ->
            (cleanStaffName.isNotBlank() && review.staffName.equals(cleanStaffName, ignoreCase = true)) ||
                (review.bookingId > 0L && review.bookingId in staffBookingIds)
        }
        .sortedByDescending { it.id }
}

@Composable
internal fun StaffReviewsTabContent(
    reviews: List<BookingReview>,
    staffName: String,
    modifier: Modifier = Modifier
) {
    if (reviews.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(32.dp)
                .testTag("staff_reviews_empty"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(RoseContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.RateReview,
                        contentDescription = null,
                        tint = RosePrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "No Customer Reviews Yet",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1A1D)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "When customers rate your completed services, their feedback will appear here.",
                    fontSize = 12.5.sp,
                    color = Color(0xFF7A6D72)
                )
            }
        }
        return
    }

    val averageRating = remember(reviews) {
        reviews.map { it.rating }.average()
    }
    val fiveStarCount = remember(reviews) {
        reviews.count { it.rating == 5 }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("staff_reviews_list")
    ) {
        // Rating Summary Banner
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.horizontalGradient(listOf(Color(0xFF880E4F), HotPinkAccent))
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Customer Feedback for $staffName",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = String.format(Locale.US, "%.1f", averageRating),
                                    color = Color.White,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD54F),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = "${reviews.size} total review${if (reviews.size == 1) "" else "s"} • $fiveStarCount five-star ratings",
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 11.5.sp
                            )
                        }
                    }
                }
            }
        }

        itemsIndexed(reviews, key = { idx, review -> "staff_rev_${review.id}_$idx" }) { _, review ->
            StaffReviewCard(review = review)
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StaffReviewCard(review: BookingReview) {
    val photoBitmap = remember(review.photoBase64) {
        decodeBase64ToImageBitmap(review.photoBase64)
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard),
        border = BorderStroke(1.dp, RoseGoldBorder.copy(alpha = 0.8f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("staff_review_card_${review.id}")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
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
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(RoseContainer)
                    ) {
                        Text(
                            text = review.customerName.trim().take(1).uppercase().ifBlank { "C" },
                            color = RosePrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = review.customerName.ifBlank { "Customer" },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E1A1D),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${review.serviceName}${if (review.createdAt.isNotBlank()) " • ${review.createdAt}" else ""}",
                            fontSize = 11.5.sp,
                            color = Color(0xFF7A6D72),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFF8E1),
                    border = BorderStroke(1.dp, Color(0xFFFFD54F))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "${review.rating} stars",
                            tint = Color(0xFFFFB300),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${review.rating}/5",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF795548)
                        )
                    }
                }
            }

            // Star Strip
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (star in 1..5) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = if (star <= review.rating) Color(0xFFFFB300) else Color(0xFFE0D4D8),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            if (review.comment.isNotBlank()) {
                Text(
                    text = "\"${review.comment}\"",
                    fontSize = 13.5.sp,
                    color = Color(0xFF2B2125),
                    lineHeight = 19.sp
                )
            }

            if (review.tags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    review.tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SoftPinkCreamAlt,
                            border = BorderStroke(0.8.dp, RoseGoldBorder.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = tag,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RosePrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            if (photoBitmap != null) {
                Image(
                    bitmap = photoBitmap,
                    contentDescription = "Customer review photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}
