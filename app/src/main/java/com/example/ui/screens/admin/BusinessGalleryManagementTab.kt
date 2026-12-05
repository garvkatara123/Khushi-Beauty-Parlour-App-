package com.example.ui.screens.admin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamAlt
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.ParlourViewModel
import java.io.ByteArrayOutputStream

private val GALLERY_CATEGORIES = listOf("Bridal", "Makeup", "Mehndi", "Hair", "Skin Care", "Nails")

/**
 * Compresses an image selected via the zero-permission Android Photo Picker into a compact
 * Base64 JPEG string (<= ~120 KB) so it syncs instantaneously across all customer devices via Firestore.
 */
fun compressPhotoUriToBase64(context: Context, uri: Uri): String? {
    return runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return null
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (maxDim / sampleSize > 720) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: return null
        val scaled = if (decoded.width > 720 || decoded.height > 720) {
            val scale = 720f / maxOf(decoded.width, decoded.height)
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            decoded
        }
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 68, out)
        val jpegBytes = out.toByteArray()
        Base64.encodeToString(jpegBytes, Base64.NO_WRAP)
    }.getOrNull()
}

fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
    if (base64.isBlank()) return null
    return runCatching {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
}

@Composable
fun GalleryPhotoImage(
    photo: GalleryPhoto,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val decodedBitmap = remember(photo.imageBase64) {
        decodeBase64ToImageBitmap(photo.imageBase64)
    }
    when {
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        photo.imageRes != 0 -> {
            Image(
                painter = painterResource(id = photo.imageRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
        else -> {
            Image(
                painter = painterResource(id = R.drawable.bridal_look_3),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = modifier
            )
        }
    }
}

/**
 * Admin & Super Admin Business Profile + Work Gallery Upload Manager.
 * Any photo uploaded here via zero-permission Android Photo Picker automatically syncs live
 * to every customer's Profile -> About & Gallery section!
 */
@Composable
fun BusinessGalleryManagementTab(
    viewModel: ParlourViewModel,
    actorRole: String = "Admin",
    showBusinessAboutSection: Boolean = false,
    showGoogleBusinessCard: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.parlourSettings.collectAsState()
    val galleryPhotos by viewModel.galleryPhotos.collectAsState()

    var aboutBioInput by remember(settings.aboutBio) { mutableStateOf(settings.aboutBio) }
    var parlourAddressInput by remember(settings.parlourAddress) { mutableStateOf(settings.parlourAddress) }

    var pendingPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var photoTitle by remember { mutableStateOf("") }
    var photoCategory by remember { mutableStateOf("Bridal") }
    var photoCaption by remember { mutableStateOf("") }

    // Google Play Policy Compliant zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = compressPhotoUriToBase64(context, uri)
            if (encoded != null && encoded.length <= 340_000) {
                pendingPhotoBase64 = encoded
                photoTitle = ""
                photoCaption = ""
            } else {
                Toast.makeText(
                    context,
                    "Could not process this image. Please pick a smaller photo.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("business_gallery_management_tab")
    ) {
        // 1. Business Profile About Editor (hidden in Admin's Business Gallery as requested)
        if (showBusinessAboutSection) {
            item {
                Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.2.dp, RoseGoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Business Profile & About Parlour",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF23191E)
                            )
                            Text(
                                text = "Automatically shown in every customer's Profile section",
                                fontSize = 11.sp,
                                color = Color(0xFF7A6D72)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = aboutBioInput,
                        onValueChange = { aboutBioInput = it },
                        label = { Text("About Khushi Beauty Parlour") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = parlourAddressInput,
                        onValueChange = { parlourAddressInput = it },
                        label = { Text("Parlour Address / Location") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            viewModel.updateParlourAbout(aboutBioInput, parlourAddressInput, actorRole)
                            Toast.makeText(context, "Business Profile saved & synced to customers!", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("save_parlour_about_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Business About", fontWeight = FontWeight.Bold)
                    }
                }
            }
            }
        }

        // 1b. Google Business Profile, Fixed Parlour Map Directions & Review Integration (shown only if enabled)
        if (showGoogleBusinessCard) {
            item {
                GoogleBusinessProfileIntegrationCard(
                    viewModel = viewModel,
                    actorRole = actorRole
                )
            }
        }

        // 2. Upload Past Client Work Photo Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard),
                border = BorderStroke(1.3.dp, HotPinkAccent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Client Work Gallery (${galleryPhotos.size} Photos)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF23191E)
                            )
                            Text(
                                text = "Upload past bridal, makeup, mehndi or hair photos — customers see them live automatically!",
                                fontSize = 11.5.sp,
                                color = Color(0xFF5A4E53)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HotPinkAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("upload_gallery_photo_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload Client Work Photo", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }

        // 3. Uploaded Gallery List (2-column pairs)
        items(galleryPhotos.chunked(2)) { pair ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                pair.forEach { photo ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, RoseGoldBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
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
                                        .padding(6.dp)
                                ) {
                                    Text(
                                        text = photo.category,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xDDFFFFFF),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .size(32.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            viewModel.deleteGalleryPhoto(photo.id)
                                            Toast.makeText(context, "Photo removed from gallery", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete Photo",
                                            tint = Color(0xFFC62828),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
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
                                Text(
                                    text = photo.uploadedAt.ifBlank { "Live Synced" },
                                    fontSize = 10.sp,
                                    color = HotPinkAccent,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    // Upload Photo Details Dialog
    val base64ToUpload = pendingPhotoBase64
    if (base64ToUpload != null) {
        val previewBitmap = remember(base64ToUpload) { decodeBase64ToImageBitmap(base64ToUpload) }
        AlertDialog(
            onDismissRequest = { pendingPhotoBase64 = null },
            title = { Text("Publish to Customer Gallery", fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap,
                            contentDescription = "Selected Photo Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    }
                    OutlinedTextField(
                        value = photoTitle,
                        onValueChange = { photoTitle = it },
                        label = { Text("Work Title (e.g. Royal Bridal Look)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GALLERY_CATEGORIES) { cat ->
                            FilterChip(
                                selected = photoCategory == cat,
                                onClick = { photoCategory = cat },
                                label = { Text(cat, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = HotPinkAccent,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = photoCaption,
                        onValueChange = { photoCaption = it },
                        label = { Text("Short Description (Optional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addGalleryPhoto(
                            title = photoTitle.ifBlank { "$photoCategory Client Look" },
                            category = photoCategory,
                            caption = photoCaption,
                            imageBase64 = base64ToUpload,
                            uploadedBy = settings.parlourName
                        )
                        pendingPhotoBase64 = null
                        Toast.makeText(
                            context,
                            "Photo uploaded! Automatically visible in every customer's Profile Gallery.",
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HotPinkAccent)
                ) {
                    Text("Publish Live", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPhotoBase64 = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Customer Profile Section: About Khushi Beauty Parlour + Live Auto-Synced Past Client Work Gallery.
 */
@Composable
fun ParlourAboutAndGallerySection(
    viewModel: ParlourViewModel,
    modifier: Modifier = Modifier
) {
    val settings by viewModel.parlourSettings.collectAsState()
    val galleryPhotos by viewModel.galleryPhotos.collectAsState()

    var selectedCategory by remember { mutableStateOf("All") }
    var zoomedPhoto by remember { mutableStateOf<GalleryPhoto?>(null) }

    val categories = remember(galleryPhotos) {
        listOf("All") + galleryPhotos.map { it.category }.distinct()
    }
    val filteredPhotos = remember(galleryPhotos, selectedCategory) {
        if (selectedCategory == "All") galleryPhotos
        else galleryPhotos.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = SoftPinkCreamCard.copy(alpha = 0.96f)),
        border = BorderStroke(1.3.dp, RoseGoldBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("customer_about_gallery_section")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            // About Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = HotPinkAccent, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "About & Our Work Gallery",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF23191E)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFFE8F5E9)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Icon(Icons.Default.CloudDone, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Live", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    }
                }
            }

            // Parlour About Bio Box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                border = BorderStroke(0.9.dp, RoseGoldBorder.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(12.dp)
                ) {
                    Text(
                        text = settings.parlourName,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = HotPinkAccent
                    )
                    Text(
                        text = settings.aboutBio,
                        fontSize = 12.5.sp,
                        color = Color(0xFF4A3D42),
                        lineHeight = 18.sp
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(settings.parlourAddress, fontSize = 11.5.sp, color = Color(0xFF6B5D62))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Schedule, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(settings.businessHours, fontSize = 11.5.sp, color = Color(0xFF6B5D62))
                        }
                    }
                }
            }

            // Category Filter Strip
            if (categories.size > 1) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    items(categories) { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (selected) HotPinkAccent else Color.White,
                            border = BorderStroke(1.dp, if (selected) HotPinkAccent else RoseGoldBorder),
                            modifier = Modifier.clickable { selectedCategory = cat }
                        ) {
                            Text(
                                text = cat,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else Color(0xFF4A3D42),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // 2-Column Client Work Showcase Grid
            if (filteredPhotos.isEmpty()) {
                Text(
                    text = "Parlour work photos will appear here automatically as soon as new looks are uploaded.",
                    fontSize = 12.sp,
                    color = Color(0xFF7A6D72)
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filteredPhotos.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { photo ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color.White),
                                    border = BorderStroke(1.dp, RoseGoldBorder.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { zoomedPhoto = photo }
                                        .testTag("gallery_photo_${photo.id}")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(0.92f)
                                    ) {
                                        GalleryPhotoImage(
                                            photo = photo,
                                            contentDescription = photo.title,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        colors = listOf(
                                                            Color.Transparent,
                                                            Color.Transparent,
                                                            Color(0xCC1E1418)
                                                        )
                                                    )
                                                )
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = HotPinkAccent.copy(alpha = 0.9f),
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(7.dp)
                                        ) {
                                            Text(
                                                text = photo.category,
                                                color = Color.White,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(9.dp)
                                        ) {
                                            Text(
                                                text = photo.title,
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (photo.uploadedAt.isNotBlank()) {
                                                Text(
                                                    text = photo.uploadedAt,
                                                    color = Color.White.copy(alpha = 0.85f),
                                                    fontSize = 10.sp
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
                }
            }
        }
    }

    // Full-Screen Photo Lightbox Viewer
    val activePhoto = zoomedPhoto
    if (activePhoto != null) {
        Dialog(
            onDismissRequest = { zoomedPhoto = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF1A1316),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp)
                    ) {
                        GalleryPhotoImage(
                            photo = activePhoto,
                            contentDescription = activePhoto.title,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color(0xAA000000),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .size(38.dp)
                        ) {
                            IconButton(onClick = { zoomedPhoto = null }) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                        }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = HotPinkAccent
                        ) {
                            Text(
                                text = activePhoto.category,
                                color = Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = activePhoto.title,
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (activePhoto.caption.isNotBlank()) {
                            Text(
                                text = activePhoto.caption,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                lineHeight = 18.sp
                            )
                        }
                        Text(
                            text = "By ${activePhoto.uploadedBy} • ${activePhoto.uploadedAt}",
                            color = SoftPinkCreamAlt.copy(alpha = 0.75f),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}
