package com.example

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOutFromStudio
import com.example.data.AdminExperienceMode
import com.example.data.SubhaFrameRepository
import com.example.data.VaultPhoto
import com.example.ui.components.AnimatedGlassToastHost
import com.example.ui.components.AntiScreenshotShieldOverlay
import com.example.ui.components.LiveDownloadProgressPill
import com.example.ui.components.NotificationInboxSheet
import com.example.ui.screens.ActiveLoginGpsGateScreen
import com.example.ui.screens.AdminCommandScreen
import com.example.ui.screens.AuthGateScreen
import com.example.ui.screens.CinematicSlideshowDialog
import com.example.ui.screens.ClientOnboardingScreen
import com.example.ui.screens.ClientVaultScreen
import com.example.ui.screens.LosslessVideoPlayerDialog
import com.example.ui.screens.NeedEditRequestModal
import com.example.ui.screens.PhotoLightboxDialog
import com.example.ui.screens.PortfolioInAppBrowserDialog
import com.example.ui.screens.ProPhotoEditorScreen
import com.example.ui.screens.ProfileDrawerSheet
import com.example.ui.theme.SubhaFrameStudioTheme
import com.example.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private var windowBlurredState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Native Android anti-screenshot & anti-screen-recording hardware protection
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        setContent {
            SubhaFrameAppRoot(isWindowBlurred = windowBlurredState)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        windowBlurredState = !hasFocus
    }
}

@Composable
private fun SubhaFrameAppRoot(isWindowBlurred: Boolean) {
    val auth = remember { Firebase.auth }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var lifecycleShieldActive by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> lifecycleShieldActive = true
                Lifecycle.Event.ON_RESUME -> lifecycleShieldActive = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val user = currentUser
    if (user == null) {
        SubhaFrameStudioTheme(darkTheme = true) {
            Box(modifier = Modifier.fillMaxSize()) {
                AuthGateScreen(onAuthSuccess = {})
                AntiScreenshotShieldOverlay(visible = isWindowBlurred || lifecycleShieldActive)
            }
        }
    } else {
        key(user.uid) {
            AuthenticatedStudioShell(
                user = user,
                showProtectionShield = isWindowBlurred || lifecycleShieldActive
            )
        }
    }
}

@Composable
private fun AuthenticatedStudioShell(
    user: FirebaseUser,
    showProtectionShield: Boolean
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: StudioViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = SubhaFrameRepository(app)
                StudioViewModel(
                    appContext = app,
                    repository = repo,
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    currentUserName = user.displayName ?: user.email?.substringBefore("@") ?: "Studio Guest",
                    currentUserPhotoUrl = user.photoUrl?.toString()
                )
            }
        }
    )

    val studioConfig by viewModel.studioConfig.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val allClients by viewModel.allClients.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val albumSubmissions by viewModel.albumSubmissions.collectAsStateWithLifecycle()
    val unlockRequests by viewModel.unlockRequests.collectAsStateWithLifecycle()
    val editRequests by viewModel.editRequests.collectAsStateWithLifecycle()
    val emailNotifications by viewModel.emailNotifications.collectAsStateWithLifecycle()
    val studioNotifications by viewModel.studioNotifications.collectAsStateWithLifecycle()
    val unreadNotificationCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()
    val adminMode by viewModel.adminMode.collectAsStateWithLifecycle()
    val selectedFolderTab by viewModel.selectedFolderTab.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val localDarkOverride by viewModel.localDarkOverride.collectAsStateWithLifecycle()
    val toastEvent by viewModel.toastEvent.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()
    val busyMessage by viewModel.busyMessage.collectAsStateWithLifecycle()
    val loginGpsChecked by viewModel.loginGpsChecked.collectAsStateWithLifecycle()

    val isDarkTheme = localDarkOverride ?: true

    // Request Android 13+ POST_NOTIFICATIONS runtime permission cleanly so Admin live alerts pop up in the system shade
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(user.uid) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Presence tracking across app foreground/background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, user.uid) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.setOnlinePresence(true)
                Lifecycle.Event.ON_STOP -> viewModel.setOnlinePresence(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Active modal & overlay states
    var showProfileDrawer by remember { mutableStateOf(false) }
    var showNotificationInbox by remember { mutableStateOf(false) }
    var showPortfolioBrowser by remember { mutableStateOf(false) }
    var activeLightboxPhotoId by remember { mutableStateOf<String?>(null) }
    var activeVideoPhoto by remember { mutableStateOf<VaultPhoto?>(null) }
    var proEditorPhoto by remember { mutableStateOf<VaultPhoto?>(null) }
    var editModalPhoto by remember { mutableStateOf<VaultPhoto?>(null) }
    var slideshowPhotos by remember { mutableStateOf<List<VaultPhoto>?>(null) }
    var lastBackPressMs by remember { mutableLongStateOf(0L) }

    val activeLightboxPhoto = remember(activeLightboxPhotoId, photos) {
        photos.firstOrNull { it.id == activeLightboxPhotoId }
    }

    // Smart Back Navigation Stack: never exits the app abruptly; steps back through overlays -> tabs -> modes -> double-back exit
    BackHandler {
        when {
            proEditorPhoto != null -> proEditorPhoto = null
            showPortfolioBrowser -> showPortfolioBrowser = false
            showNotificationInbox -> showNotificationInbox = false
            activeVideoPhoto != null -> activeVideoPhoto = null
            editModalPhoto != null -> editModalPhoto = null
            !slideshowPhotos.isNullOrEmpty() -> slideshowPhotos = null
            activeLightboxPhotoId != null -> activeLightboxPhotoId = null
            showProfileDrawer -> showProfileDrawer = false
            selectedFolderTab != "All Photos" -> viewModel.selectFolderTab("All Photos")
            viewModel.isSuperAdmin && adminMode == AdminExperienceMode.NORMAL_USER_VIEW -> {
                viewModel.setAdminMode(AdminExperienceMode.ADMIN_COMMAND, silent = true)
            }
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastBackPressMs < 2000L) {
                    activity?.moveTaskToBack(true)
                } else {
                    lastBackPressMs = now
                    viewModel.emitToast(
                        title = "Press Back Again",
                        subtitle = "Tap back once more to minimize SubhaFrame Studio (your exact state stays saved).",
                        playChime = false
                    )
                }
            }
        }
    }

    SubhaFrameStudioTheme(darkTheme = isDarkTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val needsOnboarding = !viewModel.isSuperAdmin &&
                userProfile != null &&
                !userProfile!!.onboardingComplete

            val needsLoginGpsCheck = !viewModel.isSuperAdmin &&
                userProfile != null &&
                userProfile!!.onboardingComplete &&
                !loginGpsChecked

            when {
                !viewModel.isSuperAdmin && userProfile == null -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                needsOnboarding -> {
                    ClientOnboardingScreen(
                        initialName = userProfile?.displayName?.ifBlank { viewModel.currentUserName }
                            ?: viewModel.currentUserName,
                        initialAvatarUrl = userProfile?.avatarUrl?.ifBlank { viewModel.currentUserPhotoUrl }
                            ?: viewModel.currentUserPhotoUrl,
                        isBusy = busyMessage != null,
                        onComplete = { name, phone, avatarUri, lat, lng, label ->
                            viewModel.completeOnboarding(context, name, phone, avatarUri, lat, lng, label)
                        }
                    )
                }
                needsLoginGpsCheck -> {
                    ActiveLoginGpsGateScreen(
                        clientName = userProfile?.displayName?.ifBlank { viewModel.currentUserName }
                            ?: viewModel.currentUserName,
                        isBusy = busyMessage != null,
                        errorText = errorBanner,
                        onVerifyNow = { viewModel.verifyLoginGps(context) }
                    )
                }
                else -> {
                    Crossfade(
                        targetState = if (viewModel.isSuperAdmin) adminMode else AdminExperienceMode.NORMAL_USER_VIEW,
                        label = "admin_client_mode_crossfade"
                    ) { mode ->
                        if (mode == AdminExperienceMode.ADMIN_COMMAND && viewModel.isSuperAdmin) {
                            AdminCommandScreen(
                                studioConfig = studioConfig,
                                photos = photos,
                                clients = allClients,
                                favorites = favorites,
                                albumSubmissions = albumSubmissions,
                                unlockRequests = unlockRequests,
                                editRequests = editRequests,
                                emailNotifications = emailNotifications,
                                studioNotifications = studioNotifications,
                                uploadProgress = uploadProgress,
                                userProfile = userProfile,
                                isDarkTheme = isDarkTheme,
                                isOnline = isOnline,
                                loadBlobBase64 = { viewModel.loadBlobBase64(it) },
                                onSwitchToNormalUserView = {
                                    viewModel.setAdminMode(AdminExperienceMode.NORMAL_USER_VIEW)
                                },
                                onToggleTheme = { viewModel.toggleDarkMode(isDarkTheme) },
                                onOpenProfileDrawer = { showProfileDrawer = true },
                                onOpenPortfolio = { showPortfolioBrowser = true },
                                onPhotoClick = { item ->
                                    if (item.isVideoAsset()) {
                                        activeVideoPhoto = item
                                    } else {
                                        activeLightboxPhotoId = item.id
                                    }
                                },
                                onSaveWatermarkConfig = { viewModel.saveStudioConfig(it) },
                                onUploadCustomWatermarkPng = { uri ->
                                    viewModel.uploadCustomWatermarkPng(context, uri)
                                },
                                onBulkUploadMedia = { uris, metadata ->
                                    viewModel.uploadBulkMedia(context, uris, metadata)
                                },
                                onUploadExternalMediaLink = { title, url, isVid, metadata, onDone ->
                                    viewModel.uploadExternalMediaLink(title, url, isVid, metadata, onDone)
                                },
                                onDismissUploadProgress = { viewModel.dismissUploadProgress() },
                                onOpenProEditor = { target -> proEditorPhoto = target },
                                onTogglePhotoLock = { viewModel.togglePhotoLock(it) },
                                onDeletePhoto = { viewModel.deletePhoto(it) },
                                onReviewUnlockRequest = { req, approve ->
                                    viewModel.reviewUnlockRequest(req, approve)
                                },
                                onResolveEditRequest = { req, uri ->
                                    viewModel.resolveEditRequest(context, req, uri)
                                },
                                onUpdateAlbumSubmissionStatus = { sub, status ->
                                    viewModel.updateAlbumSubmissionStatus(sub, status)
                                },
                                onSendStudioNotification = { title, message, notifScope, uids, urgent, onDone ->
                                    viewModel.sendStudioNotification(title, message, notifScope, uids, urgent, onDone)
                                },
                                onDeleteStudioNotification = { notif ->
                                    viewModel.deleteStudioNotification(notif)
                                }
                            )
                        } else {
                            ClientVaultScreen(
                                photos = photos,
                                favorites = favorites,
                                albumSubmissions = albumSubmissions,
                                unlockRequests = unlockRequests,
                                studioConfig = studioConfig,
                                userProfile = userProfile,
                                currentUserId = viewModel.currentUserId,
                                isSuperAdmin = viewModel.isSuperAdmin,
                                isDarkTheme = isDarkTheme,
                                soundEnabled = soundEnabled,
                                isOnline = isOnline,
                                unreadNotificationCount = unreadNotificationCount,
                                selectedFolderTab = selectedFolderTab,
                                loadBlobBase64 = { viewModel.loadBlobBase64(it) },
                                onSelectFolderTab = { viewModel.selectFolderTab(it) },
                                onSwitchToAdminCommand = {
                                    viewModel.setAdminMode(AdminExperienceMode.ADMIN_COMMAND)
                                },
                                onToggleTheme = { viewModel.toggleDarkMode(isDarkTheme) },
                                onToggleSound = { viewModel.toggleSoundEnabled() },
                                onOpenNotifications = {
                                    showNotificationInbox = true
                                    viewModel.markNotificationsRead()
                                },
                                onOpenProfileDrawer = { showProfileDrawer = true },
                                onOpenPortfolio = { showPortfolioBrowser = true },
                                onPhotoClick = { item ->
                                    if (item.isVideoAsset()) {
                                        activeVideoPhoto = item
                                    } else {
                                        activeLightboxPhotoId = item.id
                                    }
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onRequestUnlock = { viewModel.requestDownloadAccess(it) },
                                onRequestEdit = { editModalPhoto = it },
                                onDownloadOriginal = { viewModel.downloadSingleOriginal(context, it) },
                                onStartSlideshow = { list ->
                                    val slideReady = list.filter { !it.isVideoAsset() }
                                    if (slideReady.isNotEmpty()) slideshowPhotos = slideReady
                                },
                                onExportAlbumPdf = { title, finish, notes, selected ->
                                    viewModel.exportAlbumPdf(context, title, finish, notes, selected)
                                },
                                onSubmitAlbumToAdmin = { title, finish, notes, selected, onDone ->
                                    viewModel.submitAlbumSelection(title, finish, notes, selected, onDone)
                                }
                            )
                        }
                    }
                }
            }

            // Fullscreen Photo Lightbox
            if (activeLightboxPhoto != null) {
                val isFav = favorites.any { it.photoId == activeLightboxPhoto.id && it.userId == viewModel.currentUserId }
                PhotoLightboxDialog(
                    photo = activeLightboxPhoto,
                    studioConfig = studioConfig,
                    isFavorited = isFav,
                    isSuperAdminBypass = viewModel.isSuperAdmin,
                    loadBlobBase64 = { viewModel.loadBlobBase64(it) },
                    onDismiss = { activeLightboxPhotoId = null },
                    onToggleFavorite = { viewModel.toggleFavorite(activeLightboxPhoto) },
                    onRequestUnlock = { viewModel.requestDownloadAccess(activeLightboxPhoto) },
                    onRequestEdit = { editModalPhoto = activeLightboxPhoto },
                    onDownloadOriginal = { viewModel.downloadSingleOriginal(context, activeLightboxPhoto) },
                    onOpenProEditor = if (viewModel.isSuperAdmin && !activeLightboxPhoto.isVideoAsset()) {
                        {
                            val target = activeLightboxPhoto
                            activeLightboxPhotoId = null
                            proEditorPhoto = target
                        }
                    } else null
                )
            }

            // Fullscreen Lossless Video Player
            if (activeVideoPhoto != null) {
                val vid = activeVideoPhoto!!
                LosslessVideoPlayerDialog(
                    photo = vid,
                    studioConfig = studioConfig,
                    isSuperAdminBypass = viewModel.isSuperAdmin,
                    resolveVideoFile = { viewModel.resolveCachedVideoFile(context, it) },
                    onDismiss = { activeVideoPhoto = null },
                    onRequestUnlock = { viewModel.requestDownloadAccess(vid) },
                    onDownloadOriginal = { viewModel.downloadSingleOriginal(context, vid) }
                )
            }

            // Pro Photographer Color Grading & Retouching Studio
            if (proEditorPhoto != null) {
                val target = proEditorPhoto!!
                ProPhotoEditorScreen(
                    photo = target,
                    loadOriginalBitmap = { viewModel.loadOriginalBitmapForEditor(context, it) },
                    onDismiss = { proEditorPhoto = null },
                    onExportLosslessJpeg = { bytes ->
                        viewModel.saveGradedPhotoToDownloads(context, target.title, bytes)
                    },
                    onPublishEditedToVault = { bytes ->
                        viewModel.publishProGradedEdit(target, bytes) {
                            proEditorPhoto = null
                        }
                    }
                )
            }

            // Embedded In-App Portfolio Browser ("Meet SMART SUBHA")
            if (showPortfolioBrowser) {
                PortfolioInAppBrowserDialog(
                    onDismiss = { showPortfolioBrowser = false }
                )
            }

            // Retouching Edit Request Modal
            if (editModalPhoto != null) {
                val target = editModalPhoto!!
                NeedEditRequestModal(
                    photo = target,
                    isBusy = busyMessage != null,
                    onDismiss = { editModalPhoto = null },
                    onSubmitEdit = { note ->
                        viewModel.submitEditRequest(target, note) {
                            editModalPhoto = null
                        }
                    }
                )
            }

            // Cinematic Slideshow
            if (!slideshowPhotos.isNullOrEmpty()) {
                CinematicSlideshowDialog(
                    photos = slideshowPhotos!!,
                    studioConfig = studioConfig,
                    loadBlobBase64 = { viewModel.loadBlobBase64(it) },
                    onDismiss = { slideshowPhotos = null }
                )
            }

            // Glassmorphic Profile Drawer
            if (showProfileDrawer) {
                val myFavCount = favorites.count { it.userId == viewModel.currentUserId }
                val myEditCount = editRequests.count { it.userId == viewModel.currentUserId }
                val pendingActions = unlockRequests.count { it.status == "PENDING" } +
                    editRequests.count { it.status == "PENDING" } +
                    albumSubmissions.count { it.status == "SUBMITTED" }
                ProfileDrawerSheet(
                    userProfile = userProfile,
                    currentEmail = viewModel.currentUserEmail,
                    currentName = viewModel.currentUserName,
                    isSuperAdmin = viewModel.isSuperAdmin,
                    adminMode = adminMode,
                    studioConfig = studioConfig,
                    isDarkTheme = isDarkTheme,
                    soundEnabled = soundEnabled,
                    totalPhotosCount = photos.size,
                    favoritedCount = myFavCount,
                    editRequestsCount = myEditCount,
                    unlockedCount = photos.count { it.allowDownload },
                    totalClientsCount = allClients.size,
                    onlineClientsCount = allClients.count { it.online },
                    pendingActionsCount = pendingActions,
                    onDismiss = { showProfileDrawer = false },
                    onToggleAdminMode = { viewModel.toggleAdminMode() },
                    onToggleTheme = { viewModel.toggleDarkMode(isDarkTheme) },
                    onToggleSound = { viewModel.toggleSoundEnabled() },
                    onRefreshGps = { viewModel.verifyLoginGps(context) },
                    onOpenPortfolio = { showPortfolioBrowser = true },
                    onSaveStudioSettings = { viewModel.saveStudioConfig(it) },
                    onSignOut = {
                        signOutFromStudio(
                            credentialManager = credentialManager,
                            scope = scope,
                            onBeforeSignOut = { viewModel.markOfflineForSignOut() }
                        )
                    }
                )
            }

            // Studio Notification Inbox Modal Sheet
            if (showNotificationInbox) {
                NotificationInboxSheet(
                    notifications = studioNotifications,
                    onDismiss = { showNotificationInbox = false }
                )
            }

            // Busy Progress Pill
            if (!busyMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = Color(0xF014141A),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = busyMessage!!,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }

            // Live Real-Time Device Download Progress Pill
            LiveDownloadProgressPill(
                state = downloadProgress,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 112.dp)
            )

            // Animated Real-Time Glass Toast Alert
            AnimatedGlassToastHost(
                toast = toastEvent,
                onDismiss = { viewModel.dismissToast() },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
            )

            // Error Snackbar
            if (!errorBanner.isNullOrBlank()) {
                Snackbar(
                    action = {
                        TextButton(onClick = { viewModel.dismissError() }) {
                            Text("Dismiss", color = MaterialTheme.colorScheme.inversePrimary)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth()
                ) {
                    Text(errorBanner!!)
                }
            }

            // Anti-Screenshot / Focus-Loss Frosted Blur Shield
            AntiScreenshotShieldOverlay(visible = showProtectionShield)
        }
    }
}
