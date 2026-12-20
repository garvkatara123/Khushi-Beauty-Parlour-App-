package com.example.ui.screens.admin

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.Booking
import com.example.domain.model.BookingStatus
import com.example.domain.model.Customer
import com.example.domain.model.PaymentStatus
import com.example.domain.model.displayUniqueId
import com.example.notifications.ParlourNotificationHelper
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamAlt
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.ParlourViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class CustomerDirectoryRow(
    val customer: Customer,
    val joinDate: String,
    val locationLabel: String,
    val totalBookings: Int,
    val totalPaidAmount: Double,
    val bookings: List<Booking>
)

enum class CustomerDateFilter(val label: String) {
    ALL("All Dates"),
    TODAY("Today"),
    LAST_7_DAYS("Last 7 Days"),
    THIS_MONTH("This Month")
}

enum class CustomerSortOption(val label: String) {
    CONNECTED_ORDER("Joined Order"),
    NEWEST_JOINED("Newest Date"),
    HIGHEST_PAYING("Highest Paying ₹"),
    MOST_BOOKINGS("Most Visits"),
    NAME_AZ("Name A-Z")
}

fun buildCustomerDirectoryRows(
    customers: List<Customer>,
    bookings: List<Booking>
): List<CustomerDirectoryRow> {
    val deduplicated = linkedMapOf<String, Customer>()
    for (customer in customers) {
        if (customer.accountStatus == "GUEST") continue
        val phone10 = customer.phone.filter { it.isDigit() }.takeLast(10)
        val emailNorm = customer.email.trim().lowercase(Locale.US)
        val canonicalKey = when {
            phone10.length == 10 -> "p:$phone10"
            emailNorm.isNotBlank() -> "e:$emailNorm"
            customer.customerKey.isNotBlank() -> "k:${customer.customerKey}"
            else -> "id:${customer.id}"
        }
        val existing = deduplicated[canonicalKey]
        if (existing == null) {
            deduplicated[canonicalKey] = customer
        } else {
            deduplicated[canonicalKey] = existing.copy(
                fullName = existing.fullName.ifBlank { customer.fullName },
                email = existing.email.ifBlank { customer.email },
                phone = existing.phone.ifBlank { customer.phone },
                address = existing.address.ifBlank { customer.address },
                createdAt = listOf(existing.createdAt, customer.createdAt)
                    .map { it.trim().take(10) }
                    .filter { it.isNotBlank() }
                    .minOrNull()
                    ?: existing.createdAt,
                customerKey = existing.customerKey.ifBlank { customer.customerKey },
                notes = existing.notes.ifBlank { customer.notes }
            )
        }
    }
    return deduplicated.values.map { customer ->
        val phone10 = customer.phone.filter { it.isDigit() }.takeLast(10)
        val matchedBookings = bookings.filter { b ->
            val bPhone10 = b.customerPhone.filter { it.isDigit() }.takeLast(10)
            (customer.id > 0L && b.customerId == customer.id) ||
                (phone10.length == 10 && bPhone10 == phone10) ||
                (customer.fullName.isNotBlank() && b.customerName.equals(customer.fullName, ignoreCase = true))
        }
        val totalPaid = matchedBookings
            .filter { it.status != BookingStatus.CANCELLED }
            .sumOf { it.amount }
        val cleanLocation = extractLocationTag(customer.address)
        val normalizedJoinDate = customer.createdAt.trim().take(10).ifBlank {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        }
        CustomerDirectoryRow(
            customer = customer,
            joinDate = normalizedJoinDate,
            locationLabel = cleanLocation,
            totalBookings = matchedBookings.size,
            totalPaidAmount = totalPaid,
            bookings = matchedBookings
        )
    }
}

fun extractLocationTag(address: String): String {
    val clean = address.trim()
    if (clean.isBlank()) return "Not Specified"
    val parts = clean.split(",").map { it.trim() }.filter { it.isNotBlank() }
    return when {
        parts.size >= 2 -> parts[parts.size - 2].take(26)
        else -> parts.first().take(26)
    }
}

fun computeCustomerInitials(fullName: String): String {
    val words = fullName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(1).uppercase(Locale.US)
        else -> (words[0].take(1) + words[1].take(1)).uppercase(Locale.US)
    }
}

fun filterAndSortCustomerDirectory(
    rows: List<CustomerDirectoryRow>,
    searchQuery: String,
    dateFilter: CustomerDateFilter,
    exactDateFilter: String?,
    locationFilter: String,
    sortOption: CustomerSortOption,
    todayDate: Date = Date()
): List<CustomerDirectoryRow> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val todayStr = fmt.format(todayDate)
    val thisMonthPrefix = todayStr.take(7) // yyyy-MM
    val cal7 = Calendar.getInstance().apply {
        time = todayDate
        add(Calendar.DAY_OF_YEAR, -7)
    }
    val sevenDaysAgoStr = fmt.format(cal7.time)

    val q = searchQuery.trim()
    val filtered = rows.filter { row ->
        val matchesSearch = q.isBlank() ||
            row.customer.fullName.contains(q, ignoreCase = true) ||
            row.customer.phone.contains(q, ignoreCase = true) ||
            row.customer.email.contains(q, ignoreCase = true) ||
            row.customer.address.contains(q, ignoreCase = true) ||
            row.joinDate.contains(q, ignoreCase = true)

        val matchesDate = if (!exactDateFilter.isNullOrBlank()) {
            row.joinDate == exactDateFilter
        } else {
            when (dateFilter) {
                CustomerDateFilter.ALL -> true
                CustomerDateFilter.TODAY -> row.joinDate == todayStr
                CustomerDateFilter.LAST_7_DAYS -> row.joinDate >= sevenDaysAgoStr
                CustomerDateFilter.THIS_MONTH -> row.joinDate.startsWith(thisMonthPrefix)
            }
        }

        val matchesLocation = locationFilter == "All" ||
            row.locationLabel.equals(locationFilter, ignoreCase = true) ||
            row.customer.address.contains(locationFilter, ignoreCase = true)

        matchesSearch && matchesDate && matchesLocation
    }

    return when (sortOption) {
        // Chronological order: earliest connected first, brand-new customers always appended at the bottom
        CustomerSortOption.CONNECTED_ORDER -> filtered.sortedWith(
            compareBy<CustomerDirectoryRow> { it.joinDate }.thenBy { it.customer.id }
        )
        CustomerSortOption.NEWEST_JOINED -> filtered.sortedWith(
            compareByDescending<CustomerDirectoryRow> { it.joinDate }.thenByDescending { it.customer.id }
        )
        CustomerSortOption.HIGHEST_PAYING -> filtered.sortedWith(
            compareByDescending<CustomerDirectoryRow> { it.totalPaidAmount }.thenByDescending { it.totalBookings }
        )
        CustomerSortOption.MOST_BOOKINGS -> filtered.sortedWith(
            compareByDescending<CustomerDirectoryRow> { it.totalBookings }.thenByDescending { it.totalPaidAmount }
        )
        CustomerSortOption.NAME_AZ -> filtered.sortedBy { it.customer.fullName.lowercase(Locale.US) }
    }
}

/**
 * Total Customers Directory exclusively for Admin & Super Admin.
 * Contact-style clean list (with new customers appended at the bottom) + full Customer Detail screen.
 */
@Composable
fun TotalCustomersDirectoryTab(
    viewModel: ParlourViewModel,
    actorRole: String = "Admin",
    onOpenWalkIn: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val customers by viewModel.customers.collectAsState()
    val bookings by viewModel.bookings.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedDateFilter by remember { mutableStateOf(CustomerDateFilter.ALL) }
    var selectedExactDate by remember { mutableStateOf<String?>(null) }
    var selectedLocation by remember { mutableStateOf("All") }
    var selectedSort by remember { mutableStateOf(CustomerSortOption.CONNECTED_ORDER) }
    var showFilters by remember { mutableStateOf(false) }

    var selectedCustomerId by remember { mutableStateOf<Long?>(null) }
    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }

    val allRows = remember(customers, bookings) {
        buildCustomerDirectoryRows(customers, bookings)
    }
    val availableLocations = remember(allRows) {
        listOf("All") + allRows.map { it.locationLabel }
            .filter { it.isNotBlank() && it != "Not Specified" }
            .distinct()
            .sorted()
    }
    val availableJoinDates = remember(allRows) {
        allRows.map { it.joinDate }.distinct().sortedDescending().take(8)
    }
    val displayedRows = remember(allRows, searchQuery, selectedDateFilter, selectedExactDate, selectedLocation, selectedSort) {
        filterAndSortCustomerDirectory(
            rows = allRows,
            searchQuery = searchQuery,
            dateFilter = selectedDateFilter,
            exactDateFilter = selectedExactDate,
            locationFilter = selectedLocation,
            sortOption = selectedSort
        )
    }

    val selectedRow = remember(allRows, selectedCustomerId) {
        selectedCustomerId?.let { id -> allRows.firstOrNull { it.customer.id == id } }
    }

    if (selectedRow != null) {
        BackHandler { selectedCustomerId = null }
        CustomerContactDetailView(
            row = selectedRow,
            parlourName = parlourSettings.parlourName,
            onBack = { selectedCustomerId = null },
            onEdit = { editingCustomer = selectedRow.customer },
            onBookAppointment = {
                if (onOpenWalkIn != null) {
                    onOpenWalkIn()
                } else {
                    Toast.makeText(context, "Use Walk-in on Daily Desk to book for ${selectedRow.customer.fullName}", Toast.LENGTH_SHORT).show()
                }
            },
            onWhatsApp = {
                val msg = "Namaste ${selectedRow.customer.fullName}! Greetings from ${parlourSettings.parlourName}. " +
                    "We'd love to welcome you again soon!"
                ParlourNotificationHelper.openWhatsAppMessage(context, selectedRow.customer.phone, msg)
            },
            onCall = {
                val dial = selectedRow.customer.phone.replace(" ", "").replace("-", "")
                if (dial.isNotBlank()) {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dial")))
                    }
                }
            },
            onEmail = {
                val email = selectedRow.customer.email.trim()
                if (email.isNotBlank()) {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email")))
                    }
                } else {
                    Toast.makeText(context, "No email saved yet — tap Edit to add one.", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = modifier
        )
    } else {
        Surface(
            color = Color.Transparent,
            modifier = modifier
                .fillMaxSize()
                .testTag("total_customers_directory_tab")
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Header: "Customers" + count + Filter Toggle
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Customers",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1A1D)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SoftPinkCreamCard,
                                border = BorderStroke(1.dp, RoseGoldBorder)
                            ) {
                                Text(
                                    text = "${displayedRows.size}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RosePrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        val hasActiveFilter = selectedDateFilter != CustomerDateFilter.ALL ||
                            selectedExactDate != null ||
                            selectedLocation != "All" ||
                            selectedSort != CustomerSortOption.CONNECTED_ORDER
                        FilterChip(
                            selected = showFilters || hasActiveFilter,
                            onClick = { showFilters = !showFilters },
                            leadingIcon = {
                                Icon(Icons.Default.FilterList, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text("Filter", fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RosePrimary,
                                selectedLabelColor = Color.White,
                                selectedLeadingIconColor = Color.White,
                                containerColor = SoftPinkCreamCard
                            ),
                            modifier = Modifier.testTag("customers_filter_toggle")
                        )
                    }
                }

                // Clean Pill Search Bar matching the luxury blush theme
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search", fontSize = 15.sp, color = Color(0xFF7A6D72)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Customers",
                                tint = RosePrimary
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = SoftPinkCreamCard,
                            focusedBorderColor = RosePrimary,
                            unfocusedBorderColor = RoseGoldBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .testTag("customers_search_input")
                    )
                }

                // Collapsible Filters (Sort, Join Date, Location)
                item {
                    AnimatedVisibility(visible = showFilters) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SoftPinkCreamCard,
                            border = BorderStroke(1.dp, RoseGoldBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Text("Sort By", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5A4E53))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(CustomerSortOption.entries) { option ->
                                        FilterChip(
                                            selected = selectedSort == option,
                                            onClick = { selectedSort = option },
                                            label = { Text(option.label, fontSize = 11.5.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = HotPinkAccent,
                                                selectedLabelColor = Color.White,
                                                containerColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("customer_sort_${option.name.lowercase()}")
                                        )
                                    }
                                }

                                Text("Join Date", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5A4E53))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(CustomerDateFilter.entries) { filter ->
                                        FilterChip(
                                            selected = selectedExactDate == null && selectedDateFilter == filter,
                                            onClick = {
                                                selectedExactDate = null
                                                selectedDateFilter = filter
                                            },
                                            label = { Text(filter.label, fontSize = 11.5.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RosePrimary,
                                                selectedLabelColor = Color.White,
                                                containerColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("customer_date_filter_${filter.name.lowercase()}")
                                        )
                                    }
                                    items(availableJoinDates) { exactDate ->
                                        FilterChip(
                                            selected = selectedExactDate == exactDate,
                                            onClick = {
                                                selectedExactDate = if (selectedExactDate == exactDate) null else exactDate
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(13.dp))
                                            },
                                            label = { Text(exactDate, fontSize = 11.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = Color(0xFF1E1A1D),
                                                selectedLabelColor = Color.White,
                                                selectedLeadingIconColor = Color.White,
                                                containerColor = Color.White
                                            )
                                        )
                                    }
                                }

                                if (availableLocations.size > 1) {
                                    Text("Location", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5A4E53))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(availableLocations) { loc ->
                                            FilterChip(
                                                selected = selectedLocation == loc,
                                                onClick = { selectedLocation = loc },
                                                leadingIcon = if (loc != "All") {
                                                    { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(13.dp)) }
                                                } else null,
                                                label = { Text(loc, fontSize = 11.5.sp) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = Color(0xFF2E7D32),
                                                    selectedLabelColor = Color.White,
                                                    selectedLeadingIconColor = Color.White,
                                                    containerColor = Color.White
                                                ),
                                                modifier = Modifier.testTag("customer_loc_${loc.lowercase().replace(" ", "_")}")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // "+ Add new customer" row (matching reference screenshot 1)
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showAddCustomerDialog = true }
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                            .testTag("add_new_customer_row")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add new customer",
                            tint = Color(0xFF5F6368),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Add new customer",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF5F6368)
                        )
                    }
                }

                if (displayedRows.isEmpty()) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp)
                        ) {
                            Icon(Icons.Default.People, contentDescription = null, tint = Color(0xFFBDBDBD), modifier = Modifier.size(40.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No customers found", fontWeight = FontWeight.Bold, color = Color(0xFF444444))
                            Text(
                                "Try clearing search or filter criteria, or tap \"Add new customer\".",
                                fontSize = 12.5.sp,
                                color = Color(0xFF888888),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = displayedRows,
                        key = { idx, row -> "${row.customer.id}_${row.customer.customerKey}_$idx" }
                    ) { _, row ->
                        CustomerContactListRow(
                            row = row,
                            onClick = { selectedCustomerId = row.customer.id }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showAddCustomerDialog) {
        CustomerEditorDialog(
            initial = null,
            onDismiss = { showAddCustomerDialog = false },
            onSave = { name, phone, email, address, notes ->
                val res = viewModel.addCustomerByAdmin(
                    fullName = name,
                    phone = phone,
                    email = email,
                    address = address,
                    notes = notes,
                    actorRole = actorRole
                )
                res.onSuccess { saved ->
                    Toast.makeText(context, "Added ${saved.fullName} to Customers", Toast.LENGTH_SHORT).show()
                    showAddCustomerDialog = false
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Could not add customer", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    editingCustomer?.let { target ->
        CustomerEditorDialog(
            initial = target,
            onDismiss = { editingCustomer = null },
            onSave = { name, phone, email, address, notes ->
                val res = viewModel.updateCustomerDetailsByAdmin(
                    customerId = target.id,
                    fullName = name,
                    phone = phone,
                    email = email,
                    address = address,
                    notes = notes,
                    actorRole = actorRole
                )
                res.onSuccess { updated ->
                    Toast.makeText(context, "Updated ${updated.fullName}", Toast.LENGTH_SHORT).show()
                    editingCustomer = null
                }.onFailure { err ->
                    Toast.makeText(context, err.message ?: "Update failed", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@Composable
private fun CustomerContactListRow(
    row: CustomerDirectoryRow,
    onClick: () -> Unit
) {
    val initials = remember(row.customer.fullName) { computeCustomerInitials(row.customer.fullName) }
    val avatarColorPair = remember(row.customer.id, row.customer.fullName) {
        avatarStyleForCustomer(row.customer.id, row.customer.fullName)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SoftPinkCreamCard.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, RoseGoldBorder.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("customer_list_row_${row.customer.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 12.dp)
        ) {
            CustomerInitialsAvatar(
                initials = initials,
                bgColor = avatarColorPair.first,
                textColor = avatarColorPair.second,
                size = 46.dp,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.customer.fullName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E1A1D),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append(row.customer.displayUniqueId())
                        append("  •  Since ${row.joinDate}")
                        if (row.totalPaidAmount > 0) {
                            append("  •  ₹${row.totalPaidAmount.toInt()}")
                        }
                    },
                    fontSize = 11.5.sp,
                    color = Color(0xFF7A6D72),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CustomerContactDetailView(
    row: CustomerDirectoryRow,
    parlourName: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onBookAppointment: () -> Unit,
    onWhatsApp: () -> Unit,
    onCall: () -> Unit,
    onEmail: () -> Unit,
    modifier: Modifier = Modifier
) {
    val initials = remember(row.customer.fullName) { computeCustomerInitials(row.customer.fullName) }
    val avatarColorPair = remember(row.customer.id, row.customer.fullName) {
        avatarStyleForCustomer(row.customer.id, row.customer.fullName)
    }
    var expandedSection by remember(row.customer.id) { mutableStateOf<String?>(null) }

    val paidAmount = remember(row.bookings) {
        row.bookings.filter { it.paymentStatus == PaymentStatus.PAID && it.status != BookingStatus.CANCELLED }
            .sumOf { it.amount }
    }
    val completedCount = remember(row.bookings) {
        row.bookings.count { it.status == BookingStatus.COMPLETED }
    }

    Surface(
        color = Color.White,
        modifier = modifier
            .fillMaxSize()
            .testTag("customer_detail_view")
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 28.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Top bar: Back arrow + Edit pencil (matching reference screenshot 2)
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("customer_detail_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Customers",
                            tint = Color(0xFF202124)
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("customer_detail_edit")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Customer",
                            tint = Color(0xFF202124)
                        )
                    }
                }
            }

            // Centered Large Avatar + Full Name + 4 Outlined Circular Action Buttons
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                ) {
                    CustomerInitialsAvatar(
                        initials = initials,
                        bgColor = avatarColorPair.first,
                        textColor = avatarColorPair.second,
                        size = 86.dp,
                        fontSize = 30.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = row.customer.fullName,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF1F1F1F),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))

                    // Row of 4 circular outlined icon buttons: Calendar, Chat/WhatsApp, Call, Email
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DetailQuickActionCircle(
                            icon = Icons.Default.EventAvailable,
                            contentDescription = "Book Appointment",
                            onClick = onBookAppointment,
                            tag = "customer_action_book"
                        )
                        DetailQuickActionCircle(
                            icon = Icons.Default.ChatBubbleOutline,
                            contentDescription = "WhatsApp Customer",
                            onClick = onWhatsApp,
                            tag = "customer_action_whatsapp"
                        )
                        DetailQuickActionCircle(
                            icon = Icons.Default.Call,
                            contentDescription = "Call Customer",
                            onClick = onCall,
                            tag = "customer_action_call"
                        )
                        DetailQuickActionCircle(
                            icon = Icons.Default.MailOutline,
                            contentDescription = "Email Customer",
                            onClick = onEmail,
                            tag = "customer_action_email"
                        )
                    }
                }
            }

            // Clean 2-Column Info Table (Phone, Email, Connected, Location, Notes)
            item {
                Spacer(modifier = Modifier.height(20.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                ) {
                    DetailInfoRow(
                        label = "Customer ID",
                        value = row.customer.displayUniqueId(),
                        valueColor = RosePrimary,
                        onClick = null
                    )
                    DetailInfoRow(
                        label = "Phone",
                        value = row.customer.phone.ifBlank { "Not added" },
                        valueColor = if (row.customer.phone.isNotBlank()) Color(0xFF1976D2) else Color(0xFF9E9E9E),
                        onClick = onCall
                    )
                    DetailInfoRow(
                        label = "Email",
                        value = row.customer.email.ifBlank { "Add email" },
                        valueColor = if (row.customer.email.isNotBlank()) Color(0xFF1976D2) else Color(0xFF9E9E9E),
                        onClick = if (row.customer.email.isNotBlank()) onEmail else onEdit
                    )
                    DetailInfoRow(
                        label = "Connected",
                        value = "Since ${row.joinDate}",
                        valueColor = Color(0xFF202124),
                        onClick = null
                    )
                    if (row.customer.address.isNotBlank()) {
                        DetailInfoRow(
                            label = "Location",
                            value = row.customer.address,
                            valueColor = Color(0xFF202124),
                            onClick = onEdit
                        )
                    }
                    DetailInfoRow(
                        label = "Notes",
                        value = row.customer.notes.ifBlank { "Add your note" },
                        valueColor = if (row.customer.notes.isNotBlank()) Color(0xFF202124) else Color(0xFF8E8E93),
                        onClick = onEdit
                    )
                }
            }

            // Divider + Expandable Chevron Sections (Appointments, Updates, Details)
            item {
                Spacer(modifier = Modifier.height(24.dp))
                HorizontalDivider(
                    color = Color(0xFFEBEBEB),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            // 1. Appointments >
            item {
                DetailChevronSectionRow(
                    title = "Appointments",
                    badgeText = if (row.bookings.isNotEmpty()) "${row.bookings.size}" else null,
                    isExpanded = expandedSection == "Appointments",
                    onClick = {
                        expandedSection = if (expandedSection == "Appointments") null else "Appointments"
                    },
                    tag = "customer_section_appointments"
                )
                AnimatedVisibility(visible = expandedSection == "Appointments") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 6.dp)
                    ) {
                        if (row.bookings.isEmpty()) {
                            Text(
                                text = "No appointments booked yet.",
                                fontSize = 13.sp,
                                color = Color(0xFF7A7A7A),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        } else {
                            row.bookings.forEach { booking ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SoftPinkCreamCard,
                                    border = BorderStroke(0.8.dp, RoseGoldBorder.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${booking.serviceName} (#${booking.bookingRef})",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF23191E)
                                            )
                                            Text(
                                                text = "${booking.date} • ${booking.timeSlot} • ${booking.status.name}",
                                                fontSize = 11.5.sp,
                                                color = Color(0xFF6B5D62)
                                            )
                                        }
                                        Text(
                                            text = "₹${booking.amount.toInt()}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (booking.status == BookingStatus.CANCELLED) Color.Gray else Color(0xFF2E7D32)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(
                    color = Color(0xFFEBEBEB),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            // 2. Updates >
            item {
                DetailChevronSectionRow(
                    title = "Updates",
                    badgeText = null,
                    isExpanded = expandedSection == "Updates",
                    onClick = {
                        expandedSection = if (expandedSection == "Updates") null else "Updates"
                    },
                    tag = "customer_section_updates"
                )
                AnimatedVisibility(visible = expandedSection == "Updates") {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 8.dp)
                    ) {
                        val lastVisit = row.bookings.maxByOrNull { it.date }?.date ?: "No visits yet"
                        Text(
                            text = "• Connected with $parlourName on ${row.joinDate}",
                            fontSize = 13.sp,
                            color = Color(0xFF3C4043)
                        )
                        Text(
                            text = "• Last appointment date: $lastVisit",
                            fontSize = 13.sp,
                            color = Color(0xFF3C4043)
                        )
                        Button(
                            onClick = onWhatsApp,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text("Send WhatsApp Update", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                    }
                }
                HorizontalDivider(
                    color = Color(0xFFEBEBEB),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }

            // 3. Details >
            item {
                DetailChevronSectionRow(
                    title = "Details",
                    badgeText = "₹${row.totalPaidAmount.toInt()}",
                    isExpanded = expandedSection == "Details",
                    onClick = {
                        expandedSection = if (expandedSection == "Details") null else "Details"
                    },
                    tag = "customer_section_details"
                )
                AnimatedVisibility(visible = expandedSection == "Details") {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFAF8F9),
                        border = BorderStroke(1.dp, Color(0xFFEDE4E7)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 8.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(14.dp)
                        ) {
                            Text("Connected Since: ${row.joinDate}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1F1F1F))
                            Text("Total Spend: ₹${row.totalPaidAmount.toInt()} (Paid: ₹${paidAmount.toInt()})", fontSize = 13.sp, color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                            Text("Total Visits: ${row.totalBookings} ($completedCount completed)", fontSize = 13.sp, color = Color(0xFF4A4A4A))
                            Text("Location: ${row.customer.address.ifBlank { "Not added" }}", fontSize = 13.sp, color = Color(0xFF4A4A4A))
                            Text("Account Status: ${row.customer.accountStatus}", fontSize = 12.5.sp, color = Color(0xFF6B6B6B))
                        }
                    }
                }
                HorizontalDivider(
                    color = Color(0xFFEBEBEB),
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun CustomerInitialsAvatar(
    initials: String,
    bgColor: Color,
    textColor: Color,
    size: Dp,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
    ) {
        Text(
            text = initials,
            fontSize = fontSize,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
private fun DetailQuickActionCircle(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .border(1.dp, Color(0xFFDADCE0), CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = Color(0xFF3C4043),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    valueColor: Color,
    onClick: (() -> Unit)?
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = Color(0xFF9E9E9E),
            modifier = Modifier.width(96.dp)
        )
        Text(
            text = value,
            fontSize = 15.5.sp,
            color = valueColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DetailChevronSectionRow(
    title: String,
    badgeText: String?,
    isExpanded: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 18.dp)
            .testTag(tag)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = title,
                fontSize = 17.5.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF1F1F1F)
            )
            if (!badgeText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SoftPinkCreamAlt
                ) {
                    Text(
                        text = badgeText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = RosePrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Icon(
            imageVector = if (isExpanded) Icons.Default.ExpandMore else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = title,
            tint = Color(0xFF5F6368),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun CustomerEditorDialog(
    initial: Customer?,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, email: String, address: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf(initial?.fullName.orEmpty()) }
    var phone by remember { mutableStateOf(initial?.phone?.filter { it.isDigit() }?.takeLast(10).orEmpty()) }
    var email by remember { mutableStateOf(initial?.email.orEmpty()) }
    var address by remember { mutableStateOf(initial?.address.orEmpty()) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                text = if (initial == null) "Add New Customer" else "Edit Customer Details",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Customer Full Name *") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_name")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text("10-Digit Phone Number *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_phone")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_email")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Location / Address") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_address")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (preferences, skin type, etc.)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_customer_notes")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, email, address, notes) },
                colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                modifier = Modifier.testTag("dialog_customer_save")
            ) {
                Text(if (initial == null) "Add Customer" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun avatarStyleForCustomer(id: Long, fullName: String): Pair<Color, Color> {
    val palette = listOf(
        Color(0xFFEAECEF) to Color(0xFF1F1F1F),
        Color(0xFFE8F0FE) to Color(0xFF1A73E8),
        Color(0xFFFCE4EC) to Color(0xFFC2185B),
        Color(0xFFE8F5E9) to Color(0xFF2E7D32),
        Color(0xFF0288D1) to Color.White,
        Color(0xFFEDE7F6) to Color(0xFF512DA8)
    )
    val idx = ((id xor fullName.hashCode().toLong()) and 0x7fffffffL).toInt() % palette.size
    return palette[idx]
}
