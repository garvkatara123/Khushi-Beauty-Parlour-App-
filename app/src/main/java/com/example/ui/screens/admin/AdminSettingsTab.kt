package com.example.ui.screens.admin

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.firebase.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.firebase.DELEGATED_ADMIN_EMAIL
import com.example.domain.model.ParlourSettings
import com.example.domain.model.displayAdminId
import com.example.domain.model.displaySuperAdminId
import com.example.domain.model.displayUniqueId
import com.example.ui.components.AppDownloadQrSettingsCard
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.viewmodel.ParlourViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

enum class AdminSettingsSection(
    val label: String,
    val isBrandSubItem: Boolean = false
) {
    BRAND_DETAILS("Brand details", isBrandSubItem = true),
    APPEARANCE("Appearance", isBrandSubItem = true),
    CONTACT_DETAILS("Contact details", isBrandSubItem = true),
    LOCATION("Location", isBrandSubItem = true),
    BUSINESS_HOURS("Business hours", isBrandSubItem = true),
    YOUR_LINKS("Your links", isBrandSubItem = true),
    YOUR_PROFILE("Your profile"),
    YOUR_TEAM("Your team"),
    SERVICES("Services"),
    GENERAL("General")
}

private data class BrandAccentOption(val label: String, val hex: String, val color: Color)

private val brandAccentOptions = listOf(
    BrandAccentOption("Rose Glam", "#C2185B", Color(0xFFC2185B)),
    BrandAccentOption("Royal Plum", "#7B1FA2", Color(0xFF7B1FA2)),
    BrandAccentOption("Emerald Gold", "#1B5E4A", Color(0xFF1B5E4A)),
    BrandAccentOption("Deep Berry", "#880E4F", Color(0xFF880E4F))
)

@Composable
fun AdminSettingsTab(
    viewModel: ParlourViewModel,
    actorRole: String = "Admin",
    isSuperAdmin: Boolean = false,
    onNavigateToStaff: () -> Unit = {},
    onNavigateToServices: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.parlourSettings.collectAsState()
    val staffList by viewModel.staffList.collectAsState()
    val services by viewModel.services.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val isSyncActive by viewModel.isFirestoreSyncActive.collectAsState()
    val cloudEmail by viewModel.cloudUserEmail.collectAsState()
    val syncError by viewModel.firestoreSyncError.collectAsState()

    var activeSection by remember { mutableStateOf(AdminSettingsSection.BRAND_DETAILS) }
    var isBrandExpanded by remember { mutableStateOf(true) }

    // Brand completion percentage calculation
    val completionPercent = remember(settings) {
        val checks = listOf(
            settings.parlourName.isNotBlank(),
            settings.aboutBio.isNotBlank(),
            settings.whatsappNumber.isNotBlank(),
            settings.parlourAddress.isNotBlank(),
            settings.businessHours.isNotBlank(),
            settings.parlourUpiId.isNotBlank(),
            settings.brandBannerBase64.isNotBlank(),
            settings.brandLogoBase64.isNotBlank(),
            settings.googleBusinessProfileUrl.isNotBlank() || settings.googleReviewUrl.isNotBlank(),
            settings.instagramUrl.isNotBlank() || settings.facebookUrl.isNotBlank() || settings.websiteUrl.isNotBlank()
        )
        ((checks.count { it } * 100) / checks.size).coerceIn(10, 100)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFCFAFB))
    ) {
        val isTwoPane = maxWidth >= 600.dp

        if (isTwoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Left sidebar modeled after reference screenshot
                Surface(
                    color = Color.White,
                    modifier = Modifier
                        .width(232.dp)
                        .fillMaxHeight()
                ) {
                    AdminSettingsSidebarMenu(
                        activeSection = activeSection,
                        isBrandExpanded = isBrandExpanded,
                        onToggleBrand = { isBrandExpanded = !isBrandExpanded },
                        onSelectSection = { activeSection = it }
                    )
                }
                VerticalDivider(color = Color(0xFFEEE6EA))
                // Right content area
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    item {
                        SettingsSectionHeader(
                            section = activeSection,
                            completionPercent = completionPercent
                        )
                    }
                    item {
                        AdminSettingsSectionContent(
                            section = activeSection,
                            settings = settings,
                            isSuperAdmin = isSuperAdmin,
                            actorRole = actorRole,
                            staffCount = staffList.size,
                            staffPreview = staffList.take(5).map { it.fullName to it.displayUniqueId() },
                            servicesCount = services.size,
                            customersCount = customers.size,
                            isSyncActive = isSyncActive,
                            cloudEmail = cloudEmail,
                            syncError = syncError,
                            viewModel = viewModel,
                            context = context,
                            scope = scope,
                            onNavigateToStaff = onNavigateToStaff,
                            onNavigateToServices = onNavigateToServices
                        )
                    }
                }
            }
        } else {
            // Compact phone layout: horizontal chips + clean card content
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(
                    color = Color.White,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = RosePrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Settings",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF1E1A1D)
                                )
                            }
                            CompletionRingChip(percent = completionPercent)
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(AdminSettingsSection.entries) { sec ->
                                val selected = activeSection == sec
                                FilterChip(
                                    selected = selected,
                                    onClick = { activeSection = sec },
                                    label = {
                                        Text(
                                            text = sec.label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RosePrimary,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color(0xFFF8F1F4)
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("settings_chip_${sec.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        SettingsSectionHeader(
                            section = activeSection,
                            completionPercent = completionPercent,
                            showRing = false
                        )
                    }
                    item {
                        AdminSettingsSectionContent(
                            section = activeSection,
                            settings = settings,
                            isSuperAdmin = isSuperAdmin,
                            actorRole = actorRole,
                            staffCount = staffList.size,
                            staffPreview = staffList.take(5).map { it.fullName to it.displayUniqueId() },
                            servicesCount = services.size,
                            customersCount = customers.size,
                            isSyncActive = isSyncActive,
                            cloudEmail = cloudEmail,
                            syncError = syncError,
                            viewModel = viewModel,
                            context = context,
                            scope = scope,
                            onNavigateToStaff = onNavigateToStaff,
                            onNavigateToServices = onNavigateToServices
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSettingsSidebarMenu(
    activeSection: AdminSettingsSection,
    isBrandExpanded: Boolean,
    onToggleBrand: () -> Unit,
    onSelectSection: (AdminSettingsSection) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Settings",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF1E1A1D),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
        item {
            val brandActive = activeSection.isBrandSubItem
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (brandActive) Color(0xFFF3F1F2) else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleBrand)
                    .testTag("settings_menu_your_brand")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = Color(0xFF1E1A1D),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Your brand",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1E1A1D)
                        )
                    }
                    Icon(
                        imageVector = if (isBrandExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = Color(0xFF5A5255),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        item {
            AnimatedVisibility(visible = isBrandExpanded) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(start = 18.dp, top = 2.dp, bottom = 6.dp)
                ) {
                    AdminSettingsSection.entries.filter { it.isBrandSubItem }.forEach { sec ->
                        val selected = activeSection == sec
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSelectSection(sec) }
                                .padding(horizontal = 8.dp)
                                .testTag("settings_menu_${sec.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(2.5.dp)
                                    .height(22.dp)
                                    .background(if (selected) RosePrimary else Color.Transparent)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = sec.label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) Color(0xFF1E1A1D) else Color(0xFF4F474A)
                            )
                        }
                    }
                }
            }
        }
        items(AdminSettingsSection.entries.filter { !it.isBrandSubItem }) { sec ->
            val icon = when (sec) {
                AdminSettingsSection.YOUR_PROFILE -> Icons.Default.PersonOutline
                AdminSettingsSection.YOUR_TEAM -> Icons.Default.Groups
                AdminSettingsSection.SERVICES -> Icons.Default.FormatListBulleted
                AdminSettingsSection.GENERAL -> Icons.Default.Tune
                else -> Icons.Default.Settings
            }
            val selected = activeSection == sec
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (selected) Color(0xFFF3F1F2) else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectSection(sec) }
                    .testTag("settings_menu_${sec.name.lowercase()}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) RosePrimary else Color(0xFF1E1A1D),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = sec.label,
                        fontSize = 13.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = Color(0xFF1E1A1D)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(
    section: AdminSettingsSection,
    completionPercent: Int,
    showRing: Boolean = true
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = if (section.isBrandSubItem) "Your brand • ${section.label}" else section.label,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF1E1A1D),
            modifier = Modifier.weight(1f)
        )
        if (showRing) {
            CompletionRingChip(percent = completionPercent)
        }
    }
}

@Composable
private fun CompletionRingChip(percent: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(
            progress = { percent / 100f },
            color = RosePrimary,
            trackColor = Color(0xFFE6DFE2),
            strokeWidth = 3.dp,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "$percent% complete",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF6B6266)
        )
    }
}

@Composable
private fun AdminSettingsSectionContent(
    section: AdminSettingsSection,
    settings: ParlourSettings,
    isSuperAdmin: Boolean,
    actorRole: String,
    staffCount: Int,
    staffPreview: List<Pair<String, String>>,
    servicesCount: Int,
    customersCount: Int,
    isSyncActive: Boolean,
    cloudEmail: String?,
    syncError: String?,
    viewModel: ParlourViewModel,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope,
    onNavigateToStaff: () -> Unit,
    onNavigateToServices: () -> Unit
) {
    when (section) {
        AdminSettingsSection.BRAND_DETAILS -> BrandDetailsCard(
            settings = settings,
            actorRole = actorRole,
            viewModel = viewModel,
            context = context,
            scope = scope
        )
        AdminSettingsSection.APPEARANCE -> AppearanceSettingsCard(
            settings = settings,
            actorRole = actorRole,
            viewModel = viewModel,
            context = context
        )
        AdminSettingsSection.CONTACT_DETAILS -> ContactDetailsCard(
            settings = settings,
            actorRole = actorRole,
            viewModel = viewModel,
            context = context
        )
        AdminSettingsSection.LOCATION -> LocationSettingsCard(
            settings = settings,
            actorRole = actorRole,
            viewModel = viewModel,
            context = context
        )
        AdminSettingsSection.BUSINESS_HOURS -> BusinessHoursSettingsCard(
            settings = settings,
            actorRole = actorRole,
            viewModel = viewModel,
            context = context
        )
        AdminSettingsSection.YOUR_LINKS -> LinksSettingsCard(
            settings = settings,
            actorRole = actorRole,
            viewModel = viewModel,
            context = context
        )
        AdminSettingsSection.YOUR_PROFILE -> AdminProfileSettingsCard(
            settings = settings,
            isSuperAdmin = isSuperAdmin,
            actorRole = actorRole,
            cloudEmail = cloudEmail,
            isSyncActive = isSyncActive,
            syncError = syncError,
            viewModel = viewModel,
            context = context
        )
        AdminSettingsSection.YOUR_TEAM -> TeamSummarySettingsCard(
            staffCount = staffCount,
            staffPreview = staffPreview,
            onNavigateToStaff = onNavigateToStaff
        )
        AdminSettingsSection.SERVICES -> ServicesSummarySettingsCard(
            servicesCount = servicesCount,
            onNavigateToServices = onNavigateToServices
        )
        AdminSettingsSection.GENERAL -> GeneralSettingsCard(
            settings = settings,
            customersCount = customersCount,
            staffCount = staffCount,
            servicesCount = servicesCount,
            cloudEmail = cloudEmail,
            isSyncActive = isSyncActive,
            viewModel = viewModel,
            context = context
        )
    }
}

@Composable
private fun BrandDetailsCard(
    settings: ParlourSettings,
    actorRole: String,
    viewModel: ParlourViewModel,
    context: Context,
    scope: kotlinx.coroutines.CoroutineScope
) {
    var businessName by remember(settings.parlourName) { mutableStateOf(settings.parlourName) }
    var aboutBio by remember(settings.aboutBio) { mutableStateOf(settings.aboutBio) }
    var bannerBase64 by remember(settings.brandBannerBase64) { mutableStateOf(settings.brandBannerBase64) }
    var logoBase64 by remember(settings.brandLogoBase64) { mutableStateOf(settings.brandLogoBase64) }

    val bannerBitmap = remember(bannerBase64) { decodeBase64Bitmap(bannerBase64) }
    val logoBitmap = remember(logoBase64) { decodeBase64Bitmap(logoBase64) }

    val bannerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val encoded = encodeUriToJpegBase64(context, uri, maxWidth = 1080, maxBytes = 210_000)
                if (encoded != null) {
                    bannerBase64 = encoded
                    Toast.makeText(context, "Banner ready! Tap Save to publish live.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not process selected banner image.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val encoded = encodeUriToJpegBase64(context, uri, maxWidth = 420, maxBytes = 140_000)
                if (encoded != null) {
                    logoBase64 = encoded
                    Toast.makeText(context, "Logo ready! Tap Save to publish live.", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Could not process selected logo image.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEDE3E7)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text("Brand details", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))

            // Cover banner with Edit / Delete buttons (matching reference screenshot)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF880E4F), RosePrimary, Color(0xFFE91E63)))
                    )
            ) {
                if (bannerBitmap != null) {
                    Image(
                        bitmap = bannerBitmap.asImageBitmap(),
                        contentDescription = "Brand Cover Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.khushi_logo),
                            contentDescription = "Default Brand Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = businessName.ifBlank { "Khushi Beauty Parlour" },
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable {
                                bannerPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("settings_banner_edit_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit banner", tint = Color(0xFF1E1A1D), modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { bannerBase64 = "" }
                            .testTag("settings_banner_delete_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete banner",
                                tint = Color(0xFFC62828),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = "1200 × 400px recommended • JPG, JPEG and PNG files only",
                fontSize = 11.5.sp,
                color = Color(0xFF7A6D72)
            )

            // Circular Brand Logo row (matching reference screenshot)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .border(1.dp, Color(0xFFE8DCE0), CircleShape)
                        .background(Color(0xFFF6F1ED))
                ) {
                    if (logoBitmap != null) {
                        Image(
                            bitmap = logoBitmap.asImageBitmap(),
                            contentDescription = "Brand Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.khushi_logo),
                            contentDescription = "Khushi Beauty Parlour Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    Text("Brand logo", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E1A1D))
                    Text(
                        text = "200 × 200px recommended • Shows across app",
                        fontSize = 11.5.sp,
                        color = Color(0xFF7A6D72)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = {
                                logoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            shape = RoundedCornerShape(24.dp),
                            border = BorderStroke(1.dp, Color(0xFFD5CDD0)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_logo_edit_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp), tint = Color(0xFF1E1A1D))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit", fontSize = 13.sp, color = Color(0xFF1E1A1D), fontWeight = FontWeight.SemiBold)
                        }
                        IconButton(
                            onClick = { logoBase64 = "" },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("settings_logo_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Reset brand logo to default",
                                tint = Color(0xFF7A6D72)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = businessName,
                onValueChange = { businessName = it },
                label = { Text("Business name") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_business_name_input")
            )

            OutlinedTextField(
                value = aboutBio,
                onValueChange = { aboutBio = it },
                label = { Text("About your parlour") },
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_about_bio_input")
            )

            Button(
                onClick = {
                    val res = viewModel.updateBrandSettings(
                        parlourName = businessName,
                        aboutBio = aboutBio,
                        brandBannerBase64 = bannerBase64,
                        brandLogoBase64 = logoBase64,
                        actorRole = actorRole
                    )
                    res.onSuccess {
                        Toast.makeText(context, "Brand details saved & live synced!", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Save failed", Toast.LENGTH_SHORT).show()
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("settings_save_brand_button")
            ) {
                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Brand Details", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AppearanceSettingsCard(
    settings: ParlourSettings,
    actorRole: String,
    viewModel: ParlourViewModel,
    context: Context
) {
    var selectedHex by remember(settings.themeAccentHex) { mutableStateOf(settings.themeAccentHex) }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEDE3E7)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Palette, contentDescription = null, tint = RosePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Brand Accent Theme", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Text("Choose the signature accent colour saved with your brand profile.", fontSize = 12.sp, color = Color(0xFF7A6D72))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                brandAccentOptions.forEach { opt ->
                    val isSelected = selectedHex.equals(opt.hex, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) opt.color.copy(alpha = 0.08f) else Color(0xFFFAF6F8),
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) opt.color else Color(0xFFEBE0E4)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedHex = opt.hex }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(opt.color)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(opt.label, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = opt.color, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    viewModel.updateBrandSettings(themeAccentHex = selectedHex, actorRole = actorRole)
                    Toast.makeText(context, "Appearance saved!", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Save Appearance", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ContactDetailsCard(
    settings: ParlourSettings,
    actorRole: String,
    viewModel: ParlourViewModel,
    context: Context
) {
    var phone by remember(settings.whatsappNumber) { mutableStateOf(settings.whatsappNumber) }
    var upiId by remember(settings.parlourUpiId) { mutableStateOf(settings.parlourUpiId) }
    var gbpEmail by remember(settings.googleBusinessEmail) { mutableStateOf(settings.googleBusinessEmail) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEDE3E7)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Phone, contentDescription = null, tint = RosePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Contact & Payment Details", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Parlour Phone / WhatsApp") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = upiId,
                onValueChange = { upiId = it },
                label = { Text("UPI ID (for QR & Push Payments)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = gbpEmail,
                onValueChange = { gbpEmail = it },
                label = { Text("Google Business Profile Email") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            InfoKeyBadgeRow(label = "Admin Live Email", value = DELEGATED_ADMIN_EMAIL)
            InfoKeyBadgeRow(label = "Super Admin Email", value = BOOTSTRAPPED_ADMIN_EMAIL)
            Button(
                onClick = {
                    val res = viewModel.updateBrandSettings(
                        whatsappNumber = phone,
                        parlourUpiId = upiId,
                        googleBusinessEmail = gbpEmail,
                        actorRole = actorRole
                    )
                    res.onSuccess {
                        Toast.makeText(context, "Contact details saved & synced!", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Invalid input", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Save Contact Details", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LocationSettingsCard(
    settings: ParlourSettings,
    actorRole: String,
    viewModel: ParlourViewModel,
    context: Context
) {
    var address by remember(settings.parlourAddress) { mutableStateOf(settings.parlourAddress) }
    var mapsUrl by remember(settings.parlourMapsUrl) { mutableStateOf(settings.parlourMapsUrl) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEDE3E7)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = RosePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Parlour Location & Maps", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Full Address") },
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = mapsUrl,
                onValueChange = { mapsUrl = it },
                label = { Text("Google Maps Pin URL") },
                placeholder = { Text("https://maps.google.com/?q=Khushi+Beauty+Parlour") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        viewModel.updateBrandSettings(
                            parlourAddress = address,
                            parlourMapsUrl = mapsUrl,
                            actorRole = actorRole
                        )
                        Toast.makeText(context, "Location saved!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Save Location", fontWeight = FontWeight.Bold)
                }
                if (mapsUrl.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(mapsUrl.trim())))
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.OpenInNew, contentDescription = "Open Maps", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun BusinessHoursSettingsCard(
    settings: ParlourSettings,
    actorRole: String,
    viewModel: ParlourViewModel,
    context: Context
) {
    var hours by remember(settings.businessHours) { mutableStateOf(settings.businessHours) }
    val presets = listOf("10:00 AM - 8:00 PM", "9:30 AM - 8:30 PM", "10:00 AM - 9:00 PM", "11:00 AM - 7:30 PM")

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEDE3E7)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Schedule, contentDescription = null, tint = RosePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Business Hours", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = hours,
                onValueChange = { hours = it },
                label = { Text("Daily Opening Hours") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Text("Quick Presets", fontSize = 12.sp, color = Color(0xFF7A6D72), fontWeight = FontWeight.SemiBold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(presets) { preset ->
                    FilterChip(
                        selected = hours == preset,
                        onClick = { hours = preset },
                        label = { Text(preset, fontSize = 11.5.sp) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            Button(
                onClick = {
                    viewModel.updateBrandSettings(businessHours = hours, actorRole = actorRole)
                    Toast.makeText(context, "Business hours updated!", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Save Business Hours", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LinksSettingsCard(
    settings: ParlourSettings,
    actorRole: String,
    viewModel: ParlourViewModel,
    context: Context
) {
    var gbpUrl by remember(settings.googleBusinessProfileUrl) { mutableStateOf(settings.googleBusinessProfileUrl) }
    var reviewUrl by remember(settings.googleReviewUrl) { mutableStateOf(settings.googleReviewUrl) }
    var instaUrl by remember(settings.instagramUrl) { mutableStateOf(settings.instagramUrl) }
    var fbUrl by remember(settings.facebookUrl) { mutableStateOf(settings.facebookUrl) }
    var websiteUrl by remember(settings.websiteUrl) { mutableStateOf(settings.websiteUrl) }
    var appDownloadUrl by remember(settings.appDownloadUrl) { mutableStateOf(settings.appDownloadUrl) }
    var promptReview by remember(settings.enableGoogleReviewPrompt) { mutableStateOf(settings.enableGoogleReviewPrompt) }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEDE3E7)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Language, contentDescription = null, tint = RosePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Your Links & Google Business", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                text = "Google Business Profile Email: $BOOTSTRAPPED_ADMIN_EMAIL",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1565C0)
            )
            OutlinedTextField(
                value = gbpUrl,
                onValueChange = { gbpUrl = it },
                label = { Text("Google Business Profile URL") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = reviewUrl,
                onValueChange = { reviewUrl = it },
                label = { Text("Google Review Link") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Ask customers for Google Review", fontSize = 13.sp, modifier = Modifier.weight(1f))
                Switch(
                    checked = promptReview,
                    onCheckedChange = { promptReview = it },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RosePrimary)
                )
            }
            HorizontalDivider(color = Color(0xFFF3E7EB))
            OutlinedTextField(
                value = instaUrl,
                onValueChange = { instaUrl = it },
                label = { Text("Instagram URL") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = fbUrl,
                onValueChange = { fbUrl = it },
                label = { Text("Facebook Page URL") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = websiteUrl,
                onValueChange = { websiteUrl = it },
                label = { Text("Website URL") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = appDownloadUrl,
                onValueChange = { appDownloadUrl = it },
                label = { Text("Customer App Download APK URL (for QR)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    val res = viewModel.updateBrandSettings(
                        googleBusinessProfileUrl = gbpUrl,
                        googleReviewUrl = reviewUrl,
                        instagramUrl = instaUrl,
                        facebookUrl = fbUrl,
                        websiteUrl = websiteUrl,
                        appDownloadUrl = appDownloadUrl,
                        enableGoogleReviewPrompt = promptReview,
                        actorRole = actorRole
                    )
                    res.onSuccess {
                        Toast.makeText(context, "Links saved & synced!", Toast.LENGTH_SHORT).show()
                    }.onFailure { err ->
                        Toast.makeText(context, err.message ?: "Invalid link", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Save Links", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdminProfileSettingsCard(
    settings: ParlourSettings,
    isSuperAdmin: Boolean,
    actorRole: String,
    cloudEmail: String?,
    isSyncActive: Boolean,
    syncError: String?,
    viewModel: ParlourViewModel,
    context: Context
) {
    var displayName by remember(settings.simpleAdminName) { mutableStateOf(settings.simpleAdminName) }
    val uniqueId = if (isSuperAdmin) settings.displaySuperAdminId() else settings.displayAdminId()
    val roleEmail = if (isSuperAdmin) BOOTSTRAPPED_ADMIN_EMAIL else DELEGATED_ADMIN_EMAIL

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEDE3E7)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Badge, contentDescription = null, tint = RosePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (isSuperAdmin) "Super Admin Profile" else "Admin Profile", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            InfoKeyBadgeRow(label = "Unique ID", value = uniqueId, highlight = true)
            InfoKeyBadgeRow(label = "Assigned Email", value = roleEmail)
            InfoKeyBadgeRow(label = "Signed-in Cloud Email", value = cloudEmail.orEmpty().ifBlank { "Not signed in yet" })

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isSyncActive) Color(0xFFE8F5E9) else Color(0xFFFFF8E1),
                border = BorderStroke(1.dp, if (isSyncActive) Color(0xFFA5D6A7) else Color(0xFFFFE082)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (isSyncActive) Icons.Default.CloudDone else Icons.Default.CloudSync,
                            contentDescription = null,
                            tint = if (isSyncActive) Color(0xFF2E7D32) else Color(0xFFE65100),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (isSyncActive) "Live Sync Active" else "Sync Pending / Offline",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = if (isSyncActive) Color(0xFF1B5E20) else Color(0xFFE65100)
                            )
                            if (!syncError.isNullOrBlank()) {
                                Text(syncError, fontSize = 11.sp, color = Color(0xFFC62828))
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.refreshLiveSync()
                            Toast.makeText(context, "Refreshing live cloud sync...", Toast.LENGTH_SHORT).show()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Sync", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (!isSuperAdmin) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Admin Display Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        viewModel.updateBrandSettings(simpleAdminName = displayName, actorRole = actorRole)
                        Toast.makeText(context, "Admin profile updated!", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Save Profile", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TeamSummarySettingsCard(
    staffCount: Int,
    staffPreview: List<Pair<String, String>>,
    onNavigateToStaff: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEDE3E7)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Groups, contentDescription = null, tint = RosePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Your Team ($staffCount Staff)", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Text("Every staff member has a unique STAFF ID stored in cloud database.", fontSize = 12.sp, color = Color(0xFF7A6D72))
            staffPreview.forEach { (name, id) ->
                InfoKeyBadgeRow(label = name, value = id, highlight = true)
            }
            Button(
                onClick = onNavigateToStaff,
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Open Staff & Services", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ServicesSummarySettingsCard(
    servicesCount: Int,
    onNavigateToServices: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFEDE3E7)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Spa, contentDescription = null, tint = RosePrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Services Menu ($servicesCount Active)", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Text("Manage categories, service durations, descriptions & ₹ prices live.", fontSize = 12.sp, color = Color(0xFF7A6D72))
            Button(
                onClick = onNavigateToServices,
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text("Open Services & Price", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GeneralSettingsCard(
    settings: ParlourSettings,
    customersCount: Int,
    staffCount: Int,
    servicesCount: Int,
    cloudEmail: String?,
    isSyncActive: Boolean,
    viewModel: ParlourViewModel,
    context: Context
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Database & Crash Recovery Summary Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFD5E5F7)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Storage, contentDescription = null, tint = Color(0xFF1565C0))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Database & Crash Recovery", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D47A1))
                }
                Text(
                    text = "All bookings, customers, staff, services, reviews, gallery & settings are stored securely in Firebase Firestore Cloud (not just on the phone).",
                    fontSize = 12.sp,
                    color = Color(0xFF424242)
                )
                InfoKeyBadgeRow(label = "Database", value = "Firebase Firestore Cloud")
                InfoKeyBadgeRow(label = "Live Records", value = "$customersCount Customers • $staffCount Staff • $servicesCount Services")
                InfoKeyBadgeRow(label = "Admin ID / Email", value = "${settings.displayAdminId()} • $DELEGATED_ADMIN_EMAIL")
                InfoKeyBadgeRow(label = "Super Admin / GBP", value = "${settings.displaySuperAdminId()} • $BOOTSTRAPPED_ADMIN_EMAIL")
                InfoKeyBadgeRow(label = "Sync Status", value = if (isSyncActive) "Live (${cloudEmail.orEmpty()})" else "Sign in with Google to sync")
                Text(
                    text = "App crash or new phone? Simply install the app and sign in with your linked Google email — every booking & customer ID restores automatically from Firestore.",
                    fontSize = 11.5.sp,
                    color = Color(0xFF2E7D32),
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Download QR settings & poster card for customers
        AppDownloadQrSettingsCard(viewModel = viewModel)
    }
}

@Composable
private fun InfoKeyBadgeRow(
    label: String,
    value: String,
    highlight: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (highlight) RoseContainer.copy(alpha = 0.55f) else Color(0xFFF8F4F6),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                color = Color(0xFF6B6266),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.45f)
            )
            Text(
                text = value,
                fontSize = 12.sp,
                color = if (highlight) RosePrimary else Color(0xFF1E1A1D),
                fontWeight = FontWeight.Bold,
                fontFamily = if (highlight) FontFamily.Monospace else FontFamily.Default,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun decodeBase64Bitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    return runCatching {
        val clean = base64.substringAfter("base64,", base64)
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    }.getOrNull()
}

private suspend fun encodeUriToJpegBase64(
    context: Context,
    uri: Uri,
    maxWidth: Int,
    maxBytes: Int
): String? = withContext(Dispatchers.IO) {
    runCatching {
        val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
        val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size) ?: return@runCatching null
        val scale = if (decoded.width > maxWidth) maxWidth.toFloat() / decoded.width else 1f
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val resized = if (scale < 1f) Bitmap.createScaledBitmap(decoded, targetW, targetH, true) else decoded
        var quality = 82
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 10
        } while (bytes.size > maxBytes && quality >= 30)
        if (bytes.size > maxBytes) null else Base64.encodeToString(bytes, Base64.NO_WRAP)
    }.getOrNull()
}
