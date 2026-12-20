package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.BuildConfig
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.RoseGoldBorder
import com.example.ui.theme.RosePrimary
import com.example.ui.theme.SoftPinkCreamCard
import com.example.ui.viewmodel.ParlourViewModel
import com.example.updater.AppUpdateInfo
import com.example.updater.AppUpdateManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private sealed interface UpdateSheetStage {
    data object Idle : UpdateSheetStage
    data object Downloading : UpdateSheetStage
    data object NeedsInstallPermission : UpdateSheetStage
    data object ReadyToInstall : UpdateSheetStage
    data class Error(val message: String) : UpdateSheetStage
}

/**
 * Automatically checks GitHub Releases on app open and slides up a sleek bottom sheet
 * with "Update Now" (downloads APK + launches Android Package Installer) and "Remind Later".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUpdateBottomSheetHost(
    viewModel: ParlourViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val settings by viewModel.parlourSettings.collectAsState()

    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
    var stage by remember { mutableStateOf<UpdateSheetStage>(UpdateSheetStage.Idle) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var downloadedApkFile by remember { mutableStateOf<File?>(null) }

    // Check quietly once on app open (short delay so first frame stays super snappy)
    LaunchedEffect(Unit) {
        delay(1200L)
        val found = AppUpdateManager.checkForUpdate(
            context = context,
            currentVersionCode = BuildConfig.VERSION_CODE,
            currentVersionName = BuildConfig.VERSION_NAME,
            configuredDownloadUrl = settings.appDownloadUrl
        )
        if (found != null) {
            availableUpdate = found
            stage = UpdateSheetStage.Idle
        }
    }

    // Resume automatically into the APK installer right after user enables "Install unknown apps"
    DisposableEffect(lifecycleOwner, downloadedApkFile, stage) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && stage == UpdateSheetStage.NeedsInstallPermission) {
                val apk = downloadedApkFile
                if (apk != null && apk.exists() && AppUpdateManager.canRequestPackageInstalls(context)) {
                    val launched = AppUpdateManager.launchApkInstaller(context, apk)
                    stage = if (launched.isSuccess) {
                        UpdateSheetStage.ReadyToInstall
                    } else {
                        UpdateSheetStage.Error("Could not launch installer. Kripya browser se download karein.")
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val update = availableUpdate ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun startDownloadAndInstall() {
        if (stage == UpdateSheetStage.Downloading) return
        downloadProgress = 0
        stage = UpdateSheetStage.Downloading
        scope.launch {
            val res = AppUpdateManager.downloadApkWithProgress(
                context = context,
                apkUrl = update.apkUrl,
                onProgress = { pct -> downloadProgress = pct }
            )
            res.fold(
                onSuccess = { apkFile ->
                    downloadedApkFile = apkFile
                    if (AppUpdateManager.canRequestPackageInstalls(context)) {
                        val launched = AppUpdateManager.launchApkInstaller(context, apkFile)
                        stage = if (launched.isSuccess) {
                            UpdateSheetStage.ReadyToInstall
                        } else {
                            UpdateSheetStage.Error("Installer open nahi ho paya. Neeche Retry ya Browser button dabayein.")
                        }
                    } else {
                        stage = UpdateSheetStage.NeedsInstallPermission
                    }
                },
                onFailure = { err ->
                    stage = UpdateSheetStage.Error(
                        err.message ?: "Update download fail ho gaya. Internet check karke dobara try karein."
                    )
                }
            )
        }
    }

    fun dismissForLater() {
        AppUpdateManager.markRemindLater(context, update.tagName)
        availableUpdate = null
        Toast.makeText(context, "Theek hai, baad me yaad dilaya jayega.", Toast.LENGTH_SHORT).show()
    }

    ModalBottomSheet(
        onDismissRequest = {
            if (stage != UpdateSheetStage.Downloading) {
                dismissForLater()
            }
        },
        sheetState = sheetState,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("app_update_bottom_sheet")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 22.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(RoseContainer)
            ) {
                Icon(
                    imageVector = Icons.Default.SystemUpdate,
                    contentDescription = "New App Update Available",
                    tint = RosePrimary,
                    modifier = Modifier.size(34.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFFE8F5E9),
                border = BorderStroke(1.dp, Color(0xFFA5D6A7))
            ) {
                Text(
                    text = "v${BuildConfig.VERSION_NAME}  →  v${update.versionName}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1B5E20),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Text(
                text = "New App Update Available!",
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF1E1A1D),
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SoftPinkCreamCard,
                border = BorderStroke(1.dp, RoseGoldBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Text(
                        text = "What's new in this update",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = RosePrimary
                    )
                    Text(
                        text = update.releaseNotes,
                        fontSize = 13.sp,
                        color = Color(0xFF3E3036),
                        lineHeight = 18.sp
                    )
                }
            }

            when (val current = stage) {
                UpdateSheetStage.Idle -> {
                    Button(
                        onClick = { startDownloadAndInstall() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("app_update_now_button")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Update Now", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = { dismissForLater() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("app_update_remind_later_button")
                    ) {
                        Text(
                            text = "Remind Later",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF6B5D62)
                        )
                    }
                }

                UpdateSheetStage.Downloading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                    ) {
                        if (downloadProgress > 0) {
                            LinearProgressIndicator(
                                progress = { downloadProgress / 100f },
                                color = RosePrimary,
                                trackColor = RoseContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = "Downloading update... $downloadProgress%",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = RosePrimary
                            )
                        } else {
                            LinearProgressIndicator(
                                color = RosePrimary,
                                trackColor = RoseContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = "Starting download...",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = RosePrimary
                            )
                        }
                        Text(
                            text = "Download complete hote hi install option apne aap khul jayega.",
                            fontSize = 11.5.sp,
                            color = Color(0xFF6B5D62),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                UpdateSheetStage.NeedsInstallPermission -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF8E1),
                        border = BorderStroke(1.dp, Color(0xFFFFE082)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFFE65100))
                            Text(
                                text = "Update complete karne ke liye ek baar 'Allow from this source' ON karein.",
                                fontSize = 12.5.sp,
                                color = Color(0xFF5D4037),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(AppUpdateManager.createInstallUnknownAppsIntent(context))
                            }.onFailure {
                                Toast.makeText(context, "Could not open install settings.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Text("Allow & Install Update", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = { dismissForLater() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Remind Later", color = Color(0xFF6B5D62), fontWeight = FontWeight.SemiBold)
                    }
                }

                UpdateSheetStage.ReadyToInstall -> {
                    Button(
                        onClick = {
                            val apk = downloadedApkFile
                            if (apk != null && apk.exists()) {
                                val launched = AppUpdateManager.launchApkInstaller(context, apk)
                                if (launched.isFailure) {
                                    stage = UpdateSheetStage.Error("Installer reopen nahi ho paya.")
                                }
                            } else {
                                startDownloadAndInstall()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Text("Install Downloaded Update", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = { dismissForLater() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Remind Later", color = Color(0xFF6B5D62), fontWeight = FontWeight.SemiBold)
                    }
                }

                is UpdateSheetStage.Error -> {
                    Text(
                        text = current.message,
                        fontSize = 12.5.sp,
                        color = Color(0xFFC62828),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { startDownloadAndInstall() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RosePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        Text("Retry Update", fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(update.apkUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RosePrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = RosePrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download via Browser", color = RosePrimary, fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = { dismissForLater() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Remind Later", color = Color(0xFF6B5D62), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
