package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AlbumSubmission
import com.example.data.EditRequest
import com.example.data.EmailNotificationLog
import com.example.data.PhotoFavorite
import com.example.data.PhotoVisibility
import com.example.data.StudioConfig
import com.example.data.StudioConstants
import com.example.data.UnlockRequest
import com.example.data.UserProfile
import com.example.data.VaultPhoto
import com.example.ui.components.FloatingGlassCard
import com.example.ui.components.MagneticActionButton
import com.example.ui.components.StudioAsyncPhoto
import com.example.ui.components.SubhaFrameBrandMark
import com.example.ui.components.WatermarkOverlay
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepNavyTeal
import com.example.ui.theme.LocalStudioColors
import com.example.util.LocationVerificationHelper
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminCommandScreen(
    studioConfig: StudioConfig,
    photos: List<VaultPhoto>,
    clients: List<UserProfile>,
    favorites: List<PhotoFavorite>,
    albumSubmissions: List<AlbumSubmission>,
    unlockRequests: List<UnlockRequest>,
    editRequests: List<EditRequest>,
    emailNotifications: List<EmailNotificationLog>,
    userProfile: UserProfile?,
    isDarkTheme: Boolean,
    isOnline: Boolean,
    loadBlobBase64: suspend (String) -> String?,
    onSwitchToNormalUserView: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenProfileDrawer: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onSaveWatermarkConfig: (StudioConfig) -> Unit,
    onUploadCustomWatermarkPng: (Uri) -> Unit,
    onBulkUploadMedia: (List<Uri>, String, PhotoVisibility, List<String>, Boolean, Boolean) -> Unit,
    onUploadExternalMediaLink: (title: String, url: String, isVideo: Boolean, folder: String, vis: PhotoVisibility, uids: List<String>, lock: Boolean, onDone: () -> Unit) -> Unit,
    onOpenProEditor: (VaultPhoto) -> Unit,
    onTogglePhotoLock: (VaultPhoto) -> Unit,
    onDeletePhoto: (VaultPhoto) -> Unit,
    onReviewUnlockRequest: (UnlockRequest, Boolean) -> Unit,
    onResolveEditRequest: (EditRequest, Uri?) -> Unit,
    onUpdateAlbumSubmissionStatus: (AlbumSubmission, String) -> Unit
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current

    // Watermark Editor local live draft state
    var wmX by remember(studioConfig.watermarkX) { mutableFloatStateOf(studioConfig.watermarkX.toFloat()) }
    var wmY by remember(studioConfig.watermarkY) { mutableFloatStateOf(studioConfig.watermarkY.toFloat()) }
    var wmScale by remember(studioConfig.watermarkScale) { mutableFloatStateOf(studioConfig.watermarkScale.toFloat()) }
    var wmOpacity by remember(studioConfig.watermarkOpacity) { mutableFloatStateOf(studioConfig.watermarkOpacity.toFloat()) }
    var wmProofing by remember(studioConfig.proofingMode) { mutableStateOf(studioConfig.proofingMode) }

    LaunchedEffect(studioConfig) {
        wmX = studioConfig.watermarkX.toFloat()
        wmY = studioConfig.watermarkY.toFloat()
        wmScale = studioConfig.watermarkScale.toFloat()
        wmOpacity = studioConfig.watermarkOpacity.toFloat()
        wmProofing = studioConfig.proofingMode
    }

    // Bulk Upload configuration state
    var selectedFolder by remember { mutableStateOf("Portraits") }
    var visibilityMode by remember { mutableStateOf(PhotoVisibility.PUBLIC) }
    var selectedClientUids by remember { mutableStateOf<Set<String>>(emptySet()) }
    var lockDownloadOnUpload by remember { mutableStateOf(true) }
    var proofingOnUpload by remember { mutableStateOf(true) }

    // Pending edit request target for Photo Picker re-edit upload
    var activeEditRequestForUpload by remember { mutableStateOf<EditRequest?>(null) }

    var showCloudLinkForm by remember { mutableStateOf(false) }
    var cloudTitleInput by remember { mutableStateOf("") }
    var cloudUrlInput by remember { mutableStateOf("") }
    var cloudIsVideo by remember { mutableStateOf(true) }

    val bulkMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onBulkUploadMedia(
                uris,
                selectedFolder,
                visibilityMode,
                selectedClientUids.toList(),
                lockDownloadOnUpload,
                proofingOnUpload
            )
        }
    }

    val watermarkPngPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onUploadCustomWatermarkPng(uri)
    }

    val editedVersionPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val req = activeEditRequestForUpload
        activeEditRequestForUpload = null
        if (req != null && uri != null) {
            onResolveEditRequest(req, uri)
        }
    }

    // Live Analytics Calculations
    val approvedUnlocks = remember(unlockRequests) { unlockRequests.filter { it.status == "APPROVED" } }
    val pendingUnlocks = remember(unlockRequests) { unlockRequests.filter { it.status == "PENDING" } }
    val pendingEdits = remember(editRequests) { editRequests.filter { it.status == "PENDING" } }
    val totalEarnings = remember(approvedUnlocks) { approvedUnlocks.sumOf { it.amountInr } }
    val unlockedPhotoCount = remember(photos) { photos.count { it.allowDownload } }
    val startOfDayMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todayUnlocks = remember(approvedUnlocks, startOfDayMillis) {
        approvedUnlocks.filter { (it.updatedAt?.toDate()?.time ?: 0L) >= startOfDayMillis }
    }
    val onlineClients = remember(clients) { clients.filter { it.online } }
    val nonAdminClients = remember(clients) { clients.filter { !StudioConstants.isSuperAdminEmail(it.email) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Frosted Glass Dual-Mode Admin Header
        Surface(
            color = studioColors.glassSurface,
            shadowElevation = 4.dp,
            border = BorderStroke(0.8.dp, studioColors.glassBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SubhaFrameBrandMark(compact = true)
                    Spacer(Modifier.width(8.dp))
                    // Live Network / Synced Badge
                    Surface(
                        color = if (isOnline) studioColors.liveGreenContainer else MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, (if (isOnline) studioColors.liveGreen else ChampagneGold).copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (isOnline) studioColors.liveGreen else ChampagneGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isOnline) "LIVE" else "CACHE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(
                        onClick = onOpenPortfolio,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("admin_portfolio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = "Meet SMART SUBHA Portfolio",
                            tint = ChampagneGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("admin_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle theme",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(1.5.dp, ChampagneGold, CircleShape)
                            .clickable(onClick = onOpenProfileDrawer)
                            .testTag("admin_profile_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        val avatar = userProfile?.avatarUrl.orEmpty()
                        if (avatar.isNotBlank() && avatar.startsWith("http")) {
                            AsyncImage(
                                model = avatar,
                                contentDescription = "Open Admin Profile",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Open Admin Profile",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                // Dual-Mode Switcher Pill (Admin Command <-> Normal User View)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, studioColors.glassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = studioColors.darkChrome,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_pill_admin_command")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Admin Command",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                        Surface(
                            onClick = onSwitchToNormalUserView,
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mode_pill_normal_user_view")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Normal User View",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scrollable Command Center Panels
        LazyColumn(
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .weight(1f)
                .navigationBarsPadding()
        ) {
            // 1. REVENUE & STUDIO ANALYTICS CARD
            item(key = "revenue_analytics") {
                FloatingGlassCard(cornerRadius = 20.dp, enableTilt = false) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Revenue & Earnings",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "₹${studioConfig.pricePerPhoto} / photo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Total Earnings",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "₹$totalEarnings",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Today: +${todayUnlocks.size} (₹${todayUnlocks.sumOf { it.amountInr }})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = studioColors.liveGreen
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Column {
                                        Text(
                                            text = "Unlocked",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "$unlockedPhotoCount",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "Clients",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "${clients.size}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                // Animated Studio Revenue Sparkline
                                RevenueSparklineCanvas(
                                    dataPoints = remember(approvedUnlocks, photos) {
                                        val base = listOf(15f, 28f, 22f, 44f, 38f, 65f)
                                        val latest = (approvedUnlocks.size * 12f + photos.size * 5f).coerceAtLeast(30f)
                                        base + latest
                                    },
                                    lineColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(42.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 2. LIVE CLIENTS & GPS ACTIVITY CARD
            item(key = "live_clients") {
                FloatingGlassCard(cornerRadius = 20.dp, enableTilt = false) {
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
                            Text(
                                text = "Live Clients & GPS Activity",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = studioColors.liveGreenContainer
                            ) {
                                Text(
                                    text = "${onlineClients.size} Online Now",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = studioColors.liveGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (clients.isEmpty()) {
                            Text(
                                text = "Client sessions and verified GPS locations will appear here live as clients sign in.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            clients.take(6).forEach { client ->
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
                                        Text(
                                            text = client.displayName.ifBlank { client.email },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(if (client.online) "Online Now" else "Offline")
                                                if (client.locationLabel.isNotBlank()) {
                                                    append(" • ")
                                                    append(client.locationLabel)
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (client.gpsVerified && (client.lastLat != 0.0 || client.lastLng != 0.0)) {
                                        Surface(
                                            onClick = {
                                                LocationVerificationHelper.openGoogleMapsPin(
                                                    context = context,
                                                    lat = client.lastLat,
                                                    lng = client.lastLng,
                                                    label = client.displayName.ifBlank { client.locationLabel }
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.testTag("client_map_pin_${client.uid}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationOn,
                                                    contentDescription = "Open client GPS pin in Google Maps",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(3.dp))
                                                Text(
                                                    text = "Map Pin",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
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

            // 3. INTERACTIVE WATERMARK POSITIONING & SIZING EDITOR
            item(key = "watermark_editor") {
                val previewConfig = studioConfig.copy(
                    watermarkX = wmX.toDouble(),
                    watermarkY = wmY.toDouble(),
                    watermarkScale = wmScale.toDouble(),
                    watermarkOpacity = wmOpacity.toDouble(),
                    proofingMode = wmProofing
                )
                FloatingGlassCard(cornerRadius = 20.dp, enableTilt = false) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Interactive Watermark Editor",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Drag logo anywhere on preview canvas • syncs globally",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                onClick = {
                                    watermarkPngPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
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
                                    Text("PNG", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }

                        // Live Draggable Canvas
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.45f)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.dp, studioColors.glassBorder, RoundedCornerShape(16.dp))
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
                            Image(
                                painter = painterResource(id = R.drawable.img_showcase_ceremony_1797145326996),
                                contentDescription = "Watermark preview canvas",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.25f))
                            )
                            WatermarkOverlay(
                                config = previewConfig,
                                proofingModeOverride = wmProofing
                            )
                            Surface(
                                color = Color(0xB3111827),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "X: ${(wmX * 100).roundToInt()}%  Y: ${(wmY * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Scale & Opacity Sliders
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Scale: ${(wmScale * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                                Text("Opacity: ${(wmOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Slider(
                                    value = wmScale,
                                    onValueChange = { wmScale = it },
                                    valueRange = 0.15f..0.75f,
                                    colors = SliderDefaults.colors(thumbColor = DeepNavyTeal, activeTrackColor = DeepNavyTeal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("watermark_scale_slider")
                                )
                                Slider(
                                    value = wmOpacity,
                                    onValueChange = { wmOpacity = it },
                                    valueRange = 0.10f..1.0f,
                                    colors = SliderDefaults.colors(thumbColor = DeepNavyTeal, activeTrackColor = DeepNavyTeal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("watermark_opacity_slider")
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Proofing Mode (Center + Corner)", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = if (wmProofing) "Full center logo + corner signature" else "Bottom-right studio signature only",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = wmProofing,
                                onCheckedChange = { wmProofing = it },
                                modifier = Modifier.testTag("watermark_proofing_switch")
                            )
                        }

                        MagneticActionButton(
                            text = "Save Watermark Globally",
                            containerColor = studioColors.darkChrome,
                            contentColor = Color.White,
                            testTagName = "save_watermark_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSaveWatermarkConfig(previewConfig) }
                        )
                    }
                }
            }

            // 4. UPLOAD & GRANULAR VISIBILITY CONTROLS CARD
            item(key = "upload_visibility") {
                FloatingGlassCard(cornerRadius = 20.dp, enableTilt = false) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Upload & Visibility Controls",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Bulk Lossless Photo & Video Upload Buttons
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                onClick = {
                                    bulkMediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("bulk_uploader_button")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(vertical = 15.dp, horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudUpload,
                                        contentDescription = "Bulk Upload Lossless Photos",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = "Lossless Photos",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Zero-loss + EXIF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Surface(
                                onClick = {
                                    bulkMediaPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("bulk_video_uploader_button")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(vertical = 15.dp, horizontal = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Videocam,
                                        contentDescription = "Upload Lossless Client Videos",
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = "Lossless Videos",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Original quality",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Unlimited 4K / RAW Cloud Master URL Linker
                        Surface(
                            onClick = { showCloudLinkForm = !showCloudLinkForm },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("toggle_cloud_url_button")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (showCloudLinkForm) "Hide Unlimited 4K / RAW Master URL Form" else "Deliver Unlimited-Size 4K Video / RAW via HTTPS URL",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (showCloudLinkForm) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = cloudTitleInput,
                                    onValueChange = { cloudTitleInput = it },
                                    label = { Text("Master Title (e.g., Wedding 4K Cinema Highlight)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = cloudUrlInput,
                                    onValueChange = { cloudUrlInput = it },
                                    label = { Text("Direct HTTPS Video / RAW Photo Link") },
                                    placeholder = { Text("https://...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = cloudIsVideo, onClick = { cloudIsVideo = true }, label = { Text("4K Video") })
                                    FilterChip(selected = !cloudIsVideo, onClick = { cloudIsVideo = false }, label = { Text("RAW Photo") })
                                }
                                MagneticActionButton(
                                    text = "Deliver Unlimited Master to Vault",
                                    icon = Icons.Rounded.CloudUpload,
                                    containerColor = DeepNavyTeal,
                                    contentColor = Color.White,
                                    testTagName = "submit_cloud_url_button",
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = {
                                        onUploadExternalMediaLink(
                                            cloudTitleInput,
                                            cloudUrlInput,
                                            cloudIsVideo,
                                            selectedFolder,
                                            visibilityMode,
                                            selectedClientUids.toList(),
                                            lockDownloadOnUpload
                                        ) {
                                            cloudTitleInput = ""
                                            cloudUrlInput = ""
                                            showCloudLinkForm = false
                                        }
                                    }
                                )
                            }
                        }

                        // Target Smart Folder
                        Text("Target Folder", style = MaterialTheme.typography.labelLarge)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudioConstants.FOLDERS.forEach { folder ->
                                FilterChip(
                                    selected = selectedFolder == folder,
                                    onClick = { selectedFolder = folder },
                                    label = { Text(folder) }
                                )
                            }
                        }

                        // Visibility Options
                        Text("Visibility Assignment", style = MaterialTheme.typography.labelLarge)
                        PhotoVisibility.entries.forEach { vis ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        visibilityMode = vis
                                        if (vis == PhotoVisibility.SINGLE_CLIENT && selectedClientUids.size > 1) {
                                            selectedClientUids = setOf(selectedClientUids.first())
                                        }
                                    }
                            ) {
                                RadioButton(
                                    selected = visibilityMode == vis,
                                    onClick = { visibilityMode = vis }
                                )
                                Text(
                                    text = vis.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // Client selector chips when Single or Multi-Client is chosen
                        if (visibilityMode != PhotoVisibility.PUBLIC) {
                            if (nonAdminClients.isEmpty()) {
                                Text(
                                    text = "No client accounts registered yet. Switch to Public Showcase or have a client sign in first.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    nonAdminClients.forEach { client ->
                                        val checked = client.uid in selectedClientUids
                                        FilterChip(
                                            selected = checked,
                                            onClick = {
                                                selectedClientUids = if (visibilityMode == PhotoVisibility.SINGLE_CLIENT) {
                                                    setOf(client.uid)
                                                } else {
                                                    if (checked) selectedClientUids - client.uid else selectedClientUids + client.uid
                                                }
                                            },
                                            label = { Text(client.displayName.ifBlank { client.email.substringBefore("@") }) }
                                        )
                                    }
                                }
                            }
                        }

                        // Lock Download + Proofing checkboxes
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = lockDownloadOnUpload,
                                onCheckedChange = { lockDownloadOnUpload = it }
                            )
                            Text(
                                text = "Lock Download (Require ₹${studioConfig.pricePerPhoto} Pay)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = proofingOnUpload,
                                onCheckedChange = { proofingOnUpload = it }
                            )
                            Text(
                                text = "Proofing Mode Watermark (Center + Corner)",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            // 5. APPROVAL QUEUE (PENDING UNLOCKS + PENDING EDITS)
            item(key = "approval_queue") {
                FloatingGlassCard(cornerRadius = 20.dp, enableTilt = false) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Approval Queue",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = "Pending Unlock Requests (${pendingUnlocks.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (pendingUnlocks.isEmpty()) {
                            Text(
                                text = "All Razorpay unlock requests are caught up.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            pendingUnlocks.forEach { req ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${req.clientName} — ${req.photoTitle}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "₹${req.amountInr} Paid via Razorpay • TXN: ${req.transactionId}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            MagneticActionButton(
                                                text = "Approve",
                                                icon = Icons.Rounded.Check,
                                                containerColor = DeepNavyTeal,
                                                contentColor = Color.White,
                                                testTagName = "approve_unlock_${req.id}",
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                modifier = Modifier.weight(1f),
                                                onClick = { onReviewUnlockRequest(req, true) }
                                            )
                                            MagneticActionButton(
                                                text = "Reject",
                                                icon = Icons.Rounded.Close,
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                shimmerEnabled = false,
                                                testTagName = "reject_unlock_${req.id}",
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                                modifier = Modifier.weight(1f),
                                                onClick = { onReviewUnlockRequest(req, false) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = studioColors.glassBorder)

                        Text(
                            text = "Pending Edit Requests (${pendingEdits.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = ChampagneGold
                        )
                        if (pendingEdits.isEmpty()) {
                            Text(
                                text = "No pending retouching requests right now.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            pendingEdits.forEach { req ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = "${req.clientName} — ${req.photoTitle}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "\"${req.message}\"",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        val targetPhoto = photos.firstOrNull { it.id == req.photoId }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (targetPhoto != null && !targetPhoto.isVideoAsset()) {
                                                MagneticActionButton(
                                                    text = "Pro Grade",
                                                    icon = Icons.Rounded.Palette,
                                                    containerColor = DeepNavyTeal,
                                                    contentColor = Color.White,
                                                    testTagName = "grade_edit_${req.id}",
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                    modifier = Modifier.weight(1.1f),
                                                    onClick = { onOpenProEditor(targetPhoto) }
                                                )
                                            }
                                            MagneticActionButton(
                                                text = "Upload",
                                                icon = Icons.Rounded.CloudUpload,
                                                containerColor = studioColors.darkChrome,
                                                contentColor = Color.White,
                                                testTagName = "upload_edited_${req.id}",
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier.weight(1f),
                                                onClick = {
                                                    activeEditRequestForUpload = req
                                                    editedVersionPicker.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }
                                            )
                                            MagneticActionButton(
                                                text = "Resolve",
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                contentColor = MaterialTheme.colorScheme.onSurface,
                                                borderColor = studioColors.glassBorder,
                                                shimmerEnabled = false,
                                                testTagName = "resolve_edit_${req.id}",
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                modifier = Modifier.weight(0.85f),
                                                onClick = { onResolveEditRequest(req, null) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. PER-IMAGE LOCK MANAGER & SELECTED FOR ALBUM
            item(key = "vault_manager") {
                FloatingGlassCard(cornerRadius = 20.dp, enableTilt = false) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Vault Per-Image Lock Control (${photos.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            photos.forEach { photo ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, studioColors.glassBorder),
                                    modifier = Modifier.width(156.dp)
                                ) {
                                    Column(modifier = Modifier.padding(8.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(104.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        ) {
                                            StudioAsyncPhoto(
                                                imageSource = photo.displayPreviewSource(),
                                                contentDescription = photo.title,
                                                loadBlobBase64 = loadBlobBase64,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            if (photo.isVideoAsset()) {
                                                Surface(
                                                    color = Color(0xCC0D1114),
                                                    shape = RoundedCornerShape(6.dp),
                                                    modifier = Modifier
                                                        .align(Alignment.TopStart)
                                                        .padding(5.dp)
                                                ) {
                                                    Text(
                                                        text = "VIDEO",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = ChampagneGold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = photo.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        if (!photo.isVideoAsset()) {
                                            Surface(
                                                onClick = { onOpenProEditor(photo) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = Color(0xFF0D1114),
                                                border = BorderStroke(0.8.dp, ChampagneGold.copy(alpha = 0.6f)),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("admin_pro_grade_${photo.id}")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.Center,
                                                    modifier = Modifier.padding(vertical = 5.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Pro Color Studio", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                                }
                                            }
                                            Spacer(Modifier.height(6.dp))
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Surface(
                                                onClick = { onTogglePhotoLock(photo) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (photo.allowDownload) studioColors.liveGreenContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                                modifier = Modifier.testTag("toggle_lock_${photo.id}")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (photo.allowDownload) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                                                        contentDescription = "Toggle download lock",
                                                        tint = if (photo.allowDownload) studioColors.liveGreen else ChampagneGold,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (photo.allowDownload) "Unlocked" else "₹${photo.priceInr} Lock",
                                                        style = MaterialTheme.typography.labelSmall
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
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Permanently delete media & data",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = studioColors.glassBorder)

                        // ALBUM PRINT SUBMISSIONS QUEUE
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Print, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Album Print Submissions (${albumSubmissions.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        if (albumSubmissions.isEmpty()) {
                            Text(
                                text = "Client Mood Board submissions for wedding & event printing appear here live.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            albumSubmissions.take(6).forEach { sub ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text("${sub.clientName} — ${sub.albumTitle}", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${sub.photoCount} frames • ${sub.finishStyle} • Status: ${sub.status.replace("_", " ")}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (sub.notes.isNotBlank()) {
                                            Text("\"${sub.notes}\"", style = MaterialTheme.typography.bodySmall)
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            FilterChip(
                                                selected = sub.status == "IN_DESIGN",
                                                onClick = { onUpdateAlbumSubmissionStatus(sub, "IN_DESIGN") },
                                                label = { Text("In Design") }
                                            )
                                            FilterChip(
                                                selected = sub.status == "READY_FOR_PRINT",
                                                onClick = { onUpdateAlbumSubmissionStatus(sub, "READY_FOR_PRINT") },
                                                label = { Text("Ready for Print") }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = studioColors.glassBorder)

                        // AUTOMATED SENDGRID EMAIL DELIVERY LOG
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Email, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Automated SendGrid Emails (${emailNotifications.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        if (emailNotifications.isEmpty()) {
                            Text(
                                text = "Firebase Cloud Functions automatically dispatch branded HTML SendGrid emails when new photos upload or edit requests resolve.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            emailNotifications.take(5).forEach { log ->
                                Text(
                                    text = "• [${log.status}] ${log.eventType} → ${log.recipientEmail}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        HorizontalDivider(color = studioColors.glassBorder)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = studioColors.heartRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Selected for Album (${favorites.size})",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        if (favorites.isEmpty()) {
                            Text(
                                text = "Client heart selections will sync here live for album printing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            favorites.take(8).forEach { fav ->
                                Text(
                                    text = "• ${fav.clientName} selected \"${fav.photoTitle}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RevenueSparklineCanvas(
    dataPoints: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (dataPoints.size < 2) return@Canvas
        val maxVal = (dataPoints.maxOrNull() ?: 1f).coerceAtLeast(1f)
        val minVal = (dataPoints.minOrNull() ?: 0f)
        val range = (maxVal - minVal).coerceAtLeast(1f)
        val stepX = size.width / (dataPoints.size - 1)

        val linePath = Path()
        val fillPath = Path()
        dataPoints.forEachIndexed { idx, value ->
            val x = idx * stepX
            val normalizedY = (value - minVal) / range
            val y = size.height - (normalizedY * (size.height * 0.78f)) - (size.height * 0.1f)
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                val prevX = (idx - 1) * stepX
                val ctrlX = (prevX + x) / 2f
                linePath.cubicTo(ctrlX, y, ctrlX, y, x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
