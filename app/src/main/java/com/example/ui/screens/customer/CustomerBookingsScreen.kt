package com.example.ui.screens.customer

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.RateReview
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Booking
import com.example.domain.model.BookingReview
import com.example.domain.model.BookingStatus
import com.example.domain.model.parseBookingNotesMetadata
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.viewmodel.ParlourViewModel

/**
 * My Bookings Screen -> Clicking any booking opens [9. Booking Detail] (Cancel / Reschedule / Review).
 */
@Composable
fun CustomerBookingsScreen(
    viewModel: ParlourViewModel,
    onNavigateBack: () -> Unit,
    onBookNewService: () -> Unit,
    onViewBookingDetail: (Long) -> Unit,
    onWriteReview: (Long) -> Unit = onViewBookingDetail,
    modifier: Modifier = Modifier
) {
    val bookings by viewModel.bookings.collectAsState()
    val reviews by viewModel.reviews.collectAsState()
    var selectedTab by remember { mutableStateOf("Upcoming") }

    val upcomingList = remember(bookings) {
        bookings.filter {
            it.status == BookingStatus.PENDING || it.status == BookingStatus.CONFIRMED || it.status == BookingStatus.IN_PROGRESS
        }
    }
    val completedList = remember(bookings) {
        bookings.filter { it.status == BookingStatus.COMPLETED }
    }
    val cancelledList = remember(bookings) {
        bookings.filter { it.status == BookingStatus.CANCELLED }
    }

    val displayed = when (selectedTab) {
        "Upcoming" -> upcomingList
        "Completed" -> completedList
        else -> cancelledList
    }

    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color(0xFF1E1A1D))
                }
                Text("My Bookings", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
            }
            Surface(shape = CircleShape, color = RoseContainer, modifier = Modifier.padding(end = 10.dp).size(36.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Sub-tabs: Upcoming / Completed / Cancelled
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            listOf(
                "Upcoming" to upcomingList.size,
                "Completed" to completedList.size,
                "Cancelled" to cancelledList.size
            ).forEach { (tab, count) ->
                val isSelected = selectedTab == tab
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) RosePrimary else Color.White,
                    border = BorderStroke(1.dp, if (isSelected) RosePrimary else Color(0xFFEBD8DF)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { selectedTab = tab }
                        .testTag("bookings_tab_${tab.lowercase()}")
                ) {
                    Text(
                        text = "$tab ($count)",
                        color = if (isSelected) Color.White else Color(0xFF4A4245),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
                    )
                }
            }
        }

        if (displayed.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(shape = CircleShape, color = RoseContainer, modifier = Modifier.size(64.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Spa, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(30.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No $selectedTab Bookings",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Explore services and book your next parlour visit.",
                        fontSize = 13.sp,
                        color = Color(0xFF7A6D72)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onBookNewService,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Book a Service", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(displayed, key = { idx, booking -> "cust_bk_${booking.id}_$idx" }) { _, booking ->
                    val review = reviews.firstOrNull { it.bookingId == booking.id }
                    CustomerBookingListCard(
                        booking = booking,
                        review = review,
                        onOpenDetail = { onViewBookingDetail(booking.id) },
                        onWriteReview = { onWriteReview(booking.id) }
                    )
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
    }
}

@Composable
private fun CustomerBookingListCard(
    booking: Booking,
    review: BookingReview?,
    onOpenDetail: () -> Unit,
    onWriteReview: () -> Unit
) {
    val statusColor = when (booking.status) {
        BookingStatus.CONFIRMED -> Color(0xFF2E7D32)
        BookingStatus.IN_PROGRESS -> Color(0xFF1565C0)
        BookingStatus.COMPLETED -> Color(0xFF6A1B9A)
        BookingStatus.CANCELLED -> Color(0xFFC62828)
        BookingStatus.PENDING -> Color(0xFFEF6C00)
    }

    val parsedNotes = remember(booking.notes) { parseBookingNotesMetadata(booking.notes) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFF2DCE2)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .testTag("booking_card_${booking.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = booking.bookingRef,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RosePrimary
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = booking.status.name.replace("_", " "),
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = booking.serviceName,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1A1D),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFF7A6D72), modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "${booking.date} • ${booking.timeSlot}",
                        fontSize = 12.5.sp,
                        color = Color(0xFF5A5255)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (parsedNotes.hasOfferDiscount && parsedNotes.originalAmount > booking.amount.toInt()) {
                        Text(
                            text = "₹${parsedNotes.originalAmount}",
                            fontSize = 12.5.sp,
                            color = Color(0xFF8E8085),
                            textDecoration = TextDecoration.LineThrough
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = "₹${booking.amount.toInt()}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (parsedNotes.hasOfferDiscount) Color(0xFF2E7D32) else Color(0xFF1E1A1D)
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
                        .testTag("booking_offer_badge_${booking.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalOffer,
                            contentDescription = "Offer Discount",
                            tint = Color(0xFF2E7D32),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Offer: ${parsedNotes.offerCodeAndTitle} • Saved ₹${parsedNotes.discountAmount}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B5E20),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Stylist: ${booking.staffName}",
                    fontSize = 12.sp,
                    color = Color(0xFF7A6D72)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "View Details",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = RosePrimary
                    )
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                }
            }

            // Completed -> Review shortcut right on card (opens [11. Review])
            if (booking.status == BookingStatus.COMPLETED) {
                if (review == null) {
                    OutlinedButton(
                        onClick = onWriteReview,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RosePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("booking_write_review_${booking.id}")
                    ) {
                        Icon(Icons.Default.RateReview, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Write a Review ★", color = RosePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFE8F5E9),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Reviewed • ${review.rating}/5 Stars",
                                color = Color(0xFF1B5E20),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
