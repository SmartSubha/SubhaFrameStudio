package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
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
import com.example.data.UserProfile
import com.example.data.VaultPhoto
import com.example.ui.components.SharodiyaLotusWatermarkCanvas
import com.example.ui.components.StudioLuxuryBackdrop
import com.example.ui.components.SubhaFrameBrandMark
import com.example.ui.theme.DiyaGold
import com.example.ui.theme.LocalStudioColors

private data class PendingBulkUploadConfig(
    val folder: String,
    val visibility: PhotoVisibility,
    val assignedUids: List<String>,
    val lockDownload: Boolean,
    val proofingMode: Boolean
)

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
    studioNotifications: List<StudioNotification>,
    userProfile: UserProfile?,
    isDarkTheme: Boolean,
    isOnline: Boolean,
    loadBlobBase64: suspend (String) -> String?,
    onSwitchToNormalUserView: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenProfileDrawer: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onPhotoClick: (VaultPhoto) -> Unit,
    onSaveWatermarkConfig: (StudioConfig) -> Unit,
    onUploadCustomWatermarkPng: (Uri) -> Unit,
    onBulkUploadMedia: (List<Uri>, String, PhotoVisibility, List<String>, Boolean, Boolean) -> Unit,
    onUploadExternalMediaLink: (title: String, url: String, isVideo: Boolean, folder: String, vis: PhotoVisibility, uids: List<String>, lock: Boolean, onDone: () -> Unit) -> Unit,
    onOpenProEditor: (VaultPhoto) -> Unit,
    onTogglePhotoLock: (VaultPhoto) -> Unit,
    onDeletePhoto: (VaultPhoto) -> Unit,
    onReviewUnlockRequest: (UnlockRequest, Boolean) -> Unit,
    onResolveEditRequest: (EditRequest, Uri?) -> Unit,
    onUpdateAlbumSubmissionStatus: (AlbumSubmission, String) -> Unit,
    onSendStudioNotification: (title: String, message: String, scope: NotificationTargetScope, targetUids: List<String>, isUrgent: Boolean, onDone: () -> Unit) -> Unit,
    onDeleteStudioNotification: (StudioNotification) -> Unit
) {
    val studioColors = LocalStudioColors.current
    var currentTab by remember { mutableStateOf(AdminTab.HOME) }
    var inboxInitialSubTab by remember { mutableIntStateOf(0) }
    var pendingUploadConfig by remember { mutableStateOf<PendingBulkUploadConfig?>(null) }
    var activeEditRequestForUpload by remember { mutableStateOf<EditRequest?>(null) }

    // Step back to Home tab cleanly before parent BackHandler triggers
    BackHandler(enabled = currentTab != AdminTab.HOME) {
        currentTab = AdminTab.HOME
    }

    val bulkMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        val cfg = pendingUploadConfig
        pendingUploadConfig = null
        if (uris.isNotEmpty() && cfg != null) {
            onBulkUploadMedia(
                uris,
                cfg.folder,
                cfg.visibility,
                cfg.assignedUids,
                cfg.lockDownload,
                cfg.proofingMode
            )
            currentTab = AdminTab.VAULT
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

    val pendingUnlocks = remember(unlockRequests) { unlockRequests.filter { it.status == "PENDING" } }
    val pendingEdits = remember(editRequests) { editRequests.filter { it.status == "PENDING" } }
    val pendingAlbumsCount = remember(albumSubmissions) { albumSubmissions.count { it.status == "SUBMITTED" } }
    val nonAdminClients = remember(clients) { clients.filter { !StudioConstants.isSuperAdminEmail(it.email) } }
    val totalPendingBadge = pendingUnlocks.size + pendingEdits.size + pendingAlbumsCount

    StudioLuxuryBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            // Crisp Single-Row Royal Maroon Admin Header (Compact, Zero Clutter!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(studioColors.heroStart, studioColors.heroMid)
                        )
                    )
            ) {
                SharodiyaLotusWatermarkCanvas(
                    tint = DiyaGold,
                    alpha = 0.11f,
                    modifier = Modifier.matchParentSize()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    SubhaFrameBrandMark(compact = true, forceLightInk = true)
                    Spacer(Modifier.weight(1f))

                    // Compact 1-Tap Switch to Client Gallery
                    Surface(
                        onClick = onSwitchToNormalUserView,
                        shape = RoundedCornerShape(50.dp),
                        color = Color(0x45120306),
                        border = BorderStroke(1.dp, DiyaGold.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("mode_pill_normal_user_view")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = "Switch to Client View",
                                tint = DiyaGold,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Client",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFF8EC)
                            )
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    IconButton(
                        onClick = onOpenPortfolio,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("admin_portfolio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = "Meet SMART SUBHA Portfolio",
                            tint = DiyaGold,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("admin_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Switch Theme",
                            tint = Color(0xFFFFF8EC),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Spacer(Modifier.width(4.dp))

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x33FFFFFF))
                            .border(1.4.dp, DiyaGold, CircleShape)
                            .clickable(onClick = onOpenProfileDrawer)
                            .testTag("admin_profile_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        val avatar = userProfile?.avatarUrl.orEmpty()
                        if (avatar.isNotBlank() && avatar.startsWith("http")) {
                            AsyncImage(
                                model = avatar,
                                contentDescription = "Admin Profile & Settings",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AccountCircle,
                                contentDescription = "Admin Profile & Settings",
                                tint = DiyaGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Focused Active Tab Content
            Box(modifier = Modifier.weight(1f)) {
                when (currentTab) {
                    AdminTab.HOME -> {
                        AdminHomeTab(
                            photos = photos,
                            clients = clients,
                            pendingUnlocks = pendingUnlocks,
                            pendingEdits = pendingEdits,
                            pendingAlbumsCount = pendingAlbumsCount,
                            onNavigateTab = { tab ->
                                if (tab == AdminTab.INBOX) inboxInitialSubTab = 0
                                currentTab = tab
                            },
                            onOpenNotifyInbox = {
                                inboxInitialSubTab = 1
                                currentTab = AdminTab.INBOX
                            },
                            onSwitchToClientView = onSwitchToNormalUserView,
                            onReviewUnlockRequest = onReviewUnlockRequest
                        )
                    }

                    AdminTab.UPLOAD -> {
                        AdminUploadAndWatermarkTab(
                            studioConfig = studioConfig,
                            photos = photos,
                            nonAdminClients = nonAdminClients,
                            loadBlobBase64 = loadBlobBase64,
                            onLaunchPhotoPicker = { folder, vis, uids, lock, proof ->
                                pendingUploadConfig = PendingBulkUploadConfig(folder, vis, uids, lock, proof)
                                bulkMediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onLaunchVideoPicker = { folder, vis, uids, lock, proof ->
                                pendingUploadConfig = PendingBulkUploadConfig(folder, vis, uids, lock, proof)
                                bulkMediaPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            onUploadExternalMediaLink = onUploadExternalMediaLink,
                            onSaveWatermarkConfig = onSaveWatermarkConfig,
                            onLaunchWatermarkPngPicker = {
                                watermarkPngPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                    }

                    AdminTab.VAULT -> {
                        AdminVaultManagerTab(
                            photos = photos,
                            loadBlobBase64 = loadBlobBase64,
                            onPhotoClick = onPhotoClick,
                            onOpenProEditor = onOpenProEditor,
                            onTogglePhotoLock = onTogglePhotoLock,
                            onDeletePhoto = onDeletePhoto,
                            onGoToUpload = { currentTab = AdminTab.UPLOAD }
                        )
                    }

                    AdminTab.INBOX -> {
                        AdminInboxTab(
                            initialSubTab = inboxInitialSubTab,
                            photos = photos,
                            clients = clients,
                            nonAdminClients = nonAdminClients,
                            favorites = favorites,
                            albumSubmissions = albumSubmissions,
                            pendingUnlocks = pendingUnlocks,
                            pendingEdits = pendingEdits,
                            emailNotifications = emailNotifications,
                            studioNotifications = studioNotifications,
                            onReviewUnlockRequest = onReviewUnlockRequest,
                            onOpenProEditor = onOpenProEditor,
                            onUploadEditForRequest = { req ->
                                activeEditRequestForUpload = req
                                editedVersionPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onResolveEditWithoutUpload = { req -> onResolveEditRequest(req, null) },
                            onUpdateAlbumSubmissionStatus = onUpdateAlbumSubmissionStatus,
                            onSendStudioNotification = onSendStudioNotification,
                            onDeleteStudioNotification = onDeleteStudioNotification
                        )
                    }
                }
            }
        }

        // Clean 4-Tab Floating Sharodiya Admin Bottom Navigation Bar
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = studioColors.darkChrome,
            border = BorderStroke(1.dp, DiyaGold.copy(alpha = 0.45f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .fillMaxWidth()
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                AdminNavPill(
                    label = "Home",
                    icon = Icons.Rounded.Home,
                    selected = currentTab == AdminTab.HOME,
                    testTagName = "admin_tab_home",
                    modifier = Modifier.weight(1f),
                    onClick = { currentTab = AdminTab.HOME }
                )
                AdminNavPill(
                    label = "Upload",
                    icon = Icons.Rounded.CloudUpload,
                    selected = currentTab == AdminTab.UPLOAD,
                    testTagName = "admin_tab_upload",
                    modifier = Modifier.weight(1f),
                    onClick = { currentTab = AdminTab.UPLOAD }
                )
                AdminNavPill(
                    label = "Vault",
                    icon = Icons.Rounded.PhotoLibrary,
                    selected = currentTab == AdminTab.VAULT,
                    testTagName = "admin_tab_vault",
                    modifier = Modifier.weight(1f),
                    onClick = { currentTab = AdminTab.VAULT }
                )
                AdminNavPill(
                    label = "Inbox",
                    icon = Icons.Rounded.Inbox,
                    selected = currentTab == AdminTab.INBOX,
                    badgeCount = totalPendingBadge,
                    testTagName = "admin_tab_inbox",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        inboxInitialSubTab = 0
                        currentTab = AdminTab.INBOX
                    }
                )
            }
        }
    }
}

@Composable
private fun AdminNavPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTagName: String,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val pillBg by animateColorAsState(
        targetValue = if (selected) DiyaGold else Color.Transparent,
        animationSpec = tween(200),
        label = "admin_nav_bg"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) Color(0xFF28070C) else Color(0xFFF6E7D3),
        animationSpec = tween(200),
        label = "admin_nav_fg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = pillBg,
        modifier = modifier
            .height(48.dp)
            .testTag(testTagName)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = contentTint,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = contentTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (badgeCount > 0 && !selected) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFFE11D48),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 10.dp)
                        .size(15.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = if (badgeCount > 9) "9+" else "$badgeCount",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
