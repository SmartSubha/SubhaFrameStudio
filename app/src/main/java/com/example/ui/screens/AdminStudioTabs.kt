package com.example.ui.screens

import android.net.Uri
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlbumSubmission
import com.example.data.EditRequest
import com.example.data.EmailNotificationLog
import com.example.data.NotificationTargetScope
import com.example.data.PhotoFavorite
import com.example.data.PhotoVisibility
import com.example.data.StudioConfig
import com.example.data.StudioConstants
import com.example.data.StudioNotification
import com.example.data.UnlockRequest
import com.example.data.UploadMetadataConfig
import com.example.data.UploadProgressState
import com.example.data.UserProfile
import com.example.data.VaultPhoto
import com.example.ui.components.FloatingGlassCard
import com.example.ui.components.MagneticActionButton
import com.example.ui.components.SharodiyaLotusWatermarkCanvas
import com.example.ui.components.StudioAsyncPhoto
import com.example.ui.components.WatermarkOverlay
import com.example.ui.theme.DiyaGold
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.SindoorCrimson
import com.example.util.LocationVerificationHelper
import kotlin.math.roundToInt

internal enum class AdminTab(val label: String) {
    HOME("Home"),
    UPLOAD("Upload"),
    VAULT("Vault"),
    INBOX("Inbox")
}

@Composable
internal fun AdminHomeTab(
    photos: List<VaultPhoto>,
    clients: List<UserProfile>,
    pendingUnlocks: List<UnlockRequest>,
    pendingEdits: List<EditRequest>,
    pendingAlbumsCount: Int,
    onNavigateTab: (AdminTab) -> Unit,
    onOpenNotifyInbox: () -> Unit,
    onSwitchToClientView: () -> Unit,
    onReviewUnlockRequest: (UnlockRequest, Boolean) -> Unit
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    val dlOnCount = remember(photos) { photos.count { it.allowDownload } }
    val dlOffCount = (photos.size - dlOnCount).coerceAtLeast(0)
    val onlineClients = remember(clients) { clients.filter { it.online } }
    val totalPending = pendingUnlocks.size + pendingEdits.size + pendingAlbumsCount

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Sleek naux.party Studio Console Overview Card
        item(key = "home_summary") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(studioColors.heroStart, studioColors.heroMid)
                        )
                    )
                    .border(1.dp, Color(0xFF2B2B36), RoundedCornerShape(22.dp))
            ) {
                SharodiyaLotusWatermarkCanvas(
                    tint = DiyaGold,
                    alpha = 0.09f,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(studioColors.liveGreen)
                                )
                                Text(
                                    text = "STUDIO CONSOLE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF9494A3)
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Studio Overview",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color(0xFFF5F5F7)
                            )
                            Text(
                                text = if (photos.isEmpty()) "Ready for your first drop" else "$dlOnCount Downloads ON  •  $dlOffCount OFF",
                                style = MaterialTheme.typography.bodySmall,
                                color = DiyaGold
                            )
                        }
                        if (totalPending > 0) {
                            Surface(
                                onClick = { onNavigateTab(AdminTab.INBOX) },
                                shape = RoundedCornerShape(50.dp),
                                color = DiyaGold
                            ) {
                                Text(
                                    text = "$totalPending Pending",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF08080A),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HomeKpiBox("MEDIA", "${photos.size}", Modifier.weight(1f))
                        HomeKpiBox("DL ON", "$dlOnCount", Modifier.weight(1f))
                        HomeKpiBox("CLIENTS", "${clients.size}", Modifier.weight(1f))
                        HomeKpiBox("ONLINE", "${onlineClients.size}", Modifier.weight(1f))
                    }
                }
            }
        }

        // 2. Clear 2x2 Quick-Action Grid (Immediate Mental Model!)
        item(key = "home_quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickActionTile(
                        title = "Upload Media",
                        subtitle = "Photos, videos & 4K",
                        icon = Icons.Rounded.CloudUpload,
                        accent = if (studioColors.isDark) DiyaGold else SindoorCrimson,
                        testTagName = "quick_action_upload",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(AdminTab.UPLOAD) }
                    )
                    QuickActionTile(
                        title = "Manage Vault",
                        subtitle = "Download ON/OFF & Edit",
                        icon = Icons.Rounded.PhotoLibrary,
                        accent = studioColors.goldAccent,
                        testTagName = "quick_action_vault",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateTab(AdminTab.VAULT) }
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    QuickActionTile(
                        title = "Send Alert",
                        subtitle = "Notify all or 1 client",
                        icon = Icons.Rounded.Campaign,
                        accent = studioColors.goldAccent,
                        testTagName = "quick_action_notify",
                        modifier = Modifier.weight(1f),
                        onClick = onOpenNotifyInbox
                    )
                    QuickActionTile(
                        title = "Client View",
                        subtitle = "Preview client gallery",
                        icon = Icons.Rounded.Visibility,
                        accent = if (studioColors.isDark) DiyaGold else SindoorCrimson,
                        testTagName = "quick_action_client_view",
                        modifier = Modifier.weight(1f),
                        onClick = onSwitchToClientView
                    )
                }
            }
        }

        // 3. Actionable Pending Download Requests (Shown immediately if any exist)
        if (pendingUnlocks.isNotEmpty()) {
            item(key = "home_pending_downloads") {
                FloatingGlassCard(cornerRadius = 20.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Download Access Requests (${pendingUnlocks.size})",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "See all",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable { onNavigateTab(AdminTab.INBOX) }
                            )
                        }
                        pendingUnlocks.take(3).forEach { req ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .padding(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.photoTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(req.clientName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(
                                    onClick = { onReviewUnlockRequest(req, true) },
                                    shape = RoundedCornerShape(50.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "Allow",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onReviewUnlockRequest(req, false) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Decline", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Compact Live Clients Card
        item(key = "home_clients") {
            FloatingGlassCard(cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Recent Clients",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = studioColors.liveGreenContainer
                        ) {
                            Text(
                                text = "${onlineClients.size} Online",
                                style = MaterialTheme.typography.labelSmall,
                                color = studioColors.liveGreen,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (clients.isEmpty()) {
                        Text(
                            text = "Clients appear here automatically once they sign in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        clients.take(4).forEach { client ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .padding(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (client.online) studioColors.liveGreen else MaterialTheme.colorScheme.outline)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = client.displayName.ifBlank { client.email },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = client.locationLabel.ifBlank { if (client.online) "Online now" else "Offline" },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (client.gpsVerified && (client.lastLat != 0.0 || client.lastLng != 0.0)) {
                                    IconButton(
                                        onClick = {
                                            LocationVerificationHelper.openGoogleMapsPin(
                                                context, client.lastLat, client.lastLng, client.displayName
                                            )
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocationOn,
                                            contentDescription = "View client location",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeKpiBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0x16FFFFFF),
        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFF5F5F7)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = DiyaGold
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTagName: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FloatingGlassCard(
        cornerRadius = 18.dp,
        onClick = onClick,
        modifier = modifier.testTag(testTagName)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(21.dp))
                }
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminUploadAndWatermarkTab(
    studioConfig: StudioConfig,
    photos: List<VaultPhoto>,
    nonAdminClients: List<UserProfile>,
    uploadProgress: UploadProgressState?,
    loadBlobBase64: suspend (String) -> String?,
    onLaunchPhotoPicker: (UploadMetadataConfig) -> Unit,
    onLaunchVideoPicker: (UploadMetadataConfig) -> Unit,
    onUploadExternalMediaLink: (title: String, url: String, isVideo: Boolean, metadata: UploadMetadataConfig, onDone: () -> Unit) -> Unit,
    onDismissUploadProgress: () -> Unit,
    onOpenVaultAfterUpload: () -> Unit,
    onSaveWatermarkConfig: (StudioConfig) -> Unit,
    onLaunchWatermarkPngPicker: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    var subMode by remember { mutableStateOf(0) } // 0 = Upload Files, 1 = Watermark Studio

    // Custom upload metadata inputs
    var customTitleInput by remember { mutableStateOf("") }
    var shootInfoInput by remember { mutableStateOf("") }
    var descriptionInput by remember { mutableStateOf("") }
    var customTagsInput by remember { mutableStateOf("") }

    var selectedFolder by remember { mutableStateOf("Portraits") }
    var visibilityMode by remember { mutableStateOf(PhotoVisibility.PUBLIC) }
    var selectedClientUids by remember { mutableStateOf<Set<String>>(emptySet()) }
    var allowDownloadOnUpload by remember { mutableStateOf(true) }
    var proofingOnUpload by remember { mutableStateOf(true) }

    var showCloudLinkForm by remember { mutableStateOf(false) }
    var cloudUrlInput by remember { mutableStateOf("") }
    var cloudIsVideo by remember { mutableStateOf(true) }

    var wmX by remember(studioConfig.watermarkX) { mutableStateOf(studioConfig.watermarkX.toFloat()) }
    var wmY by remember(studioConfig.watermarkY) { mutableStateOf(studioConfig.watermarkY.toFloat()) }
    var wmScale by remember(studioConfig.watermarkScale) { mutableStateOf(studioConfig.watermarkScale.toFloat()) }
    var wmOpacity by remember(studioConfig.watermarkOpacity) { mutableStateOf(studioConfig.watermarkOpacity.toFloat()) }
    var wmProofing by remember(studioConfig.proofingMode) { mutableStateOf(studioConfig.proofingMode) }

    fun buildCurrentMetadata(): UploadMetadataConfig = UploadMetadataConfig(
        customTitle = customTitleInput.trim(),
        description = descriptionInput.trim(),
        shootInfo = shootInfoInput.trim(),
        customTags = customTagsInput.trim(),
        folder = selectedFolder,
        visibility = visibilityMode,
        assignedUids = if (visibilityMode == PhotoVisibility.PUBLIC) emptyList() else selectedClientUids.toList(),
        lockDownload = !allowDownloadOnUpload,
        proofingMode = proofingOnUpload
    )

    val isUploadingActive = uploadProgress != null && !uploadProgress.isFinished
    val audienceReady = visibilityMode == PhotoVisibility.PUBLIC || selectedClientUids.isNotEmpty()
    val audienceSummary = when (visibilityMode) {
        PhotoVisibility.PUBLIC -> "All Users"
        PhotoVisibility.SINGLE_CLIENT -> {
            val uid = selectedClientUids.firstOrNull()
            val c = nonAdminClients.firstOrNull { it.uid == uid }
            c?.displayName?.ifBlank { c.email.substringBefore("@") } ?: "Select 1 Client"
        }
        PhotoVisibility.MULTI_CLIENT -> {
            if (selectedClientUids.isEmpty()) "Select Clients" else "${selectedClientUids.size} Clients"
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Clean 2-Tab Sub-Switcher (Upload Files | Watermark)
        SegmentedPillRow(
            options = listOf("Upload Media", "Watermark"),
            selectedIndex = subMode,
            onSelect = { subMode = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (subMode == 0) {
                // Live Upload Progress Tracker Card (always visible at top during & after upload!)
                if (uploadProgress != null) {
                    item(key = "live_upload_progress_card") {
                        val accent = if (uploadProgress.isFinished && uploadProgress.failedFiles == 0) {
                            studioColors.liveGreen
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                        FloatingGlassCard(
                            cornerRadius = 20.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("live_upload_progress_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50.dp),
                                        color = if (uploadProgress.isFinished) studioColors.liveGreenContainer else MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(7.dp)
                                                    .clip(CircleShape)
                                                    .background(accent)
                                            )
                                            Text(
                                                text = if (uploadProgress.isFinished) {
                                                    "DONE  •  ${uploadProgress.completedFiles}/${uploadProgress.totalFiles} UPLOADED"
                                                } else {
                                                    "LIVE  •  ${uploadProgress.completedFiles}/${uploadProgress.totalFiles} UPLOADED"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accent
                                            )
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        text = "${(uploadProgress.overallProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { uploadProgress.overallProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50.dp)),
                                    color = accent,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )

                                Text(
                                    text = uploadProgress.currentFileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = uploadProgress.statusLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (uploadProgress.isFinished) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        MagneticActionButton(
                                            text = "Open Vault →",
                                            icon = Icons.Rounded.PhotoLibrary,
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            testTagName = "upload_done_open_vault",
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                            modifier = Modifier.weight(1f),
                                            onClick = {
                                                onDismissUploadProgress()
                                                onOpenVaultAfterUpload()
                                            }
                                        )
                                        Surface(
                                            onClick = onDismissUploadProgress,
                                            shape = RoundedCornerShape(50.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Text(
                                                text = "Dismiss",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 1: Custom Data (Title / Name, Shoot Info, Description & Others)
                item(key = "upload_custom_metadata") {
                    FloatingGlassCard(cornerRadius = 20.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("1. Custom Details", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Add custom name, info, description & notes (optional)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (customTitleInput.isNotBlank() || shootInfoInput.isNotBlank() || descriptionInput.isNotBlank() || customTagsInput.isNotBlank()) {
                                    Surface(
                                        onClick = {
                                            customTitleInput = ""
                                            shootInfoInput = ""
                                            descriptionInput = ""
                                            customTagsInput = ""
                                        },
                                        shape = RoundedCornerShape(50.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = "Clear",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = customTitleInput,
                                onValueChange = { if (it.length <= 100) customTitleInput = it },
                                label = { Text("Name / Title") },
                                placeholder = { Text("e.g. Aarav & Meera Reception (auto-numbered for batch)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upload_custom_title_input")
                            )

                            OutlinedTextField(
                                value = shootInfoInput,
                                onValueChange = { if (it.length <= 240) shootInfoInput = it },
                                label = { Text("Info (Event / Date / Venue / Camera)") },
                                placeholder = { Text("e.g. Haldi • 12 Dec • Kolkata • Sony A7 IV") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upload_shoot_info_input")
                            )

                            OutlinedTextField(
                                value = descriptionInput,
                                onValueChange = { if (it.length <= 1000) descriptionInput = it },
                                label = { Text("Description / Story") },
                                placeholder = { Text("Write a caption, story, or note for your client...") },
                                minLines = 2,
                                maxLines = 4,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upload_description_input")
                            )

                            OutlinedTextField(
                                value = customTagsInput,
                                onValueChange = { if (it.length <= 160) customTagsInput = it },
                                label = { Text("Other Info / Tags") },
                                placeholder = { Text("e.g. Album Hero, Color Graded, Print Ready") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upload_custom_tags_input")
                            )
                        }
                    }
                }

                // Step 2: Download ON/OFF & Watermark Settings
                item(key = "upload_permissions") {
                    FloatingGlassCard(cornerRadius = 20.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("2. Download Option & Watermark", style = MaterialTheme.typography.titleMedium)

                            // Clear 2-Way Download ON / OFF Pill Selector
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    onClick = { allowDownloadOnUpload = true },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (allowDownloadOnUpload) studioColors.liveGreenContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (allowDownloadOnUpload) studioColors.liveGreen else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("upload_download_on_pill")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LockOpen,
                                            contentDescription = "Download ON",
                                            tint = if (allowDownloadOnUpload) studioColors.liveGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Download ON",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (allowDownloadOnUpload) FontWeight.Bold else FontWeight.Medium,
                                            color = if (allowDownloadOnUpload) studioColors.liveGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { allowDownloadOnUpload = false },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (!allowDownloadOnUpload) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.2.dp,
                                        if (!allowDownloadOnUpload) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("upload_download_off_pill")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Download OFF",
                                            tint = if (!allowDownloadOnUpload) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "Download OFF",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (!allowDownloadOnUpload) FontWeight.Bold else FontWeight.Medium,
                                            color = if (!allowDownloadOnUpload) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Text(
                                text = if (allowDownloadOnUpload) {
                                    "Clients can download original files straight to their device gallery."
                                } else {
                                    "View-only proofing mode — clients can view & favorite but must request download."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Center Proofing Watermark", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = if (proofingOnUpload) "Shows center logo + corner signature" else "Corner studio signature only",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = proofingOnUpload,
                                    onCheckedChange = { proofingOnUpload = it }
                                )
                            }
                        }
                    }
                }

                // Step 3: Folder & Target Audience (All Users OR Specific Client(s))
                item(key = "upload_destination") {
                    FloatingGlassCard(cornerRadius = 20.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("3. Folder & Audience", style = MaterialTheme.typography.titleMedium)

                            Text(
                                text = "FOLDER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                StudioConstants.FOLDERS.forEach { folder ->
                                    val selected = selectedFolder == folder
                                    Surface(
                                        onClick = { selectedFolder = folder },
                                        shape = RoundedCornerShape(50.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        )
                                    ) {
                                        Text(
                                            text = folder,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Text(
                                text = "WHO CAN SEE THIS UPLOAD",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            SegmentedPillRow(
                                options = listOf("All Users", "1 Client", "Multi Clients"),
                                selectedIndex = when (visibilityMode) {
                                    PhotoVisibility.PUBLIC -> 0
                                    PhotoVisibility.SINGLE_CLIENT -> 1
                                    PhotoVisibility.MULTI_CLIENT -> 2
                                },
                                onSelect = { idx ->
                                    visibilityMode = when (idx) {
                                        0 -> PhotoVisibility.PUBLIC
                                        1 -> PhotoVisibility.SINGLE_CLIENT
                                        else -> PhotoVisibility.MULTI_CLIENT
                                    }
                                    if (visibilityMode == PhotoVisibility.SINGLE_CLIENT && selectedClientUids.size > 1) {
                                        selectedClientUids = setOf(selectedClientUids.first())
                                    }
                                }
                            )

                            if (visibilityMode != PhotoVisibility.PUBLIC) {
                                if (nonAdminClients.isEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "No clients have signed in yet. Switch to 'All Users' or wait for your client to sign in once.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                } else {
                                    if (selectedClientUids.isEmpty()) {
                                        Text(
                                            text = if (visibilityMode == PhotoVisibility.SINGLE_CLIENT) {
                                                "Tap 1 client below to assign this upload:"
                                            } else {
                                                "Tap one or more clients below to assign this upload:"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        nonAdminClients.forEach { client ->
                                            val chosen = client.uid in selectedClientUids
                                            Surface(
                                                onClick = {
                                                    selectedClientUids = if (visibilityMode == PhotoVisibility.SINGLE_CLIENT) {
                                                        setOf(client.uid)
                                                    } else {
                                                        if (chosen) selectedClientUids - client.uid else selectedClientUids + client.uid
                                                    }
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("upload_client_option_${client.uid}")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(if (client.online) studioColors.liveGreen else MaterialTheme.colorScheme.outline)
                                                    )
                                                    Spacer(Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = client.displayName.ifBlank { client.email.substringBefore("@") },
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = client.email,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    if (chosen) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(24.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = "Selected",
                                                                    tint = MaterialTheme.colorScheme.onPrimary,
                                                                    modifier = Modifier.size(15.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step 4: Pick & Upload Photos / Videos / Cloud Link with Live Config Summary
                item(key = "upload_pickers") {
                    FloatingGlassCard(cornerRadius = 20.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("4. Select Files & Upload", style = MaterialTheme.typography.titleMedium)

                            // Live Summary Pill
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "$selectedFolder  •  $audienceSummary  •  ${if (allowDownloadOnUpload) "DL ON" else "DL OFF"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (audienceReady) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    onClick = {
                                        if (!isUploadingActive) {
                                            onLaunchPhotoPicker(buildCurrentMetadata())
                                        }
                                    },
                                    enabled = !isUploadingActive,
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (audienceReady && !isUploadingActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bulk_uploader_button")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(vertical = 18.dp, horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CloudUpload,
                                            contentDescription = "Upload Photos",
                                            tint = if (audienceReady && !isUploadingActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(
                                            text = "Upload Photos",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (audienceReady && !isUploadingActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "MULTI-SELECT LOSSLESS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (audienceReady && !isUploadingActive) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        if (!isUploadingActive) {
                                            onLaunchVideoPicker(buildCurrentMetadata())
                                        }
                                    },
                                    enabled = !isUploadingActive,
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bulk_video_uploader_button")
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(vertical = 18.dp, horizontal = 10.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Videocam,
                                            contentDescription = "Upload Videos",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(26.dp)
                                        )
                                        Text(
                                            text = "Upload Videos",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "ORIGINAL QUALITY",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Collapsible Unlimited Cloud Link (inherits all custom metadata above!)
                            Surface(
                                onClick = { showCloudLinkForm = !showCloudLinkForm },
                                shape = RoundedCornerShape(50.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("toggle_cloud_url_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (showCloudLinkForm) "Hide 4K / RAW Cloud URL" else "Or link a 4K Video / RAW URL",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (showCloudLinkForm) {
                                OutlinedTextField(
                                    value = cloudUrlInput,
                                    onValueChange = { cloudUrlInput = it },
                                    label = { Text("Direct HTTPS URL") },
                                    placeholder = { Text("https://...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = cloudIsVideo, onClick = { cloudIsVideo = true }, label = { Text("4K Video") })
                                    FilterChip(selected = !cloudIsVideo, onClick = { cloudIsVideo = false }, label = { Text("RAW Photo") })
                                }
                                MagneticActionButton(
                                    text = "Add Link to Vault",
                                    icon = Icons.Rounded.CloudUpload,
                                    enabled = !isUploadingActive && cloudUrlInput.trim().startsWith("http"),
                                    testTagName = "submit_cloud_url_button",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        onUploadExternalMediaLink(
                                            customTitleInput,
                                            cloudUrlInput,
                                            cloudIsVideo,
                                            buildCurrentMetadata()
                                        ) {
                                            cloudUrlInput = ""
                                            showCloudLinkForm = false
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                // Dedicated Watermark Studio Sub-Tab
                item(key = "watermark_studio") {
                    val previewConfig = studioConfig.copy(
                        watermarkX = wmX.toDouble(),
                        watermarkY = wmY.toDouble(),
                        watermarkScale = wmScale.toDouble(),
                        watermarkOpacity = wmOpacity.toDouble(),
                        proofingMode = wmProofing
                    )
                    FloatingGlassCard(cornerRadius = 20.dp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Watermark Position & Style", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Drag logo on canvas to reposition",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    onClick = onLaunchWatermarkPngPicker,
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.testTag("upload_watermark_png_button")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    ) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Custom PNG", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            val previewPhoto = remember(photos) { photos.firstOrNull { !it.isVideoAsset() } }
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1.45f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, dragAmount ->
                                            change.consume()
                                            val w = size.width.toFloat().coerceAtLeast(1f)
                                            val h = size.height.toFloat().coerceAtLeast(1f)
                                            wmX = (wmX + dragAmount.x / w).coerceIn(0.08f, 0.92f)
                                            wmY = (wmY + dragAmount.y / h).coerceIn(0.08f, 0.92f)
                                        }
                                    }
                                    .testTag("watermark_drag_canvas")
                            ) {
                                if (previewPhoto != null) {
                                    StudioAsyncPhoto(
                                        imageSource = previewPhoto.displayPreviewSource(),
                                        contentDescription = "Watermark preview",
                                        loadBlobBase64 = loadBlobBase64,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.22f)))
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFF141821))
                                    ) {
                                        Canvas(Modifier.fillMaxSize()) {
                                            val grid = DiyaGold.copy(alpha = 0.14f)
                                            for (i in 1..2) {
                                                drawLine(grid, Offset(size.width * i / 3f, 0f), Offset(size.width * i / 3f, size.height))
                                                drawLine(grid, Offset(0f, size.height * i / 3f), Offset(size.width, size.height * i / 3f))
                                            }
                                        }
                                    }
                                }
                                WatermarkOverlay(config = previewConfig, proofingModeOverride = wmProofing)
                            }

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Scale ${(wmScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                                Text("Opacity ${(wmOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Slider(
                                    value = wmScale,
                                    onValueChange = { wmScale = it },
                                    valueRange = 0.15f..0.75f,
                                    colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.weight(1f)
                                )
                                Slider(
                                    value = wmOpacity,
                                    onValueChange = { wmOpacity = it },
                                    valueRange = 0.10f..1.0f,
                                    colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Show Center Proofing Logo", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Switch(checked = wmProofing, onCheckedChange = { wmProofing = it })
                            }

                            MagneticActionButton(
                                text = "Save Watermark",
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                testTagName = "save_watermark_button",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { onSaveWatermarkConfig(previewConfig) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminVaultManagerTab(
    photos: List<VaultPhoto>,
    loadBlobBase64: suspend (String) -> String?,
    onPhotoClick: (VaultPhoto) -> Unit,
    onOpenProEditor: (VaultPhoto) -> Unit,
    onTogglePhotoLock: (VaultPhoto) -> Unit,
    onDeletePhoto: (VaultPhoto) -> Unit,
    onGoToUpload: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    var filterMode by remember { mutableStateOf(0) } // 0=All, 1=DL ON, 2=DL OFF

    val visiblePhotos = remember(photos, filterMode) {
        when (filterMode) {
            1 -> photos.filter { it.allowDownload }
            2 -> photos.filter { !it.allowDownload }
            else -> photos
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SegmentedPillRow(
            options = listOf(
                "All (${photos.size})",
                "DL On (${photos.count { it.allowDownload }})",
                "DL Off (${photos.count { !it.allowDownload }})"
            ),
            selectedIndex = filterMode,
            onSelect = { filterMode = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        if (visiblePhotos.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                FloatingGlassCard(cornerRadius = 22.dp) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = studioColors.goldAccent, modifier = Modifier.size(38.dp))
                        Text(
                            text = if (photos.isEmpty()) "Your Vault Is Empty" else "No Matching Items",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Upload lossless photos or videos to control download access and edit them here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (photos.isEmpty()) {
                            MagneticActionButton(
                                text = "Upload Now",
                                icon = Icons.Rounded.CloudUpload,
                                onClick = onGoToUpload
                            )
                        }
                    }
                }
            }
        } else {
            val paired = remember(visiblePhotos) { visiblePhotos.chunked(2) }
            LazyColumn(
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(paired, key = { row -> row.joinToString("_") { it.id } }) { rowPhotos ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowPhotos.forEach { photo ->
                            FloatingGlassCard(
                                cornerRadius = 18.dp,
                                onClick = { onPhotoClick(photo) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1.05f)
                                            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                                    ) {
                                        StudioAsyncPhoto(
                                            imageSource = photo.displayPreviewSource(),
                                            contentDescription = photo.title,
                                            loadBlobBase64 = loadBlobBase64,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (photo.isVideoAsset()) {
                                            Surface(
                                                color = Color(0xBB0D1114),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                            ) {
                                                Text(
                                                    text = "VIDEO",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DiyaGold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        // Quick Pro Color Studio Icon Overlay (for photos)
                                        if (!photo.isVideoAsset()) {
                                            Surface(
                                                onClick = { onOpenProEditor(photo) },
                                                shape = CircleShape,
                                                color = Color(0xB314080B),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(6.dp)
                                                    .size(32.dp)
                                                    .testTag("admin_pro_grade_${photo.id}")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Rounded.Palette,
                                                        contentDescription = "Pro Color Studio",
                                                        tint = DiyaGold,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = photo.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Surface(
                                                onClick = { onTogglePhotoLock(photo) },
                                                shape = RoundedCornerShape(50.dp),
                                                color = if (photo.allowDownload) studioColors.liveGreenContainer else MaterialTheme.colorScheme.secondaryContainer,
                                                modifier = Modifier.testTag("toggle_lock_${photo.id}")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (photo.allowDownload) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                                        contentDescription = "Toggle download",
                                                        tint = if (photo.allowDownload) studioColors.liveGreen else MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (photo.allowDownload) "DL ON" else "DL OFF",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (photo.allowDownload) studioColors.liveGreen else MaterialTheme.colorScheme.onSecondaryContainer
                                                    )
                                                }
                                            }
                                            IconButton(
                                                onClick = { onDeletePhoto(photo) },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("admin_delete_${photo.id}")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete media",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (rowPhotos.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminInboxTab(
    initialSubTab: Int,
    photos: List<VaultPhoto>,
    clients: List<UserProfile>,
    nonAdminClients: List<UserProfile>,
    favorites: List<PhotoFavorite>,
    albumSubmissions: List<AlbumSubmission>,
    pendingUnlocks: List<UnlockRequest>,
    pendingEdits: List<EditRequest>,
    emailNotifications: List<EmailNotificationLog>,
    studioNotifications: List<StudioNotification>,
    onReviewUnlockRequest: (UnlockRequest, Boolean) -> Unit,
    onOpenProEditor: (VaultPhoto) -> Unit,
    onUploadEditForRequest: (EditRequest) -> Unit,
    onResolveEditWithoutUpload: (EditRequest) -> Unit,
    onUpdateAlbumSubmissionStatus: (AlbumSubmission, String) -> Unit,
    onSendStudioNotification: (title: String, message: String, scope: NotificationTargetScope, targetUids: List<String>, isUrgent: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteStudioNotification: (StudioNotification) -> Unit
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current
    var subTab by remember(initialSubTab) { mutableStateOf(initialSubTab) } // 0=Requests, 1=Notify, 2=Clients

    var notifScope by remember { mutableStateOf(NotificationTargetScope.ALL) }
    var notifSelectedUids by remember { mutableStateOf<Set<String>>(emptySet()) }
    var notifTitle by remember { mutableStateOf("") }
    var notifMessage by remember { mutableStateOf("") }
    var notifUrgent by remember { mutableStateOf(false) }

    val reqBadge = pendingUnlocks.size + pendingEdits.size + albumSubmissions.count { it.status == "SUBMITTED" }

    Column(modifier = Modifier.fillMaxSize()) {
        SegmentedPillRow(
            options = listOf(
                if (reqBadge > 0) "Requests ($reqBadge)" else "Requests",
                "Notify",
                "Clients (${clients.size})"
            ),
            selectedIndex = subTab,
            onSelect = { subTab = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            when (subTab) {
                0 -> {
                    // Download Access Requests
                    item(key = "inbox_downloads") {
                        FloatingGlassCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Download Access Requests (${pendingUnlocks.size})", style = MaterialTheme.typography.titleMedium)
                                if (pendingUnlocks.isEmpty()) {
                                    Text("No pending download requests.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    pendingUnlocks.forEach { req ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("${req.clientName} — ${req.photoTitle}", style = MaterialTheme.typography.titleSmall)
                                                Text(req.clientEmail.ifBlank { "Client request" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    MagneticActionButton(
                                                        text = "Enable Download",
                                                        icon = Icons.Rounded.Check,
                                                        containerColor = MaterialTheme.colorScheme.primary,
                                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                                        testTagName = "approve_unlock_${req.id}",
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                        modifier = Modifier.weight(1f),
                                                        onClick = { onReviewUnlockRequest(req, true) }
                                                    )
                                                    MagneticActionButton(
                                                        text = "Decline",
                                                        icon = Icons.Rounded.Close,
                                                        containerColor = MaterialTheme.colorScheme.errorContainer,
                                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                        shimmerEnabled = false,
                                                        testTagName = "reject_unlock_${req.id}",
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                                        modifier = Modifier.weight(0.75f),
                                                        onClick = { onReviewUnlockRequest(req, false) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Retouching Edit Requests
                    item(key = "inbox_edits") {
                        FloatingGlassCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Retouching Edit Requests (${pendingEdits.size})", style = MaterialTheme.typography.titleMedium)
                                if (pendingEdits.isEmpty()) {
                                    Text("No pending edit requests.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    pendingEdits.forEach { req ->
                                        val targetPhoto = photos.firstOrNull { it.id == req.photoId }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("${req.clientName} — ${req.photoTitle}", style = MaterialTheme.typography.titleSmall)
                                                Text("\"${req.message}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    if (targetPhoto != null && !targetPhoto.isVideoAsset()) {
                                                        MagneticActionButton(
                                                            text = "Pro Grade",
                                                            icon = Icons.Rounded.Palette,
                                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                            modifier = Modifier.weight(1f),
                                                            onClick = { onOpenProEditor(targetPhoto) }
                                                        )
                                                    }
                                                    MagneticActionButton(
                                                        text = "Upload",
                                                        icon = Icons.Rounded.CloudUpload,
                                                        containerColor = studioColors.darkChrome,
                                                        contentColor = Color.White,
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                        modifier = Modifier.weight(1f),
                                                        onClick = { onUploadEditForRequest(req) }
                                                    )
                                                    MagneticActionButton(
                                                        text = "Done",
                                                        containerColor = MaterialTheme.colorScheme.surface,
                                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                                                        shimmerEnabled = false,
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                        modifier = Modifier.weight(0.75f),
                                                        onClick = { onResolveEditWithoutUpload(req) }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Album Print Lists
                    item(key = "inbox_albums") {
                        FloatingGlassCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Print, contentDescription = null, tint = studioColors.goldAccent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Album Print Lists (${albumSubmissions.size})", style = MaterialTheme.typography.titleMedium)
                                }
                                if (albumSubmissions.isEmpty()) {
                                    Text("Submitted client album lists appear here.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    albumSubmissions.take(6).forEach { sub ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text("${sub.clientName} — ${sub.albumTitle}", style = MaterialTheme.typography.titleSmall)
                                                Text("${sub.photoCount} frames • ${sub.finishStyle}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    FilterChip(selected = sub.status == "IN_DESIGN", onClick = { onUpdateAlbumSubmissionStatus(sub, "IN_DESIGN") }, label = { Text("In Design") })
                                                    FilterChip(selected = sub.status == "READY_FOR_PRINT", onClick = { onUpdateAlbumSubmissionStatus(sub, "READY_FOR_PRINT") }, label = { Text("Ready for Print") })
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Send Live Notification Composer
                    item(key = "inbox_notify") {
                        FloatingGlassCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Push Live App Notification", style = MaterialTheme.typography.titleMedium)

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    NotificationTargetScope.entries.forEach { scope ->
                                        FilterChip(
                                            selected = notifScope == scope,
                                            onClick = {
                                                notifScope = scope
                                                if (scope == NotificationTargetScope.ALL) notifSelectedUids = emptySet()
                                                else if (scope == NotificationTargetScope.SPECIFIC && notifSelectedUids.size > 1) {
                                                    notifSelectedUids = setOf(notifSelectedUids.first())
                                                }
                                            },
                                            label = { Text(scope.label) }
                                        )
                                    }
                                }

                                if (notifScope != NotificationTargetScope.ALL) {
                                    val pool = if (nonAdminClients.isNotEmpty()) nonAdminClients else clients
                                    if (pool.isEmpty()) {
                                        Text("No clients signed in yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    } else {
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            pool.forEach { client ->
                                                val chosen = client.uid in notifSelectedUids
                                                FilterChip(
                                                    selected = chosen,
                                                    onClick = {
                                                        notifSelectedUids = if (notifScope == NotificationTargetScope.SPECIFIC) {
                                                            if (chosen) emptySet() else setOf(client.uid)
                                                        } else {
                                                            if (chosen) notifSelectedUids - client.uid else notifSelectedUids + client.uid
                                                        }
                                                    },
                                                    label = { Text(client.displayName.ifBlank { client.email.substringBefore("@") }) }
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = notifTitle,
                                    onValueChange = { notifTitle = it },
                                    label = { Text("Title") },
                                    placeholder = { Text("e.g., Your Wedding Photos Are Ready!") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("admin_notif_title_input")
                                )
                                OutlinedTextField(
                                    value = notifMessage,
                                    onValueChange = { notifMessage = it },
                                    label = { Text("Message") },
                                    minLines = 2,
                                    maxLines = 4,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("admin_notif_message_input")
                                )

                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = studioColors.goldAccent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Urgent Priority Alert", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    Switch(checked = notifUrgent, onCheckedChange = { notifUrgent = it })
                                }

                                MagneticActionButton(
                                    text = if (notifScope == NotificationTargetScope.ALL) "Send to All Users" else "Send Notification",
                                    icon = Icons.Rounded.Send,
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    testTagName = "admin_send_notification_button",
                                    modifier = Modifier.fillMaxWidth().height(50.dp),
                                    onClick = {
                                        onSendStudioNotification(
                                            notifTitle,
                                            notifMessage,
                                            notifScope,
                                            notifSelectedUids.toList(),
                                            notifUrgent
                                        ) {
                                            notifTitle = ""
                                            notifMessage = ""
                                            notifUrgent = false
                                        }
                                    }
                                )

                                if (studioNotifications.isNotEmpty()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text("Sent History (${studioNotifications.size})", style = MaterialTheme.typography.labelLarge)
                                    studioNotifications.take(6).forEach { sent ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(sent.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(sent.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                            IconButton(onClick = { onDeleteStudioNotification(sent) }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                else -> {
                    // Full Clients, Favorites & Email Logs
                    item(key = "inbox_clients") {
                        FloatingGlassCard(cornerRadius = 20.dp) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Registered Clients (${clients.size})", style = MaterialTheme.typography.titleMedium)
                                if (clients.isEmpty()) {
                                    Text("No clients signed in yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    clients.forEach { client ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                                .padding(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(9.dp)
                                                    .clip(CircleShape)
                                                    .background(if (client.online) studioColors.liveGreen else MaterialTheme.colorScheme.outline)
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(client.displayName.ifBlank { client.email }, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = buildString {
                                                        append(if (client.online) "Online" else "Offline")
                                                        if (client.locationLabel.isNotBlank()) append(" • ${client.locationLabel}")
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (client.gpsVerified && (client.lastLat != 0.0 || client.lastLng != 0.0)) {
                                                Surface(
                                                    onClick = {
                                                        LocationVerificationHelper.openGoogleMapsPin(
                                                            context, client.lastLat, client.lastLng, client.displayName
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                                        Spacer(Modifier.width(3.dp))
                                                        Text("Map", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (favorites.isNotEmpty() || emailNotifications.isNotEmpty()) {
                        item(key = "inbox_activity") {
                            FloatingGlassCard(cornerRadius = 20.dp) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (favorites.isNotEmpty()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Favorite, contentDescription = null, tint = studioColors.heartRed, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Client Favorites (${favorites.size})", style = MaterialTheme.typography.titleSmall)
                                        }
                                        favorites.take(6).forEach { fav ->
                                            Text("• ${fav.clientName} liked \"${fav.photoTitle}\"", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    if (emailNotifications.isNotEmpty()) {
                                        if (favorites.isNotEmpty()) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Automated Emails (${emailNotifications.size})", style = MaterialTheme.typography.titleSmall)
                                        }
                                        emailNotifications.take(5).forEach { log ->
                                            Text("• [${log.status}] ${log.eventType} → ${log.recipientEmail}", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SegmentedPillRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEachIndexed { idx, label ->
                val active = idx == selectedIndex
                Surface(
                    onClick = { onSelect(idx) },
                    shape = RoundedCornerShape(50.dp),
                    color = if (active) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp)
                    )
                }
            }
        }
    }
}
