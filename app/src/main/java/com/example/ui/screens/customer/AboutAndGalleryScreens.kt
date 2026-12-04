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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.domain.model.GalleryPhoto
import com.example.notifications.ParlourNotificationHelper
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.screens.admin.GalleryPhotoImage
import com.example.ui.theme.DeepRoseOfferEnd
import com.example.ui.theme.DeepRoseOfferStart
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamAlt
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.ParlourViewModel

/**
 * Dedicated "About Parlour" Screen opened from the Customer Profile button.
 * Live-synced with Admin / Super Admin Business Profile updates (bio, address, hours, contact).
 */
@Composable
fun AboutParlourScreen(
    viewModel: ParlourViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.parlourSettings.collectAsState()
    val services by viewModel.services.collectAsState()
    val galleryPhotos by viewModel.galleryPhotos.collectAsState()

    val cleanDial = settings.whatsappNumber.replace(" ", "").replace("-", "")
    val waDigits = cleanDial.filter { it.isDigit() }.ifBlank { "919410448040" }

    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("about_parlour_screen")
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SoftPinkCreamCard.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, RoseGoldBorder),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("about_parlour_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = HotPinkAccent
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "About Parlour",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF23191E)
                    )
                    Text(
                        text = settings.parlourName,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = HotPinkAccent
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                // Hero Parlour Brand Banner
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.97f)),
                    border = BorderStroke(1.3.dp, RoseGoldBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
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
                                            listOf(
                                                DeepRoseOfferStart.copy(alpha = 0.85f),
                                                DeepRoseOfferEnd.copy(alpha = 0.45f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(16.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SoftPinkCreamCard,
                                    border = BorderStroke(2.dp, Color.White),
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.khushi_logo),
                                        contentDescription = settings.parlourName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = settings.parlourName,
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = "Verified",
                                            tint = Color(0xFFFFE082),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Text(
                                        text = "Bridal Makeup • Skin • Hair • Mehndi",
                                        color = Color.White.copy(alpha = 0.92f),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = HotPinkAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Our Story & Promise",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF23191E)
                                )
                            }
                            Text(
                                text = settings.aboutBio.ifBlank {
                                    "Welcome to ${settings.parlourName} — your trusted destination for Bridal Makeup, HD Party Looks, Skin Care, Hair Styling & Mehndi."
                                },
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = Color(0xFF4A3D42)
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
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
                                        Text("${services.size}+", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = HotPinkAccent)
                                        Text("Beauty Services", fontSize = 11.sp, color = Color(0xFF6B5D62), fontWeight = FontWeight.SemiBold)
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
                                        Text("${galleryPhotos.size}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = HotPinkAccent)
                                        Text("Work Showcase", fontSize = 11.sp, color = Color(0xFF6B5D62), fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Address, Timings & Contact Details Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.97f)),
                    border = BorderStroke(1.2.dp, RoseGoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Storefront, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Parlour Details", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF23191E))
                        }

                        HorizontalDivider(color = RoseGoldBorder.copy(alpha = 0.35f))

                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Address", fontSize = 11.5.sp, color = Color(0xFF7A6D72), fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = settings.parlourAddress.ifBlank { "Hathras, Uttar Pradesh" },
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF23191E)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Opening Hours", fontSize = 11.5.sp, color = Color(0xFF7A6D72), fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = settings.businessHours,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF23191E)
                                )
                            }
                        }

                        Button(
                            onClick = {
                                ParlourNotificationHelper.openParlourDirections(
                                    context = context,
                                    parlourName = settings.parlourName,
                                    parlourAddress = settings.parlourAddress,
                                    customMapsUrl = settings.parlourMapsUrl
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("about_parlour_directions_button")
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Get Directions on Google Maps", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }

                        val googleProfileUrl = settings.googleBusinessProfileUrl.ifBlank { settings.googleReviewUrl }
                        if (googleProfileUrl.isNotBlank()) {
                            OutlinedButton(
                                onClick = { ParlourNotificationHelper.openExternalUrl(context, googleProfileUrl) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, HotPinkAccent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 46.dp)
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Google Business Profile", color = HotPinkAccent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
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
                                Text("Call Now", color = RosePrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Button(
                                onClick = {
                                    val msg = Uri.encode("Hello ${settings.parlourName}! I visited your About page and want to book a service.")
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

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Dedicated "Parlour Gallery" Screen opened from the Customer Profile button.
 * Live-synced with every photo Admin / Super Admin uploads in Business Gallery.
 */
@Composable
fun ParlourGalleryScreen(
    viewModel: ParlourViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.parlourSettings.collectAsState()
    val galleryPhotos by viewModel.galleryPhotos.collectAsState()

    var selectedCategory by remember { mutableStateOf("All") }
    var zoomedPhoto by remember { mutableStateOf<GalleryPhoto?>(null) }

    val categories = remember(galleryPhotos) {
        listOf("All") + galleryPhotos.map { it.category }.filter { it.isNotBlank() }.distinct()
    }
    val visiblePhotos = remember(galleryPhotos, selectedCategory) {
        if (selectedCategory == "All") galleryPhotos
        else galleryPhotos.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .testTag("parlour_gallery_screen")
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SoftPinkCreamCard.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, RoseGoldBorder),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("parlour_gallery_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = HotPinkAccent
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Parlour Gallery",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF23191E)
                    )
                    Text(
                        text = "${settings.parlourName} • ${galleryPhotos.size} Real Work Photos",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = HotPinkAccent
                    )
                }
            }

            // Category Filter Strip
            if (categories.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HotPinkAccent,
                                selectedLabelColor = Color.White,
                                containerColor = SoftPinkCreamCard
                            )
                        )
                    }
                }
            }

            if (visiblePhotos.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard),
                        border = BorderStroke(1.2.dp, RoseGoldBorder)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                tint = HotPinkAccent,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Parlour Gallery Coming Soon",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF23191E)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "New client makeover photos uploaded by ${settings.parlourName} appear here automatically.",
                                fontSize = 12.5.sp,
                                color = Color(0xFF6B5D62)
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(visiblePhotos.chunked(2)) { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { photo ->
                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = BorderStroke(1.1.dp, RoseGoldBorder),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { zoomedPhoto = photo }
                                        .testTag("gallery_photo_${photo.id}")
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(0.95f)
                                        ) {
                                            GalleryPhotoImage(
                                                photo = photo,
                                                contentDescription = photo.title,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xCC1E1A1D),
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(8.dp)
                                            ) {
                                                Text(
                                                    text = photo.category,
                                                    color = Color.White,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(
                                                text = photo.title,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF23191E),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (photo.caption.isNotBlank()) {
                                                Text(
                                                    text = photo.caption,
                                                    fontSize = 11.sp,
                                                    color = Color(0xFF6B5D62),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }

    // Fullscreen Lightbox Zoom Viewer
    zoomedPhoto?.let { photo ->
        Dialog(
            onDismissRequest = { zoomedPhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .statusBarsPadding()
            ) {
                GalleryPhotoImage(
                    photo = photo,
                    contentDescription = photo.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.85f)
                        .align(Alignment.Center)
                        .padding(12.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.22f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(48.dp)
                ) {
                    IconButton(onClick = { zoomedPhoto = null }, modifier = Modifier.fillMaxSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    color = Color(0xDD1A1417),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = photo.category.uppercase(),
                            color = Color(0xFFFF80AB),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = photo.title,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (photo.caption.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = photo.caption,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
