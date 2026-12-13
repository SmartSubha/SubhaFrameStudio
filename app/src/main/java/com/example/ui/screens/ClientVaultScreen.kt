package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.AlbumSubmission
import com.example.data.PhotoFavorite
import com.example.data.StudioConfig
import com.example.data.StudioConstants
import com.example.data.UnlockRequest
import com.example.data.UserProfile
import com.example.data.VaultPhoto
import com.example.ui.components.CircularStudioLogo
import com.example.ui.components.FloatingGlassCard
import com.example.ui.components.MagneticActionButton
import com.example.ui.components.SharodiyaAlponaDivider
import com.example.ui.components.SharodiyaLotusWatermarkCanvas
import com.example.ui.components.StudioAsyncPhoto
import com.example.ui.components.StudioLuxuryBackdrop
import com.example.ui.components.SubhaFrameBrandMark
import com.example.ui.components.WatermarkOverlay
import com.example.ui.theme.CinzelHeritageFamily
import com.example.ui.theme.DiyaGold
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.SindoorCrimson
import com.example.util.LocationVerificationHelper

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
    unreadNotificationCount: Int,
    selectedFolderTab: String,
    loadBlobBase64: suspend (String) -> String?,
    onSelectFolderTab: (String) -> Unit,
    onSwitchToAdminCommand: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfileDrawer: () -> Unit,
    onOpenPortfolio: () -> Unit,
    onPhotoClick: (VaultPhoto) -> Unit,
    onToggleFavorite: (VaultPhoto) -> Unit,
    onRequestUnlock: (VaultPhoto) -> Unit,
    onRequestEdit: (VaultPhoto) -> Unit,
    onDownloadOriginal: (VaultPhoto) -> Unit,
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

    StudioLuxuryBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            // Minimalist naux.party Top Bar (Clean, borderless darkroom chrome)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SubhaFrameBrandMark(compact = true)
                    Spacer(Modifier.weight(1f))

                    // Compact matte pill icon actions
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenPortfolio,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("meet_smart_subha_chip")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = "Meet SMART SUBHA Portfolio",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = onOpenNotifications,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("notifications_inbox_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = "Studio Notifications",
                                        tint = if (unreadNotificationCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            if (unreadNotificationCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = studioColors.heartRed,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(15.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (unreadNotificationCount > 9) "9+" else unreadNotificationCount.toString(),
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            onClick = onToggleTheme,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("theme_toggle_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = "Switch Theme",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .border(1.4.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                .clickable(onClick = onOpenProfileDrawer)
                                .testTag("profile_drawer_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            val avatar = userProfile?.avatarUrl.orEmpty()
                            if (avatar.isNotBlank() && avatar.startsWith("http")) {
                                AsyncImage(
                                    model = avatar,
                                    contentDescription = "Profile & Settings",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AccountCircle,
                                    contentDescription = "Profile & Settings",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // Clean 1-Tap Return Pill when Admin previews Client View
                if (isSuperAdmin) {
                    Surface(
                        onClick = onSwitchToAdminCommand,
                        shape = RoundedCornerShape(50.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_mode_switcher_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "CLIENT PREVIEW MODE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Admin Studio →",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Signature naux.party Category Selector Pills
            if (selectedFolderTab != "Album & Mood Board") {
                val galleryCategories = remember {
                    StudioConstants.GALLERY_TABS.filter { it != "Album & Mood Board" }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    galleryCategories.forEach { tab ->
                        val isSelected = selectedFolderTab == tab
                        val activeBg = MaterialTheme.colorScheme.primary
                        val activeFg = MaterialTheme.colorScheme.onPrimary
                        Surface(
                            onClick = { onSelectFolderTab(tab) },
                            shape = RoundedCornerShape(50.dp),
                            color = if (isSelected) activeBg else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) activeBg else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.testTag("folder_tab_${tab.lowercase().replace(" ", "_")}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp)
                            ) {
                                if (tab == "Videos") {
                                    Icon(
                                        imageVector = Icons.Rounded.Videocam,
                                        contentDescription = null,
                                        tint = if (isSelected) activeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                }
                                Text(
                                    text = tab,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) activeFg else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Main Gallery OR Album Mood Board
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
                    val columns = if (maxWidth >= 840.dp) 3 else 2
                    if (filteredPhotos.isEmpty()) {
                        EmptyVaultState(
                            tabName = selectedFolderTab,
                            isAdmin = isSuperAdmin,
                            onOpenAdmin = onSwitchToAdminCommand
                        )
                    } else {
                        val spotlight = if (selectedFolderTab == "All Photos" && filteredPhotos.size >= 2) {
                            filteredPhotos.first()
                        } else null
                        val gridItems = if (spotlight != null) filteredPhotos.drop(1) else filteredPhotos

                        LazyVerticalStaggeredGrid(
                            columns = StaggeredGridCells.Fixed(columns),
                            contentPadding = PaddingValues(
                                start = 14.dp,
                                end = 14.dp,
                                top = 4.dp,
                                bottom = 104.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalItemSpacing = 12.dp,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (spotlight != null) {
                                item(
                                    key = "hero_${spotlight.id}",
                                    span = StaggeredGridItemSpan.FullLine
                                ) {
                                    HeroDeliverySpotlightCard(
                                        photo = spotlight,
                                        studioConfig = studioConfig,
                                        isFavorited = spotlight.id in myFavPhotoIds,
                                        hasPendingUnlock = spotlight.id in pendingUnlockPhotoIds,
                                        isSuperAdminBypass = isSuperAdmin,
                                        loadBlobBase64 = loadBlobBase64,
                                        onCardClick = { onPhotoClick(spotlight) },
                                        onToggleFavorite = { onToggleFavorite(spotlight) },
                                        onRequestUnlock = { onRequestUnlock(spotlight) },
                                        onDownloadOriginal = { onDownloadOriginal(spotlight) }
                                    )
                                }
                            }
                            itemsIndexed(
                                items = gridItems,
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
                                    onDownloadOriginal = { onDownloadOriginal(photo) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sleek naux.party Floating Console Bottom Pill
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = studioColors.darkChrome,
            border = BorderStroke(1.dp, Color(0xFF282834)),
            shadowElevation = 12.dp,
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
                SharodiyaBottomNavPill(
                    label = "Gallery",
                    icon = Icons.Rounded.PhotoLibrary,
                    selected = selectedFolderTab != "Album & Mood Board",
                    testTagName = "nav_vault_pill",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectFolderTab("All Photos") }
                )
                SharodiyaBottomNavPill(
                    label = if (myFavPhotoIds.isNotEmpty()) "Album (${myFavPhotoIds.size})" else "Album",
                    icon = Icons.Rounded.Favorite,
                    selected = selectedFolderTab == "Album & Mood Board",
                    testTagName = "nav_album_pill",
                    modifier = Modifier.weight(1f),
                    onClick = { onSelectFolderTab("Album & Mood Board") }
                )
                SharodiyaBottomNavPill(
                    label = "Slideshow",
                    icon = Icons.Rounded.PlayArrow,
                    selected = false,
                    testTagName = "dock_slideshow_button",
                    modifier = Modifier.weight(1f),
                    onClick = { onStartSlideshow(filteredPhotos) }
                )
                SharodiyaBottomNavPill(
                    label = "WhatsApp",
                    icon = Icons.Rounded.Chat,
                    selected = false,
                    testTagName = "dock_whatsapp_button",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        val waUrl = studioConfig.whatsappUrl.ifBlank { StudioConstants.DEFAULT_WHATSAPP_URL }
                        LocationVerificationHelper.openExternalUrl(context, waUrl)
                    }
                )
            }
        }
    }
}

@Composable
private fun SharodiyaBottomNavPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTagName: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val pillBg by animateColorAsState(
        targetValue = if (selected) DiyaGold else Color.Transparent,
        animationSpec = tween(200),
        label = "nav_pill_bg"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) Color(0xFF08080A) else Color(0xFFA0A0B0),
        animationSpec = tween(200),
        label = "nav_pill_fg"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = pillBg,
        modifier = modifier
            .height(48.dp)
            .testTag(testTagName)
    ) {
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
    }
}

@Composable
private fun HeroDeliverySpotlightCard(
    photo: VaultPhoto,
    studioConfig: StudioConfig,
    isFavorited: Boolean,
    hasPendingUnlock: Boolean,
    isSuperAdminBypass: Boolean,
    loadBlobBase64: suspend (String) -> String?,
    onCardClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRequestUnlock: () -> Unit,
    onDownloadOriginal: () -> Unit
) {
    val studioColors = LocalStudioColors.current

    FloatingGlassCard(
        cornerRadius = 22.dp,
        enableTilt = false,
        onClick = onCardClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_spotlight_card_${photo.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.48f)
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x3008080A),
                                Color.Transparent,
                                Color(0xE008080A)
                            )
                        )
                    )
            )
            Surface(
                color = DiyaGold,
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = if (photo.isVideoAsset()) "LATEST VIDEO" else "LATEST DROP",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF08080A),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Surface(
                onClick = onToggleFavorite,
                shape = CircleShape,
                color = Color(0x9908080A),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isFavorited) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorited) studioColors.heartRed else Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = photo.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFF5F5F7),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = photo.shootInfo.ifBlank { "${photo.folder}  •  ${photo.fileSizeLabel}" },
                        style = MaterialTheme.typography.labelSmall,
                        color = DiyaGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (photo.allowDownload || isSuperAdminBypass) {
                    Surface(
                        onClick = onDownloadOriginal,
                        shape = RoundedCornerShape(50.dp),
                        color = DiyaGold,
                        modifier = Modifier.testTag("hero_download_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Save to device",
                                tint = Color(0xFF08080A),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Save",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF08080A)
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onRequestUnlock,
                        shape = RoundedCornerShape(50.dp),
                        color = if (hasPendingUnlock) studioColors.liveGreen else Color(0xCC14141A),
                        border = BorderStroke(1.dp, if (hasPendingUnlock) studioColors.liveGreen else Color(0x55FFFFFF)),
                        modifier = Modifier.testTag("hero_request_access_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Icon(
                                imageVector = if (hasPendingUnlock) Icons.Rounded.Check else Icons.Rounded.Lock,
                                contentDescription = "Request download access",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (hasPendingUnlock) "Requested" else "Request",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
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
    onDownloadOriginal: () -> Unit
) {
    val studioColors = LocalStudioColors.current

    val heartScale by animateFloatAsState(
        targetValue = if (isFavorited) 1.18f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "heart_scale"
    )

    val aspectRatio = remember(photo.widthPx, photo.heightPx, index) {
        if (photo.widthPx > 0 && photo.heightPx > 0) {
            (photo.widthPx.toFloat() / photo.heightPx.toFloat()).coerceIn(0.72f, 1.35f)
        } else {
            if (index % 3 == 0) 0.78f else if (index % 3 == 1) 0.94f else 1.08f
        }
    }

    FloatingGlassCard(
        cornerRadius = 18.dp,
        enableTilt = false,
        onClick = onCardClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("photo_card_${photo.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Pure, Full-Bleed Photo Area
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

                if (photo.isVideoAsset()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleFilled,
                            contentDescription = "Play video",
                            tint = Color.White.copy(alpha = 0.92f),
                            modifier = Modifier.size(44.dp)
                        )
                    }
                    Surface(
                        color = Color(0xBB0D1114),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = photo.videoDurationLabel.ifBlank { "VIDEO" },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                } else if (photo.hasEditedVersion) {
                    Surface(
                        color = Color(0xBB111827),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Compare,
                                contentDescription = null,
                                tint = DiyaGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "Edited",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                // Heart Favorite Button
                Surface(
                    onClick = onToggleFavorite,
                    shape = CircleShape,
                    color = Color(0x9908080A),
                    border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(34.dp)
                        .testTag("favorite_button_${photo.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFavorited) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = if (isFavorited) "Remove from album" else "Add to album",
                            tint = if (isFavorited) studioColors.heartRed else Color.White,
                            modifier = Modifier
                                .size(18.dp)
                                .scale(heartScale)
                        )
                    }
                }

                // Clean View-Only Indicator Pill when Download is OFF
                if (!photo.allowDownload) {
                    Surface(
                        color = Color(0xCC08080A),
                        shape = RoundedCornerShape(50.dp),
                        border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = DiyaGold,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (hasPendingUnlock) "Requested" else "Download Off",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF5F5F7)
                            )
                        }
                    }
                }
            }

            // Crisp Single-Row Card Footer (Title + 1 Clean Action Button — zero button clutter!)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = photo.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = photo.shootInfo.ifBlank { photo.fileSizeLabel.ifBlank { photo.folder } },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (photo.allowDownload || isSuperAdminBypass) {
                    Surface(
                        onClick = onDownloadOriginal,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("download_original_button_${photo.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "Save lossless original to device",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        onClick = onRequestUnlock,
                        shape = CircleShape,
                        color = if (hasPendingUnlock) studioColors.liveGreenContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, if (hasPendingUnlock) studioColors.liveGreen else MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("request_access_button_${photo.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (hasPendingUnlock) Icons.Rounded.Check else Icons.Rounded.Lock,
                                contentDescription = if (hasPendingUnlock) "Download access requested" else "Request download access",
                                tint = if (hasPendingUnlock) studioColors.liveGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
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
    val studioColors = LocalStudioColors.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        FloatingGlassCard(
            cornerRadius = 24.dp,
            enableTilt = false,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp)
            ) {
                CircularStudioLogo(size = 76.dp)
                Text(
                    text = StudioConstants.BRAND_TRADEMARK,
                    fontFamily = CinzelHeritageFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelSmall,
                    color = studioColors.goldAccent,
                    letterSpacing = 2.2.sp
                )
                SharodiyaAlponaDivider(accentColor = studioColors.goldAccent)
                Text(
                    text = if (tabName == "All Photos") "No Photos Uploaded Yet" else "No Uploads in $tabName",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isAdmin) {
                        "Upload photos or videos from Admin Studio and they will appear here live."
                    } else {
                        "Your photographer hasn't uploaded to this folder yet. New deliveries appear here automatically."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (isAdmin) {
                    Spacer(Modifier.height(4.dp))
                    MagneticActionButton(
                        text = "Open Admin Studio to Upload",
                        icon = Icons.Rounded.PhotoLibrary,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = onOpenAdmin,
                        testTagName = "empty_open_admin_button"
                    )
                }
            }
        }
    }
}
