package com.example.ui.screens.admin

import android.net.Uri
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ServiceItem
import com.example.domain.model.StaffMember
import com.example.domain.model.StaffRequestStatus
import com.example.domain.model.UserRole
import com.example.domain.model.displayUniqueId
import com.example.ui.components.CloudSyncBanner
import com.example.ui.components.LuxurySalonBackground
import com.example.ui.components.RoleProfileDialog
import com.example.ui.components.ServiceThumbnailImage
import com.example.ui.components.decodeServiceBase64Bitmap
import com.example.ui.components.encodeServiceImageUriToBase64
import com.example.ui.screens.customer.NotificationBellButton
import com.example.ui.screens.customer.RoleNotificationsDialog
import com.example.ui.screens.salon.DailyOperationsDeskContent
import com.example.ui.screens.salon.WalkInBookingDialog
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SlotAvailableGreen
import com.example.ui.viewmodel.ParlourViewModel
import kotlinx.coroutines.launch

private enum class SuperAdminTab(val label: String, val icon: ImageVector) {
    DAILY("Daily Desk", Icons.Default.Storefront),
    CUSTOMERS("Customers", Icons.Default.People),
    GALLERY("Business Gallery", Icons.Default.PhotoLibrary),
    SERVICES("Services & Price", Icons.Default.Spa),
    STAFF("Staff & Services", Icons.Default.Group),
    OFFERS("Offers", Icons.Default.LocalOffer),
    REPORTS("Reports", Icons.Default.Assessment),
    SETTINGS("Settings & Access", Icons.Default.Settings)
}

/**
 * View 4: Super Admin (Tu)
 * Power: Admin ki saari facility (Daily Desk: bookings, walk-in, payment, aaj ki kamai)
 *        + Poora Control (Staff & Staff Services, Services & Price, Offers, Reports & Reviews, Settings & Admin Access).
 */
@Composable
fun AdminDashboardScreen(
    viewModel: ParlourViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allNotifications by viewModel.notifications.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()
    val cloudEmail by viewModel.cloudUserEmail.collectAsState()
    var activeTab by remember { mutableStateOf(SuperAdminTab.DAILY) }
    var showWalkInDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    val superAdminUnreadCount = remember(allNotifications) {
        viewModel.getNotificationsForRole(UserRole.ADMIN).count { !it.isRead }
    }

    LuxurySalonBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Super Admin Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(Color(0xFF1E1A1D), Color(0xFF880E4F))))
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.16f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Super Admin Hub",
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Full Control • Services, Prices, Staff, Offers & Reports",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NotificationBellButton(
                            unreadCount = superAdminUnreadCount,
                            onClick = { showNotificationsDialog = true },
                            isDarkHeader = true,
                            showLabel = false,
                            modifier = Modifier.testTag("super_admin_notifications_button")
                        )
                        IconButton(
                            onClick = { showProfileDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("super_admin_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccountCircle,
                                contentDescription = "Super Admin Profile",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }

            CloudSyncBanner(
                viewModel = viewModel,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )

            // Horizontally Scrollable 6-Tab Navigation Strip (responsive on 360px phones)
            Surface(
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(SuperAdminTab.entries) { tab ->
                        val selected = activeTab == tab
                        FilterChip(
                            selected = selected,
                            onClick = { activeTab = tab },
                            leadingIcon = {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(tab.label, fontSize = 12.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RosePrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = Color(0xFFFAF5F7)
                            ),
                            modifier = Modifier.testTag("super_admin_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }

            // Tab Body
            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    SuperAdminTab.DAILY -> DailyOperationsDeskContent(
                        viewModel = viewModel,
                        actorRole = "Super Admin",
                        allowCancelBooking = true,
                        allowCollectPayment = true,
                        onOpenWalkInDialog = { showWalkInDialog = true },
                        onOpenTotalCustomers = { activeTab = SuperAdminTab.CUSTOMERS }
                    )
                    SuperAdminTab.CUSTOMERS -> TotalCustomersDirectoryTab(
                        viewModel = viewModel,
                        actorRole = "Super Admin",
                        onOpenWalkIn = { showWalkInDialog = true }
                    )
                    SuperAdminTab.GALLERY -> BusinessGalleryManagementTab(
                        viewModel = viewModel,
                        actorRole = "Super Admin",
                        showBusinessAboutSection = true,
                        showGoogleBusinessCard = false
                    )
                    SuperAdminTab.SERVICES -> ManageServicesAndPricingTab(
                        viewModel = viewModel,
                        actorRole = "Super Admin"
                    )
                    SuperAdminTab.STAFF -> ManageStaffAndServicesTab(
                        viewModel = viewModel,
                        actorRole = "Super Admin"
                    )
                    SuperAdminTab.OFFERS -> SuperAdminOffersTab(viewModel = viewModel)
                    SuperAdminTab.REPORTS -> SuperAdminReportsTab(viewModel = viewModel)
                    SuperAdminTab.SETTINGS -> SuperAdminSettingsAccessTab(viewModel = viewModel)
                }
            }
        }
    }

    if (showWalkInDialog) {
        WalkInBookingDialog(
            viewModel = viewModel,
            actorRole = "Super Admin",
            onDismiss = { showWalkInDialog = false }
        )
    }

    if (showNotificationsDialog) {
        RoleNotificationsDialog(
            viewModel = viewModel,
            role = UserRole.ADMIN,
            onDismiss = { showNotificationsDialog = false }
        )
    }

    if (showProfileDialog) {
        RoleProfileDialog(
            viewModel = viewModel,
            role = UserRole.ADMIN,
            displayName = "Super Admin",
            phoneNumber = parlourSettings.whatsappNumber,
            emailAddress = cloudEmail.orEmpty()
                .ifBlank { parlourSettings.googleBusinessEmail }
                .ifBlank { parlourSettings.adminEmails.firstOrNull().orEmpty() },
            subtitle = parlourSettings.parlourName,
            logoutTestTag = "super_admin_logout_button",
            onDismiss = { showProfileDialog = false },
            onLogout = {
                viewModel.logout()
                onLogout()
            }
        )
    }
}

/**
 * Shared Full Service & Pricing Management Tab for BOTH Admin and Super Admin.
 * Supports adding new services, editing service name/category/price/duration/description,
 * assigning eligible stylists, and deleting services.
 */
@Composable
fun ManageServicesAndPricingTab(
    viewModel: ParlourViewModel,
    actorRole: String = "Super Admin",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val services by viewModel.services.collectAsState()
    val staffList by viewModel.staffList.collectAsState()
    var showAddDialog by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<ServiceItem?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Services & Pricing (${services.size})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    Text(
                        text = "Add new services, change ₹ prices & assign stylists",
                        fontSize = 11.5.sp,
                        color = Color(0xFF7A6D72)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("manage_add_service_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Service", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        itemsIndexed(services, key = { idx, service -> "adm_svc_${service.id}_$idx" }) { _, service ->
            val assignedNames = remember(service.eligibleStaffIds, staffList) {
                staffList.filter { it.id in service.eligibleStaffIds }.map { it.fullName }
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF2DCE2)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(14.dp)
                ) {
                    ServiceThumbnailImage(
                        service = service,
                        contentDescription = service.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(RoseContainer)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(service.name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = Color(0xFF1E1A1D))
                        Text(
                            "${service.category} • ${service.durationMinutes} mins",
                            fontSize = 12.sp,
                            color = Color(0xFF7A6D72)
                        )
                        if (assignedNames.isNotEmpty()) {
                            Text(
                                text = "Staff: ${assignedNames.joinToString(", ")}",
                                fontSize = 11.sp,
                                color = Color(0xFF6A1B9A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            "₹${service.price.toInt()}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = RosePrimary
                        )
                    }
                    Row {
                        IconButton(
                            onClick = { editingService = service },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_service_${service.id}")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Service & Price", tint = Color(0xFF1565C0))
                        }
                        IconButton(
                            onClick = {
                                viewModel.deleteService(service.id)
                                Toast.makeText(context, "Deleted ${service.name}", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Service", tint = Color(0xFFC62828))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        ServiceEditorDialog(
            initial = null,
            staffList = staffList,
            onDismiss = { showAddDialog = false },
            onSave = { name, category, price, duration, desc, staffIds, imageUrl ->
                viewModel.addService(
                    ServiceItem(
                        id = System.currentTimeMillis() % 100000L,
                        name = name,
                        category = category,
                        description = desc,
                        durationMinutes = duration,
                        price = price,
                        originalPrice = price * 1.15,
                        imageUrl = imageUrl,
                        isPopular = true,
                        eligibleStaffIds = staffIds.ifEmpty { staffList.map { it.id } }
                    )
                )
                Toast.makeText(context, "Added $name (₹${price.toInt()}) by $actorRole", Toast.LENGTH_SHORT).show()
                showAddDialog = false
            }
        )
    }

    editingService?.let { target ->
        ServiceEditorDialog(
            initial = target,
            staffList = staffList,
            onDismiss = { editingService = null },
            onSave = { name, category, price, duration, desc, staffIds, imageUrl ->
                viewModel.updateService(
                    target.copy(
                        name = name,
                        category = category,
                        price = price,
                        durationMinutes = duration,
                        description = desc,
                        imageUrl = imageUrl,
                        eligibleStaffIds = staffIds.ifEmpty { target.eligibleStaffIds }
                    )
                )
                Toast.makeText(context, "Updated $name (₹${price.toInt()})", Toast.LENGTH_SHORT).show()
                editingService = null
            }
        )
    }
}

@Composable
private fun OptionalServiceImagePickerRow(
    imageUrl: String,
    category: String,
    onImageUrlChanged: (String) -> Unit,
    testTagPrefix: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isProcessing by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessing = true
            scope.launch {
                val encoded = encodeServiceImageUriToBase64(context, uri)
                isProcessing = false
                if (encoded != null) {
                    onImageUrlChanged(encoded)
                    Toast.makeText(context, "Service image ready!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Image too large ya invalid hai. Doosri image try karein.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val previewBitmap = remember(imageUrl) { decodeServiceBase64Bitmap(imageUrl) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFFFF6F9),
        border = BorderStroke(1.dp, Color(0xFFF3CDD9)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RoseContainer)
            ) {
                if (previewBitmap != null) {
                    Image(
                        bitmap = previewBitmap.asImageBitmap(),
                        contentDescription = "Selected service image preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = "Optional service image",
                        tint = RosePrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Service Image (Optional)",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1A1D)
                )
                Text(
                    text = when {
                        isProcessing -> "Processing photo..."
                        imageUrl.isNotBlank() -> "Custom photo selected"
                        else -> "Blank chhodenge to default $category photo dikhegi"
                    },
                    fontSize = 10.5.sp,
                    color = Color(0xFF7A6D72),
                    maxLines = 2
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessing,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RosePrimary),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("${testTagPrefix}_pick_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = null,
                            tint = RosePrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (imageUrl.isBlank()) "Add Image" else "Change",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = RosePrimary
                        )
                    }
                    if (imageUrl.isNotBlank()) {
                        TextButton(
                            onClick = { onImageUrlChanged("") },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("${testTagPrefix}_remove_image_button")
                        ) {
                            Text(
                                text = "Remove",
                                fontSize = 11.5.sp,
                                color = Color(0xFFC62828),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceEditorDialog(
    initial: ServiceItem?,
    staffList: List<StaffMember>,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: String,
        price: Double,
        duration: Int,
        description: String,
        eligibleStaffIds: List<Long>,
        imageUrl: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var category by remember { mutableStateOf(initial?.category ?: "Facial") }
    var priceText by remember { mutableStateOf(initial?.price?.toInt()?.toString().orEmpty()) }
    var durationText by remember { mutableStateOf(initial?.durationMinutes?.toString() ?: "45") }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var selectedStaffIds by remember {
        mutableStateOf(
            initial?.eligibleStaffIds?.toSet() ?: staffList.map { it.id }.toSet()
        )
    }

    val categories = listOf("Hair Care", "Makeup", "Mehndi", "Nails", "Skin Care", "Facial", "Spa", "Bridal")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(if (initial == null) "Add New Service" else "Edit Service & Price", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Service Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = category.equals(cat, ignoreCase = true),
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.5.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RosePrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() } },
                        label = { Text("Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("Mins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short Description") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OptionalServiceImagePickerRow(
                    imageUrl = imageUrl,
                    category = category,
                    onImageUrlChanged = { imageUrl = it },
                    testTagPrefix = "service_editor"
                )
                if (staffList.isNotEmpty()) {
                    Text(
                        text = "Assign Staff for this Service:",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E1A1D)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(staffList, key = { idx, staff -> "dlg_staff_${staff.id}_$idx" }) { _, staff ->
                            val isSelected = staff.id in selectedStaffIds
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedStaffIds = if (isSelected) {
                                        selectedStaffIds - staff.id
                                    } else {
                                        selectedStaffIds + staff.id
                                    }
                                },
                                label = { Text(staff.fullName, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoseContainer,
                                    selectedLabelColor = RosePrimary
                                )
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = priceText.toDoubleOrNull() ?: return@Button
                    val d = durationText.toIntOrNull() ?: 45
                    if (name.trim().isNotEmpty() && p > 0) {
                        onSave(
                            name.trim(),
                            category,
                            p,
                            d,
                            description.trim().ifBlank { "Professional parlour service" },
                            selectedStaffIds.toList(),
                            imageUrl
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/**
 * Shared Staff + Staff Services & Price Management Tab for BOTH Admin and Super Admin.
 * Allows adding new staff, assigning existing services, adding brand-new services for a staff member,
 * and setting/changing ₹ prices directly.
 */
@Composable
fun ManageStaffAndServicesTab(
    viewModel: ParlourViewModel,
    actorRole: String = "Super Admin",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val staffList by viewModel.staffList.collectAsState()
    val services by viewModel.services.collectAsState()
    val staffRequests by viewModel.staffRequests.collectAsState()
    val pendingReqs = remember(staffRequests) { staffRequests.filter { it.status == StaffRequestStatus.PENDING } }

    var showAddStaffDialog by remember { mutableStateOf(false) }
    var managingServicesForStaff by remember { mutableStateOf<StaffMember?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        if (pendingReqs.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                    border = BorderStroke(1.dp, Color(0xFFFFE082)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Pending Staff OTP Approvals (${pendingReqs.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFFE65100)
                        )
                        pendingReqs.forEach { req ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(req.fullName, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                        Text("+91 ${req.phone}", fontSize = 11.5.sp, color = Color.Gray)
                                    }
                                    Surface(color = RoseContainer, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = "OTP: ${req.adminOtp}",
                                            color = RosePrimary,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Parlour Staff (${staffList.size})", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Add staff, manage their services & set ₹ prices",
                        fontSize = 11.5.sp,
                        color = Color(0xFF7A6D72)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { showAddStaffDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("manage_add_staff_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Staff", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        itemsIndexed(staffList, key = { idx, staff -> "adm_staff_${staff.id}_$idx" }) { _, staff ->
            val assignedServices = remember(services, staff.id) {
                services.filter { staff.id in it.eligibleStaffIds }
            }
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFF2DCE2)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(RoseContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(staff.fullName.take(1).uppercase(), fontWeight = FontWeight.ExtraBold, color = RosePrimary)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(staff.fullName, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                Text("${staff.specialization} • ${staff.phone}", fontSize = 12.sp, color = Color(0xFF7A6D72))
                                Text(
                                    text = "ID: ${staff.displayUniqueId()}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RosePrimary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (staff.isApproved) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
                        ) {
                            Text(
                                text = if (staff.isApproved) "Active" else "Disabled",
                                color = if (staff.isApproved) Color(0xFF1B5E20) else Color(0xFFC62828),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Staff Assigned Services Summary + Manage Services & Prices CTA
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF5F8),
                        border = BorderStroke(1.dp, Color(0xFFF6D4E0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${assignedServices.size} Assigned Service${if (assignedServices.size == 1) "" else "s"}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E1A1D)
                                )
                                Text(
                                    text = if (assignedServices.isEmpty()) "Tap to add services & set ₹ prices"
                                    else assignedServices.take(2).joinToString(", ") { "${it.name} (₹${it.price.toInt()})" } +
                                            if (assignedServices.size > 2) " +${assignedServices.size - 2} more" else "",
                                    fontSize = 11.sp,
                                    color = Color(0xFF6B5D63),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { managingServicesForStaff = staff },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .testTag("staff_manage_services_${staff.id}")
                            ) {
                                Icon(Icons.Default.Spa, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Services & Price", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("On Duty", fontSize = 12.5.sp, color = Color(0xFF5A5255))
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = staff.isAvailable,
                                onCheckedChange = { viewModel.toggleStaffAvailability(staff.id) },
                                colors = SwitchDefaults.colors(checkedTrackColor = SlotAvailableGreen)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                viewModel.toggleStaffApproved(staff.id)
                                Toast.makeText(context, "Staff access updated", Toast.LENGTH_SHORT).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (staff.isApproved) Color(0xFFC62828) else SlotAvailableGreen)
                        ) {
                            Text(
                                text = if (staff.isApproved) "Disable Staff" else "Enable Staff",
                                color = if (staff.isApproved) Color(0xFFC62828) else SlotAvailableGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showAddStaffDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var staffEmail by remember { mutableStateOf("") }
        var staffPassword by remember { mutableStateOf("") }
        var spec by remember { mutableStateOf("Hair & Facial Specialist") }

        AlertDialog(
            onDismissRequest = { showAddStaffDialog = false },
            containerColor = Color.White,
            title = { Text("Add New Staff Member", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Staff Full Name") },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_staff_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
                        label = { Text("10-Digit Mobile") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_staff_phone_input")
                    )
                    OutlinedTextField(
                        value = staffPassword,
                        onValueChange = { staffPassword = it },
                        label = { Text("Portal Login Password (min 6 chars)") },
                        visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_staff_password_input")
                    )
                    OutlinedTextField(
                        value = staffEmail,
                        onValueChange = { staffEmail = it },
                        label = { Text("Staff Google Email (for Live Sync)") },
                        placeholder = { Text("stylist@gmail.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_staff_email_input")
                    )
                    OutlinedTextField(
                        value = spec,
                        onValueChange = { spec = it },
                        label = { Text("Specialization") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Next step: Add services & set ₹ prices for this staff member.",
                        fontSize = 11.5.sp,
                        color = RosePrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.trim().length >= 2) {
                            val created = viewModel.addStaffMemberDirectly(
                                fullName = name.trim(),
                                phone = phone.trim(),
                                specialization = spec.trim(),
                                actorRole = actorRole,
                                email = staffEmail.trim(),
                                loginPassword = staffPassword.trim()
                            )
                            Toast.makeText(context, "Added staff: ${name.trim()}", Toast.LENGTH_SHORT).show()
                            showAddStaffDialog = false
                            if (created != null) {
                                managingServicesForStaff = created
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                    modifier = Modifier.testTag("confirm_add_staff_button")
                ) {
                    Text("Add & Set Services", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showAddStaffDialog = false }) { Text("Cancel") } }
        )
    }

    managingServicesForStaff?.let { staff ->
        StaffServicesPriceDialog(
            staff = staff,
            viewModel = viewModel,
            actorRole = actorRole,
            onDismiss = { managingServicesForStaff = null }
        )
    }
}

/**
 * Dedicated Dialog allowing Admin & Super Admin to:
 * 1. Add a brand-new service specifically for a staff member with custom ₹ price & duration.
 * 2. Assign/Unassign existing services to this staff member.
 * 3. Edit the ₹ price of any service inline.
 */
@Composable
fun StaffServicesPriceDialog(
    staff: StaffMember,
    viewModel: ParlourViewModel,
    actorRole: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val services by viewModel.services.collectAsState()

    var showNewServiceForm by remember { mutableStateOf(false) }
    var newSvcName by remember { mutableStateOf("") }
    var newSvcCategory by remember { mutableStateOf("Hair Care") }
    var newSvcPrice by remember { mutableStateOf("") }
    var newSvcDuration by remember { mutableStateOf("45") }
    var newSvcImageUrl by remember { mutableStateOf("") }
    var quickPriceEditService by remember { mutableStateOf<ServiceItem?>(null) }

    val categories = listOf("Hair Care", "Makeup", "Mehndi", "Nails", "Skin Care", "Facial", "Spa", "Bridal")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Column {
                Text(
                    text = "${staff.fullName} — Services & Prices",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
                Text(
                    text = "Assign services, add new service, or update ₹ prices",
                    fontSize = 11.5.sp,
                    color = Color(0xFF7A6D72)
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Toggle button for adding a brand-new service specifically for this staff
                OutlinedButton(
                    onClick = { showNewServiceForm = !showNewServiceForm },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, RosePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("staff_add_new_service_toggle")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showNewServiceForm) "Hide New Service Form" else "+ Add New Service for ${staff.fullName}",
                        color = RosePrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                }

                if (showNewServiceForm) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFFF6F9),
                        border = BorderStroke(1.dp, Color(0xFFF3CDD9)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            OutlinedTextField(
                                value = newSvcName,
                                onValueChange = { newSvcName = it },
                                label = { Text("New Service Name") },
                                placeholder = { Text("e.g. Keratin Hair Spa") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("staff_new_service_name_input")
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(categories) { cat ->
                                    FilterChip(
                                        selected = newSvcCategory.equals(cat, ignoreCase = true),
                                        onClick = { newSvcCategory = cat },
                                        label = { Text(cat, fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RosePrimary,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = newSvcPrice,
                                    onValueChange = { newSvcPrice = it.filter { c -> c.isDigit() } },
                                    label = { Text("Price (₹)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("staff_new_service_price_input")
                                )
                                OutlinedTextField(
                                    value = newSvcDuration,
                                    onValueChange = { newSvcDuration = it.filter { c -> c.isDigit() } },
                                    label = { Text("Mins") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            OptionalServiceImagePickerRow(
                                imageUrl = newSvcImageUrl,
                                category = newSvcCategory,
                                onImageUrlChanged = { newSvcImageUrl = it },
                                testTagPrefix = "staff_new_service"
                            )
                            Button(
                                onClick = {
                                    val price = newSvcPrice.toDoubleOrNull() ?: return@Button
                                    val mins = newSvcDuration.toIntOrNull() ?: 45
                                    if (newSvcName.trim().isNotEmpty() && price > 0) {
                                        viewModel.addServiceForStaff(
                                            staffId = staff.id,
                                            name = newSvcName.trim(),
                                            category = newSvcCategory,
                                            price = price,
                                            durationMinutes = mins,
                                            description = "Specialist service by ${staff.fullName}",
                                            actorRole = actorRole,
                                            imageUrl = newSvcImageUrl
                                        )
                                        Toast.makeText(
                                            context,
                                            "Added ${newSvcName.trim()} (₹${price.toInt()}) for ${staff.fullName}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        newSvcName = ""
                                        newSvcPrice = ""
                                        newSvcImageUrl = ""
                                        showNewServiceForm = false
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .testTag("staff_save_new_service_button")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Service & Price", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFFF3E6EA))
                Text(
                    text = "Assign Existing Services & Edit Prices:",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1A1D)
                )

                services.forEach { svc ->
                    val isAssigned = staff.id in svc.eligibleStaffIds
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isAssigned) Color(0xFFFFF4F8) else Color(0xFFFAF8F9),
                        border = BorderStroke(1.dp, if (isAssigned) RosePrimary.copy(alpha = 0.5f) else Color(0xFFECE2E6)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.toggleServiceStaffAssignment(svc.id, staff.id, actorRole)
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Checkbox(
                                checked = isAssigned,
                                onCheckedChange = {
                                    viewModel.toggleServiceStaffAssignment(svc.id, staff.id, actorRole)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = RosePrimary)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = svc.name,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1E1A1D),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${svc.category} • ${svc.durationMinutes} min",
                                    fontSize = 11.sp,
                                    color = Color(0xFF7A6D72)
                                )
                            }
                            Text(
                                text = "₹${svc.price.toInt()}",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = RosePrimary
                            )
                            IconButton(
                                onClick = { quickPriceEditService = svc },
                                modifier = Modifier.size(38.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Price",
                                    tint = Color(0xFF1565C0),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
            ) {
                Text("Done", fontWeight = FontWeight.Bold)
            }
        }
    )

    quickPriceEditService?.let { svc ->
        var updatedPrice by remember(svc.id) { mutableStateOf(svc.price.toInt().toString()) }
        AlertDialog(
            onDismissRequest = { quickPriceEditService = null },
            containerColor = Color.White,
            title = { Text("Change Price — ${svc.name}", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                OutlinedTextField(
                    value = updatedPrice,
                    onValueChange = { updatedPrice = it.filter { c -> c.isDigit() } },
                    label = { Text("New Price (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val p = updatedPrice.toDoubleOrNull()
                        if (p != null && p > 0) {
                            viewModel.updateServicePrice(svc.id, p)
                            Toast.makeText(context, "${svc.name} updated to ₹${p.toInt()}", Toast.LENGTH_SHORT).show()
                            quickPriceEditService = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary)
                ) {
                    Text("Update Price", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { quickPriceEditService = null }) { Text("Cancel") } }
        )
    }
}

