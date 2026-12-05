package com.example.ui.components

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.notifications.ParlourNotificationHelper
import com.example.ui.theme.HotPinkAccent
import com.example.ui.theme.SoftPinkCreamAlt
import com.example.ui.viewmodel.ParlourViewModel

/**
 * One-time modal popup whenever any role (Customer, Staff, Admin, Super Admin)
 * creates their profile or enters their portal, asking to enable notifications permanently.
 */
@Composable
fun AutoNotificationPermissionPopup(
    viewModel: ParlourViewModel,
    roleLabel: String,
    activeTriggerKey: String
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    var dismissedThisSession by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.markNotificationPromptCompleted()
        } else {
            dismissedThisSession = true
        }
        showDialog = false
        ParlourNotificationHelper.ensureChannel(context)
        Toast.makeText(
            context,
            if (granted) "Notifications permanently enabled for $roleLabel!"
            else "In-app alerts active. You can allow phone alerts anytime in Notifications.",
            Toast.LENGTH_SHORT
        ).show()
    }

    LaunchedEffect(activeTriggerKey, dismissedThisSession) {
        if (dismissedThisSession) return@LaunchedEffect
        val alreadyAllowed = viewModel.isNotificationPromptCompleted()
        val needsRuntimePermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ParlourNotificationHelper.hasNotificationPermission(context)
        if (!alreadyAllowed || needsRuntimePermission) {
            showDialog = true
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = {
                dismissedThisSession = true
                showDialog = false
            },
            containerColor = Color.White,
            icon = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(SoftPinkCreamAlt)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Allow Notifications",
                        tint = HotPinkAccent,
                        modifier = Modifier.size(30.dp)
                    )
                }
            },
            title = {
                Text(
                    text = "Allow Notifications & Reminders",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color(0xFF23191E)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Allow notifications once for $roleLabel to always stay updated:",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF4A3D42)
                    )
                    Text(
                        text = "• Instant booking & status alerts\n• 1-day & 2-hour appointment reminders\n• New parlour offers & service completion review prompts",
                        fontSize = 12.5.sp,
                        lineHeight = 19.sp,
                        color = Color(0xFF6B5D62)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        ParlourNotificationHelper.ensureChannel(context)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !ParlourNotificationHelper.hasNotificationPermission(context)
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.markNotificationPromptCompleted()
                            showDialog = false
                            Toast.makeText(
                                context,
                                "Notifications permanently enabled for $roleLabel!",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HotPinkAccent),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("notif_popup_allow_button")
                ) {
                    Text("Allow Notifications", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        dismissedThisSession = true
                        showDialog = false
                    },
                    modifier = Modifier.testTag("notif_popup_later_button")
                ) {
                    Text("Later", color = Color(0xFF7A6D72), fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}
