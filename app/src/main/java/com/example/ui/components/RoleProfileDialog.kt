package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.UserRole
import com.example.domain.model.displayAdminId
import com.example.domain.model.displaySuperAdminId
import com.example.domain.model.displayUniqueId
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamAlt
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.ParlourViewModel

/**
 * Shared profile dialog for Staff, Admin (Salon Owner), and Super Admin portals.
 * Displays the user's name, role, phone number, live synced email, and a Logout action.
 */
@Composable
fun RoleProfileDialog(
    viewModel: ParlourViewModel,
    role: UserRole,
    displayName: String,
    phoneNumber: String,
    emailAddress: String,
    subtitle: String,
    logoutTestTag: String,
    onDismiss: () -> Unit,
    onLogout: () -> Unit
) {
    val isSyncActive by viewModel.isFirestoreSyncActive.collectAsState()
    val cloudEmail by viewModel.cloudUserEmail.collectAsState()
    val parlourSettings by viewModel.parlourSettings.collectAsState()
    val currentCustomer by viewModel.currentCustomer.collectAsState()
    val staffList by viewModel.staffList.collectAsState()
    var showAppQrDialog by remember { mutableStateOf(false) }

    val roleLabel = when (role) {
        UserRole.STAFF -> "Staff Portal"
        UserRole.SALON_OWNER -> "Admin Portal"
        UserRole.ADMIN -> "Super Admin Portal"
        UserRole.CUSTOMER -> "Customer Profile"
    }

    val uniqueRoleId = remember(role, parlourSettings, currentCustomer, staffList, displayName, phoneNumber) {
        when (role) {
            UserRole.ADMIN -> parlourSettings.displaySuperAdminId()
            UserRole.SALON_OWNER -> parlourSettings.displayAdminId()
            UserRole.CUSTOMER -> currentCustomer?.displayUniqueId() ?: "CUST-0001"
            UserRole.STAFF -> staffList.firstOrNull {
                (phoneNumber.isNotBlank() && it.phone.filter { c -> c.isDigit() }.takeLast(10) == phoneNumber.filter { c -> c.isDigit() }.takeLast(10)) ||
                    it.fullName.equals(displayName, ignoreCase = true)
            }?.displayUniqueId() ?: "STAFF-0001"
        }
    }

    val resolvedEmail = cloudEmail?.takeIf { it.isNotBlank() }
        ?: emailAddress.takeIf { it.isNotBlank() }
        ?: "Not linked yet"

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SoftPinkCreamCard,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(RosePrimary, HotPinkAccent))
                        )
                ) {
                    Text(
                        text = displayName.trim().take(1).uppercase().ifBlank { "K" },
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName.ifBlank { roleLabel },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1E1A1D),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = RoseContainer,
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        Text(
                            text = roleLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RosePrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ProfileDetailRow(
                    icon = Icons.Default.Badge,
                    label = "Unique ID",
                    value = uniqueRoleId
                )
                if (subtitle.isNotBlank()) {
                    ProfileDetailRow(
                        icon = Icons.Default.Badge,
                        label = "Role / Department",
                        value = subtitle
                    )
                }
                ProfileDetailRow(
                    icon = Icons.Default.Person,
                    label = "Name",
                    value = displayName.ifBlank { roleLabel }
                )
                ProfileDetailRow(
                    icon = Icons.Default.Phone,
                    label = "Phone Number",
                    value = phoneNumber.ifBlank { "Not set" }
                )
                ProfileDetailRow(
                    icon = Icons.Default.Email,
                    label = "Live Email",
                    value = resolvedEmail
                )

                if (isSyncActive || !cloudEmail.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFE8F5E9),
                        border = BorderStroke(1.dp, Color(0xFFA5D6A7)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudDone,
                                contentDescription = "Live Sync Connected",
                                tint = Color(0xFF2E7D32),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Live Cloud Sync Connected",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1B5E20)
                            )
                        }
                    }
                } else {
                    CloudSyncBanner(
                        viewModel = viewModel,
                        showOnlyWhenDisconnected = true
                    )
                }

                if (role == UserRole.SALON_OWNER || role == UserRole.ADMIN) {
                    OutlinedButton(
                        onClick = { showAppQrDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, RosePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("profile_show_app_qr_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = "Customer App Download QR",
                            tint = RosePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Customer App Download QR",
                            color = RosePrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onLogout()
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD32F2F),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(logoutTestTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Logout",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Logout",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, RoseGoldBorder),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("role_profile_close_button")
            ) {
                Text(
                    text = "Close",
                    color = RosePrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    )

    if (showAppQrDialog) {
        AppDownloadQrViewerDialog(
            parlourName = parlourSettings.parlourName,
            downloadUrl = parlourSettings.appDownloadUrl,
            onDismiss = { showAppQrDialog = false }
        )
    }
}

@Composable
private fun ProfileDetailRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SoftPinkCreamAlt,
        border = BorderStroke(0.8.dp, RoseGoldBorder.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = RosePrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF7A6D72)
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = value,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1E1A1D),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
