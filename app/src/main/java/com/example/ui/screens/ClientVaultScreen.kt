package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AlbumSubmission
import com.example.data.PhotoFavorite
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
import kotlinx.coroutines.delay

@Composable
fun ClientVaultScreen(
    photos: List<VaultPhoto>,
    favorites: List<PhotoFavorite>,
    albumSubmissions: List<AlbumSubmission>,
    unlockRequests: List<UnlockRequest>,
    studioConfig: StudioConfig,
    userProfile: UserProfile?,
    currentUserId: String,
    isSuperAdmin: Boolean,
    isDarkTheme: Boolean,
    soundEnabled: Boolean,
    isOnline: Boolean,
    selectedFolderTab: String,
    loadBlobBase64: suspend (String) -> String?,
    onSelectFolderTab: (String) -> Unit,
    onSwitchToAdminCommand: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenProfileDrawer: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onPhotoClick: (VaultPhoto) -> Unit,
    onToggleFavorite: (VaultPhoto) -> Unit,
    onRequestUnlock: (VaultPhoto) -> Unit,
    onRequestEdit: (VaultPhoto) -> Unit,
    onDownloadOriginal: (VaultPhoto) -> Unit,
    onDownloadZip: (List<VaultPhoto>) -> Unit,
    onStartSlideshow: (List<VaultPhoto>) -> Unit,
    onExportAlbumPdf: (albumTitle: String, finishStyle: String, notes: String, selected: List<VaultPhoto>) -> Unit,
    onSubmitAlbumToAdmin: (albumTitle: String, finishStyle: String, notes: String, selected: List<VaultPhoto>, onDone: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current

    val myFavPhotoIds = remember(favorites, currentUserId) {
        favorites.filter { it.userId == currentUserId }.map { it.photoId }.toSet()
    }
    val myFavoritedPhotos = remember(photos, myFavPhotoIds) {
        photos.filter { it.id in myFavPhotoIds }
    }
    val pendingUnlockPhotoIds = remember(unlockRequests, currentUserId) {
        unlockRequests.filter { it.userId == currentUserId && it.status == "PENDING" }
            .map { it.photoId }.toSet()
    }

    val filteredPhotos = remember(photos, selectedFolderTab, myFavPhotoIds) {
        when (selectedFolderTab) {
            "All Photos" -> photos
            "Videos" -> photos.filter { it.isVideoAsset() || it.folder == "Videos" }
            "Album & Mood Board" -> photos.filter { it.id in myFavPhotoIds }
            else -> photos.filter { it.folder == selectedFolderTab }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Frosted Floating Glass Header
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
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SubhaFrameBrandMark(compact = true)
                        Spacer(Modifier.weight(1f))

                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("sound_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                                contentDescription = if (soundEnabled) "Mute chimes" else "Enable chimes",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = "Toggle light or dark theme",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        // Profile Avatar Trigger
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), CircleShape)
                                .clickable(onClick = onOpenProfileDrawer)
                                .testTag("profile_drawer_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            val avatar = userProfile?.avatarUrl.orEmpty()
                            if (avatar.isNotBlank() && avatar.startsWith("http")) {
                                AsyncImage(
                                    model = avatar,
                                    contentDescription = "Open Profile Drawer",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "Open Profile Drawer",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    // Meet SMART SUBHA Portfolio Chip + Live Network Status Strip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            onClick = onOpenPortfolio,
                            shape = RoundedCornerShape(50.dp),
                            color = Color(0xFF0D1114),
                            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.7f)),
                            modifier = Modifier.testTag("meet_smart_subha_chip")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Meet SMART SUBHA",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = if (isOnline) studioColors.liveGreenContainer else MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(
                                0.8.dp,
                                if (isOnline) studioColors.liveGreen.copy(alpha = 0.4f) else ChampagneGold.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isOnline) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = if (isOnline) studioColors.liveGreen else ChampagneGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isOnline) "Live Network" else "Cached Mode",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (!isSuperAdmin && !userProfile?.locationLabel.isNullOrBlank()) {
                            Spacer(Modifier.weight(1f))
                            Icon(
                                imageVector = Icons.Rounded.GpsFixed,
                                contentDescription = "GPS Verified",
                                tint = studioColors.liveGreen,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // Admin Bypass Pill
                    if (isSuperAdmin) {
                        Surface(
                            onClick = onSwitchToAdminCommand,
                            shape = RoundedCornerShape(50.dp),
                            color = studioColors.liveGreenContainer,
                            border = BorderStroke(1.dp, studioColors.liveGreen.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_mode_switcher_pill")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(studioColors.liveGreen)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Normal User View (Admin Bypass Active)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Switch to Admin Command",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Smart Folder Tabs (including Videos + Album & Mood Board)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioConstants.GALLERY_TABS.forEach { tab ->
                            val isSelected = selectedFolderTab == tab
                            val label = if (tab == "Album & Mood Board") {
                                "Album & Mood Board (${myFavPhotoIds.size})"
                            } else tab
                            val bg by animateColorAsState(
                                targetValue = if (isSelected) studioColors.darkChrome else MaterialTheme.colorScheme.surface,
                                animationSpec = tween(200),
                                label = "tab_bg"
                            )
                            val fg by animateColorAsState(
                                targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                animationSpec = tween(200),
                                label = "tab_fg"
                            )
                            Surface(
                                onClick = { onSelectFolderTab(tab) },
                                shape = RoundedCornerShape(50.dp),
                                color = bg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) bg else studioColors.glassBorder
                                ),
                                modifier = Modifier.testTag("folder_tab_${tab.lowercase().replace(" ", "_")}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    if (tab == "Videos") {
                                        Icon(
                                            imageVector = Icons.Rounded.Videocam,
                                            contentDescription = null,
                                            tint = if (isSelected) ChampagneGold else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = fg
                                    )
                                    if (tab == "Album & Mood Board") {
                                        Spacer(Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.Favorite,
                                            contentDescription = null,
                                            tint = studioColors.heartRed,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Main Content: Dedicated Album & Mood Board Tab OR Staggered Masonry Editorial Gallery
            BoxWithConstraints(modifier = Modifier.weight(1f)) {
                if (selectedFolderTab == "Album & Mood Board") {
                    AlbumMoodBoardSection(
                        favoritedPhotos = myFavoritedPhotos,
                        submissions = albumSubmissions.filter { it.userId == currentUserId || isSuperAdmin },
                        clientName = userProfile?.displayName?.ifBlank { "Client" } ?: "Client",
                        loadBlobBase64 = loadBlobBase64,
                        onPhotoClick = onPhotoClick,
                        onRemoveFavorite = onToggleFavorite,
                        onExportPdf = { title, finish, notes ->
                            onExportAlbumPdf(title, finish, notes, myFavoritedPhotos)
                        },
                        onSubmitToAdmin = { title, finish, notes, onDone ->
                            onSubmitAlbumToAdmin(title, finish, notes, myFavoritedPhotos, onDone)
                        }
                    )
                } else {
                    val columns = when {
                        maxWidth >= 840.dp -> 3
                        else -> 2
                    }
                    if (filteredPhotos.isEmpty()) {
                        EmptyVaultState(
                            tabName = selectedFolderTab,
                            isAdmin = isSuperAdmin,
                            onOpenAdmin = onSwitchToAdminCommand
                        )
                    } else {
                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(columns),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                end = 12.dp,
                                top = 12.dp,
                                bottom = 138.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalItemSpacing = 12.dp,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(
                                items = filteredPhotos,
                                key = { _, item -> item.id }
                            ) { index, photo ->
                                VaultPhotoMasonryCard(
                                    photo = photo,
                                    index = index,
                                    studioConfig = studioConfig,
                                    isFavorited = photo.id in myFavPhotoIds,
                                    hasPendingUnlock = photo.id in pendingUnlockPhotoIds,
                                    isSuperAdminBypass = isSuperAdmin,
                                    loadBlobBase64 = loadBlobBase64,
                                    onCardClick = { onPhotoClick(photo) },
                                    onToggleFavorite = { onToggleFavorite(photo) },
                                    onRequestUnlock = { onRequestUnlock(photo) },
                                    onRequestEdit = { onRequestEdit(photo) },
                                    onDownloadOriginal = { onDownloadOriginal(photo) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Frosted Glass Bottom Dock
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = studioColors.glassSurface,
            border = BorderStroke(1.dp, studioColors.glassBorder),
            shadowElevation = 14.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MagneticActionButton(
                        text = "Slideshow",
                        icon = Icons.Rounded.PlayArrow,
                        testTagName = "dock_slideshow_button",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shimmerEnabled = false,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f),
                        onClick = { onStartSlideshow(filteredPhotos) }
                    )
                    MagneticActionButton(
                        text = "ZIP Lossless",
                        icon = Icons.Rounded.FolderZip,
                        testTagName = "dock_zip_button",
                        containerColor = DeepNavyTeal,
                        contentColor = Color.White,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1.2f),
                        onClick = { onDownloadZip(filteredPhotos) }
                    )
                    MagneticActionButton(
                        text = "WhatsApp",
                        icon = Icons.Rounded.Chat,
                        testTagName = "dock_whatsapp_button",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shimmerEnabled = false,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.weight(0.95f),
                        onClick = {
                            val waUrl = studioConfig.whatsappUrl.ifBlank { StudioConstants.DEFAULT_WHATSAPP_URL }
                            LocationVerificationHelper.openExternalUrl(context, waUrl)
                        }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Protected Content • ${StudioConstants.BRAND_TRADEMARK}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun VaultPhotoMasonryCard(
    photo: VaultPhoto,
    index: Int,
    studioConfig: StudioConfig,
    isFavorited: Boolean,
    hasPendingUnlock: Boolean,
    isSuperAdminBypass: Boolean,
    loadBlobBase64: suspend (String) -> String?,
    onCardClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRequestUnlock: () -> Unit,
    onRequestEdit: () -> Unit,
    onDownloadOriginal: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    var revealed by remember(photo.id) { mutableStateOf(false) }
    var showExifExpanded by remember(photo.id) { mutableStateOf(false) }

    LaunchedEffect(photo.id) {
        delay((index % 6) * 45L)
        revealed = true
    }

    val heartScale by animateFloatAsState(
        targetValue = if (isFavorited) 1.18f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "heart_scale"
    )

    val aspectRatio = remember(photo.widthPx, photo.heightPx, index) {
        if (photo.widthPx > 0 && photo.heightPx > 0) {
            (photo.widthPx.toFloat() / photo.heightPx.toFloat()).coerceIn(0.68f, 1.45f)
        } else {
            if (index % 3 == 0) 0.76f else if (index % 3 == 1) 0.92f else 1.12f
        }
    }
    val unlockPrice = if (photo.priceInr > 0) photo.priceInr else studioConfig.pricePerPhoto

    AnimatedVisibility(
        visible = revealed,
        enter = fadeIn(tween(280)) + slideInVertically(initialOffsetY = { 36 })
    ) {
        FloatingGlassCard(
            cornerRadius = 18.dp,
            enableTilt = true,
            onClick = onCardClick,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("photo_card_${photo.id}")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspectRatio)
                        .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                ) {
                    StudioAsyncPhoto(
                        imageSource = photo.displayPreviewSource(),
                        contentDescription = photo.title,
                        loadBlobBase64 = loadBlobBase64,
                        modifier = Modifier.fillMaxSize()
                    )

                    WatermarkOverlay(
                        config = studioConfig,
                        proofingModeOverride = photo.proofingMode && !photo.isVideoAsset()
                    )

                    // Video Play Emblem + Duration Pill
                    if (photo.isVideoAsset()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleFilled,
                                contentDescription = "Play lossless video",
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(48.dp)
                            )
                        }
                        Surface(
                            color = Color(0xCC0D1114),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = ChampagneGold,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = photo.videoDurationLabel.ifBlank { "VIDEO" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    } else if (photo.hasEditedVersion) {
                        Surface(
                            color = Color(0xCC111827),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Compare,
                                    contentDescription = null,
                                    tint = studioColors.goldAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Before / After",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Top-right Animated Favorite Heart
                    Surface(
                        onClick = onToggleFavorite,
                        shape = CircleShape,
                        color = Color(0xA6111827),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(36.dp)
                            .testTag("favorite_button_${photo.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isFavorited) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (isFavorited) "Remove from album" else "Add to album",
                                tint = if (isFavorited) studioColors.heartRed else Color.White,
                                modifier = Modifier
                                    .size(19.dp)
                                    .scale(heartScale)
                            )
                        }
                    }

                    if (!photo.allowDownload) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color(0x66111827))
                                    )
                                )
                        )
                    }
                }

                // Editorial Metadata & Action Footer
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = photo.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            onClick = { showExifExpanded = !showExifExpanded },
                            shape = CircleShape,
                            color = if (showExifExpanded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("exif_info_button_${photo.id}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "EXIF Specs",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = showExifExpanded) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = if (photo.isVideoAsset()) "Lossless Video Specs" else "EXIF Info",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${photo.exifCamera} • ${photo.exifLens}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${photo.exifAperture} • ${photo.exifShutter} • ${photo.fileSizeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (!photo.isVideoAsset()) {
                        Surface(
                            onClick = onRequestEdit,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("need_edit_button_${photo.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "Need Edit",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (!photo.allowDownload) {
                        MagneticActionButton(
                            text = if (hasPendingUnlock) "Pending Approval (₹$unlockPrice)" else "Pay ₹$unlockPrice to Smart Subha To Download This",
                            icon = Icons.Rounded.Lock,
                            testTagName = "pay_unlock_button_${photo.id}",
                            containerColor = if (hasPendingUnlock) MaterialTheme.colorScheme.tertiaryContainer else Color(0xFF2B2418),
                            contentColor = if (hasPendingUnlock) MaterialTheme.colorScheme.onTertiaryContainer else Color(0xFFF9F2E4),
                            borderColor = studioColors.goldAccent.copy(alpha = 0.65f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onRequestUnlock
                        )

                        if (isSuperAdminBypass) {
                            Surface(
                                onClick = onDownloadOriginal,
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_download_free_button_${photo.id}")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Admin: Download Free",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    } else {
                        MagneticActionButton(
                            text = if (photo.isVideoAsset()) "Download Video" else "Download Original",
                            icon = Icons.Rounded.Download,
                            testTagName = "download_original_button_${photo.id}",
                            containerColor = DeepNavyTeal,
                            contentColor = Color.White,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onDownloadOriginal
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyVaultState(
    tabName: String,
    isAdmin: Boolean,
    onOpenAdmin: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        FloatingGlassCard(
            cornerRadius = 22.dp,
            enableTilt = false,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoLibrary,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "No Media in $tabName Yet",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Your photographer's newly uploaded lossless photos and videos will sync here live.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isAdmin) {
                    Spacer(Modifier.height(4.dp))
                    MagneticActionButton(
                        text = "Open Admin Uploader",
                        onClick = onOpenAdmin,
                        testTagName = "empty_open_admin_button"
                    )
                }
            }
        }
    }
}
