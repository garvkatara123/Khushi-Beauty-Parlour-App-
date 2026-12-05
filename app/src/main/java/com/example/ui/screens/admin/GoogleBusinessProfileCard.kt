package com.example.ui.screens.admin

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Reviews
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notifications.ParlourNotificationHelper
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SlotAvailableGreen
import com.example.ui.viewmodel.ParlourViewModel

/**
 * Reusable Admin & Super Admin settings card for linking Google Business Profile
 * with the same Admin Gmail, setting the fixed Parlour Map Address for Customer Directions,
 * and unifying App Reviews + Google Business Reviews.
 */
@Composable
fun GoogleBusinessProfileIntegrationCard(
    viewModel: ParlourViewModel,
    actorRole: String = "Admin",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by viewModel.parlourSettings.collectAsState()
    val cloudUserEmail by viewModel.cloudUserEmail.collectAsState()
    val reviews by viewModel.reviews.collectAsState()

    val connectedAdminGmail = remember(cloudUserEmail, settings.adminEmails) {
        cloudUserEmail?.takeIf { it.isNotBlank() }
            ?: settings.adminEmails.firstOrNull().orEmpty()
    }

    var gbpEmailInput by remember(settings.googleBusinessEmail, connectedAdminGmail) {
        mutableStateOf(settings.googleBusinessEmail.ifBlank { connectedAdminGmail })
    }
    var parlourAddressInput by remember(settings.parlourAddress) {
        mutableStateOf(settings.parlourAddress)
    }
    var parlourMapsUrlInput by remember(settings.parlourMapsUrl) {
        mutableStateOf(settings.parlourMapsUrl)
    }
    var gbpProfileUrlInput by remember(settings.googleBusinessProfileUrl) {
        mutableStateOf(settings.googleBusinessProfileUrl)
    }
    var gbpReviewUrlInput by remember(settings.googleReviewUrl) {
        mutableStateOf(settings.googleReviewUrl)
    }
    var enableReviewPrompt by remember(settings.enableGoogleReviewPrompt) {
        mutableStateOf(settings.enableGoogleReviewPrompt)
    }

    var showSyncGoogleReviewDialog by remember { mutableStateOf(false) }

    val matchesAdminEmail = remember(gbpEmailInput, cloudUserEmail, settings.adminEmails) {
        val cleaned = gbpEmailInput.trim().lowercase()
        cleaned.contains("@") && (
            cleaned == cloudUserEmail?.trim()?.lowercase() ||
                settings.adminEmails.any { it.trim().lowercase() == cleaned }
            )
    }

    val googleReviewsCount = remember(reviews) {
        reviews.count { it.reviewSource.contains("Google", ignoreCase = true) }
    }
    val appReviewsCount = remember(reviews, googleReviewsCount) {
        (reviews.size - googleReviewsCount).coerceAtLeast(0)
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.3.dp, Color(0xFF90CAF9)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("google_business_integration_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        tint = Color(0xFF1565C0),
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Google Business Profile & Maps",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1E1A1D)
                        )
                        Text(
                            text = "Connect using your Admin Gmail for Reviews & Directions",
                            fontSize = 11.sp,
                            color = Color(0xFF6B5D62)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (settings.isGoogleBusinessLinked) Color(0xFFE8F5E9) else Color(0xFFFFF3E0)
                ) {
                    Text(
                        text = if (settings.isGoogleBusinessLinked) "Connected" else "Setup",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (settings.isGoogleBusinessLinked) Color(0xFF1B5E20) else Color(0xFFE65100),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Verified Admin Gmail Status Strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (matchesAdminEmail) Color(0xFFE8F5E9) else Color(0xFFE3F2FD),
                border = BorderStroke(
                    1.dp,
                    if (matchesAdminEmail) Color(0xFF81C784) else Color(0xFF90CAF9)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = if (matchesAdminEmail) Icons.Default.CheckCircle else Icons.Default.Email,
                            contentDescription = null,
                            tint = if (matchesAdminEmail) Color(0xFF2E7D32) else Color(0xFF1565C0),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (matchesAdminEmail) {
                                "Matched with Admin Gmail: ${gbpEmailInput.trim()}"
                            } else if (connectedAdminGmail.isNotBlank()) {
                                "Admin Gmail: $connectedAdminGmail"
                            } else {
                                "Enter the same Gmail used for your Google Business Profile"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (matchesAdminEmail) Color(0xFF1B5E20) else Color(0xFF0D47A1)
                        )
                    }
                    if (!matchesAdminEmail && connectedAdminGmail.isNotBlank()) {
                        Text(
                            text = "Use Gmail",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1565C0),
                            modifier = Modifier
                                .clickable { gbpEmailInput = connectedAdminGmail }
                                .padding(start = 8.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = gbpEmailInput,
                onValueChange = { gbpEmailInput = it },
                label = { Text("Google Business Admin Email") },
                placeholder = { Text("kataragarv899@gmail.com") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = Color(0xFF1565C0)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gbp_email_input")
            )

            OutlinedTextField(
                value = parlourAddressInput,
                onValueChange = { parlourAddressInput = it },
                label = { Text("Fixed Parlour Map Address (Customer Directions)") },
                placeholder = { Text("Khushi Beauty Parlour, Main Market, Hathras, UP") },
                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, tint = RosePrimary) },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gbp_address_input")
            )

            OutlinedTextField(
                value = parlourMapsUrlInput,
                onValueChange = { parlourMapsUrlInput = it },
                label = { Text("Google Maps Pin / Share Link (Optional)") },
                placeholder = { Text("https://maps.google.com/?q=Khushi+Beauty+Parlour") },
                leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = Color(0xFF2E7D32)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gbp_maps_url_input")
            )

            OutlinedTextField(
                value = gbpProfileUrlInput,
                onValueChange = { gbpProfileUrlInput = it },
                label = { Text("Google Business Profile Link") },
                placeholder = { Text("https://g.page/r/your-parlour-profile") },
                leadingIcon = { Icon(Icons.Default.Storefront, contentDescription = null, tint = Color(0xFF1565C0)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gbp_profile_url_input")
            )

            OutlinedTextField(
                value = gbpReviewUrlInput,
                onValueChange = { gbpReviewUrlInput = it },
                label = { Text("Google Review Direct Link") },
                placeholder = { Text("https://g.page/r/your-parlour/review") },
                leadingIcon = { Icon(Icons.Default.Reviews, contentDescription = null, tint = Color(0xFFE65100)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("gbp_review_url_input")
            )

            // Auto-prompt customers toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Forward Reviews Directly to Google Business",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = Color(0xFF1E1A1D)
                    )
                    Text(
                        text = "Every customer review automatically forwards directly to your Google Business review link with their name & review copied — no extra popup.",
                        fontSize = 11.sp,
                        color = Color(0xFF6B5D62)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = enableReviewPrompt,
                    onCheckedChange = { enableReviewPrompt = it },
                    colors = SwitchDefaults.colors(checkedTrackColor = SlotAvailableGreen),
                    modifier = Modifier.testTag("gbp_review_prompt_switch")
                )
            }

            // Unified Reviews Summary Strip
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFF8F9FA),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Unified Reviews: $appReviewsCount App • $googleReviewsCount Google Business",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF3E3438)
                    )
                }
            }

            Button(
                onClick = {
                    val hasLinkOrEmail = gbpEmailInput.trim().contains("@") ||
                        gbpProfileUrlInput.isNotBlank() ||
                        gbpReviewUrlInput.isNotBlank()
                    viewModel.updateGoogleBusinessIntegration(
                        googleBusinessEmail = gbpEmailInput,
                        googleBusinessProfileUrl = gbpProfileUrlInput,
                        googleReviewUrl = gbpReviewUrlInput,
                        parlourAddress = parlourAddressInput,
                        parlourMapsUrl = parlourMapsUrlInput,
                        enableGoogleReviewPrompt = enableReviewPrompt,
                        isGoogleBusinessLinked = hasLinkOrEmail,
                        actorRole = actorRole
                    )
                    Toast.makeText(
                        context,
                        "Google Business Profile & Parlour Map Address saved!",
                        Toast.LENGTH_SHORT
                    ).show()
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("gbp_save_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Google Business Integration", fontWeight = FontWeight.Bold)
            }

            HorizontalDivider(color = Color(0xFFE3F2FD))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        val url = gbpProfileUrlInput.trim().ifBlank { "https://business.google.com/" }
                        val opened = ParlourNotificationHelper.openExternalUrl(context, url)
                        if (!opened) {
                            Toast.makeText(context, "Could not open browser for Google Business Profile", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp)
                        .testTag("gbp_open_profile_button")
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Open GBP", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { showSyncGoogleReviewDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                    modifier = Modifier
                        .weight(1.2f)
                        .heightIn(min = 46.dp)
                        .testTag("gbp_add_review_button")
                ) {
                    Icon(Icons.Default.AddComment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Sync Google Review", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showSyncGoogleReviewDialog) {
        var reviewerName by remember { mutableStateOf("") }
        var reviewedService by remember { mutableStateOf("Bridal & Beauty Service") }
        var rating by remember { mutableIntStateOf(5) }
        var reviewText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showSyncGoogleReviewDialog = false },
            containerColor = Color.White,
            title = { Text("Add / Sync Google Business Review", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Import a review from your Google Business Profile so it shows alongside App Reviews in reports.",
                        fontSize = 12.sp,
                        color = Color(0xFF6B5D62)
                    )
                    OutlinedTextField(
                        value = reviewerName,
                        onValueChange = { reviewerName = it },
                        label = { Text("Customer Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reviewedService,
                        onValueChange = { reviewedService = it },
                        label = { Text("Service Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Rating:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        (1..5).forEach { star ->
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "$star Star",
                                tint = if (star <= rating) Color(0xFFFFB300) else Color(0xFFE0D4D8),
                                modifier = Modifier
                                    .size(28.dp)
                                    .clickable { rating = star }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reviewText,
                        onValueChange = { reviewText = it },
                        label = { Text("Google Review Comment") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (reviewerName.isNotBlank()) {
                            viewModel.addGoogleBusinessReview(
                                customerName = reviewerName,
                                serviceName = reviewedService,
                                rating = rating,
                                comment = reviewText,
                                actorRole = actorRole
                            )
                            Toast.makeText(context, "Google Business review synced!", Toast.LENGTH_SHORT).show()
                            showSyncGoogleReviewDialog = false
                        } else {
                            Toast.makeText(context, "Please enter customer name", Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
                ) {
                    Text("Save Review", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSyncGoogleReviewDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
