package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.model.ServiceItem
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary

fun resolveServiceImageRes(service: ServiceItem): Int {
    if (service.imageRes != 0) return service.imageRes
    return when {
        service.category.contains("Hair", ignoreCase = true) -> R.drawable.img_cat_haircare
        service.category.contains("Facial", ignoreCase = true) -> R.drawable.img_cat_facial
        service.category.contains("Skin", ignoreCase = true) -> R.drawable.img_product_skincare
        service.category.contains("Wax", ignoreCase = true) -> R.drawable.img_cat_waxing
        service.category.contains("Makeup", ignoreCase = true) -> R.drawable.img_product_makeup
        service.category.contains("Mehndi", ignoreCase = true) || service.category.contains("Mehandi", ignoreCase = true) -> R.drawable.bridal_look_4
        service.category.contains("Nail", ignoreCase = true) -> R.drawable.img_cat_nails
        service.category.contains("Spa", ignoreCase = true) -> R.drawable.img_cat_spa_more
        else -> R.drawable.img_cat_haircare
    }
}

@Composable
fun ServiceCard(
    service: ServiceItem,
    onClick: (ServiceItem) -> Unit,
    modifier: Modifier = Modifier,
    onBookClick: ((ServiceItem) -> Unit)? = null,
    isAdded: Boolean = false,
    onToggleAdd: ((ServiceItem) -> Unit)? = null,
    onImageClick: ((ServiceItem) -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = if (isAdded) BorderStroke(1.5.dp, RosePrimary) else BorderStroke(1.dp, Color(0xFFF3E5E8)),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isAdded) 4.dp else 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick(service) }
            .testTag("service_card_${service.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Category Badge + Duration Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = RoseContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = service.category,
                        color = RosePrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccessTime,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${service.durationMinutes} mins",
                        fontSize = 12.sp,
                        color = Color.Gray,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Body Row: Service Image + Title & Details
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(RoseContainer)
                        .clickable { (onImageClick ?: onClick).invoke(service) }
                        .testTag("service_image_${service.id}")
                ) {
                    Image(
                        painter = painterResource(id = resolveServiceImageRes(service)),
                        contentDescription = "View ${service.name} full image",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (onImageClick != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.ZoomIn,
                                contentDescription = "Full view",
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = service.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = service.description,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    StarRatingBar(rating = service.rating, reviewsCount = service.reviewsCount)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer Row: Price + Discount Badge + Add/Added (or Book Now) Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "₹${service.price.toInt()}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (service.originalPrice > service.price) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "₹${service.originalPrice.toInt()}",
                            fontSize = 12.5.sp,
                            color = Color.Gray,
                            textDecoration = TextDecoration.LineThrough,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val discountPct = (((service.originalPrice - service.price) / service.originalPrice) * 100).toInt()
                        Surface(
                            color = Color(0xFFE8F5E9),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "$discountPct% OFF",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                if (onToggleAdd != null) {
                    if (isAdded) {
                        OutlinedButton(
                            onClick = { onToggleAdd(service) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, RosePrimary),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color(0xFFFFEFF3),
                                contentColor = RosePrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("toggle_add_service_${service.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Added",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        Button(
                            onClick = { onToggleAdd(service) },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RosePrimary,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("toggle_add_service_${service.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Add",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                } else if (onBookClick != null) {
                    KhushiButton(
                        text = "Book Now",
                        onClick = { onBookClick(service) },
                        testTag = "book_now_${service.id}",
                        modifier = Modifier.height(40.dp)
                    )
                }
            }
        }
    }
}

