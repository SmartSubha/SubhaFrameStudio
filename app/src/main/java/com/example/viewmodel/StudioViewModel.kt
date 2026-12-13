package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminExperienceMode
import com.example.data.AlbumSubmission
import com.example.data.DownloadProgressState
import com.example.data.EditRequest
import com.example.data.EmailNotificationLog
import com.example.data.NotificationTargetScope
import com.example.data.PhotoFavorite
import com.example.data.PhotoVisibility
import com.example.data.StudioConfig
import com.example.data.StudioConstants
import com.example.data.StudioNotification
import com.example.data.StudioToastEvent
import com.example.data.SubhaFrameRepository
import com.example.data.UnlockRequest
import com.example.data.UploadMetadataConfig
import com.example.data.UploadProgressState
import com.example.data.UserProfile
import com.example.data.VaultPhoto
import com.example.util.AlbumPdfExporter
import com.example.util.ExifAndImageProcessor
import com.example.util.LocationVerificationHelper
import com.example.util.LosslessDownloadManager
import com.example.util.NetworkStatusMonitor
import com.example.util.SessionStateStore
import com.example.util.SoundNotificationEngine
import com.example.util.StudioSystemNotifier
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class StudioViewModel(
    private val appContext: Context,
    private val repository: SubhaFrameRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String,
    val currentUserPhotoUrl: String?
) : ViewModel() {

    private val sessionStore = SessionStateStore(appContext)
    val isSuperAdmin: Boolean = StudioConstants.isSuperAdminEmail(currentUserEmail)

    private val _adminMode = MutableStateFlow(
        if (isSuperAdmin) AdminExperienceMode.ADMIN_COMMAND else AdminExperienceMode.NORMAL_USER_VIEW
    )
    val adminMode: StateFlow<AdminExperienceMode> = _adminMode.asStateFlow()

    private val _selectedFolderTab = MutableStateFlow("All Photos")
    val selectedFolderTab: StateFlow<String> = _selectedFolderTab.asStateFlow()

    private val _soundEnabled = MutableStateFlow(true)
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()

    private val _localDarkOverride = MutableStateFlow<Boolean?>(null)
    val localDarkOverride: StateFlow<Boolean?> = _localDarkOverride.asStateFlow()

    private val _toastEvent = MutableStateFlow<StudioToastEvent?>(null)
    val toastEvent: StateFlow<StudioToastEvent?> = _toastEvent.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _busyMessage = MutableStateFlow<String?>(null)
    val busyMessage: StateFlow<String?> = _busyMessage.asStateFlow()

    private val _downloadProgress = MutableStateFlow<DownloadProgressState?>(null)
    val downloadProgress: StateFlow<DownloadProgressState?> = _downloadProgress.asStateFlow()

    private val _uploadProgress = MutableStateFlow<UploadProgressState?>(null)
    val uploadProgress: StateFlow<UploadProgressState?> = _uploadProgress.asStateFlow()

    private val _unreadNotificationCount = MutableStateFlow(0)
    val unreadNotificationCount: StateFlow<Int> = _unreadNotificationCount.asStateFlow()

    private val _loginGpsChecked = MutableStateFlow(isSuperAdmin)
    val loginGpsChecked: StateFlow<Boolean> = _loginGpsChecked.asStateFlow()

    val isOnline: StateFlow<Boolean> = NetworkStatusMonitor.observeOnlineStatus(appContext)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = NetworkStatusMonitor.isCurrentlyOnline(appContext)
        )

    private var initialPhotoIdsSeen: Set<String>? = null
    private var approvedUnlockIdsSeen: Set<String>? = null
    private var resolvedEditIdsSeen: Set<String>? = null
    private var studioNotificationIdsSeen: Set<String>? = null

    private fun <T> observeSafe(
        flow: kotlinx.coroutines.flow.Flow<T>,
        initial: T,
        label: String
    ): StateFlow<T> = flow
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            val root = fsErr ?: error
            Log.w(TAG, "Stream error ($label): ${root.message}", root)
            _errorBanner.value = root.localizedMessage ?: "Sync paused for $label"
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = initial
        )

    val studioConfig: StateFlow<StudioConfig> =
        observeSafe(repository.observeStudioConfig(), StudioConfig(), "studio_config")

    val userProfile: StateFlow<UserProfile?> =
        observeSafe(repository.observeUserProfile(currentUserId), null, "user_profile")

    val allClients: StateFlow<List<UserProfile>> = observeSafe(
        if (isSuperAdmin) repository.observeAllClients() else flowOf(emptyList()),
        emptyList(),
        "clients"
    )

    val photos: StateFlow<List<VaultPhoto>> =
        observeSafe(repository.observePhotos(currentUserId, isSuperAdmin), emptyList(), "photos")

    val favorites: StateFlow<List<PhotoFavorite>> =
        observeSafe(repository.observeFavorites(currentUserId, isSuperAdmin), emptyList(), "favorites")

    val albumSubmissions: StateFlow<List<AlbumSubmission>> =
        observeSafe(repository.observeAlbumSubmissions(currentUserId, isSuperAdmin), emptyList(), "album_submissions")

    val unlockRequests: StateFlow<List<UnlockRequest>> =
        observeSafe(repository.observeUnlockRequests(currentUserId, isSuperAdmin), emptyList(), "unlock_requests")

    val editRequests: StateFlow<List<EditRequest>> =
        observeSafe(repository.observeEditRequests(currentUserId, isSuperAdmin), emptyList(), "edit_requests")

    val emailNotifications: StateFlow<List<EmailNotificationLog>> = observeSafe(
        if (isSuperAdmin) repository.observeEmailNotifications() else flowOf(emptyList()),
        emptyList(),
        "email_notifications"
    )

    val studioNotifications: StateFlow<List<StudioNotification>> = observeSafe(
        repository.observeStudioNotifications(currentUserId, isSuperAdmin),
        emptyList(),
        "studio_notifications"
    )

    init {
        viewModelScope.launch {
            try {
                val restored = sessionStore.sessionFlow.first()
                if (restored.selectedFolderTab in StudioConstants.GALLERY_TABS) {
                    _selectedFolderTab.value = restored.selectedFolderTab
                }
                if (isSuperAdmin) {
                    val savedMode = runCatching { AdminExperienceMode.valueOf(restored.adminModeName) }.getOrNull()
                    if (savedMode != null) {
                        _adminMode.value = savedMode
                    }
                }
                _soundEnabled.value = restored.soundEnabled
            } catch (_: Exception) {
            }
        }
        viewModelScope.launch {
            repository.ensureUserProfileExists(
                email = currentUserEmail,
                displayName = currentUserName,
                avatarUrl = currentUserPhotoUrl,
                isAdmin = isSuperAdmin
            )
            if (isSuperAdmin) {
                repository.seedInitialStudioShowcaseIfEmpty()
            }
        }
        watchLiveNotifications()
    }

    private fun watchLiveNotifications() {
        StudioSystemNotifier.ensureChannel(appContext)
        viewModelScope.launch {
            photos.collect { list ->
                val currentIds = list.map { it.id }.toSet()
                val prev = initialPhotoIdsSeen
                if (prev == null) {
                    initialPhotoIdsSeen = currentIds
                } else {
                    val added = currentIds - prev
                    if (added.isNotEmpty()) {
                        val title = "New Studio Delivery"
                        val body = "${added.size} fresh lossless media item${if (added.size > 1) "s" else ""} added to your vault."
                        emitToast(title = title, subtitle = body)
                        StudioSystemNotifier.showStudioNotification(appContext, title, body)
                    }
                    initialPhotoIdsSeen = currentIds
                }
            }
        }
        viewModelScope.launch {
            studioNotifications.collect { list ->
                val currentIds = list.map { it.id }.toSet()
                val prev = studioNotificationIdsSeen
                if (prev == null) {
                    studioNotificationIdsSeen = currentIds
                    if (!isSuperAdmin && list.isNotEmpty()) {
                        _unreadNotificationCount.value = list.size.coerceAtMost(9)
                    }
                } else {
                    val addedIds = currentIds - prev
                    if (addedIds.isNotEmpty()) {
                        val newest = list.firstOrNull { it.id in addedIds }
                        if (newest != null && newest.senderUid != currentUserId) {
                            _unreadNotificationCount.value = _unreadNotificationCount.value + addedIds.size
                            emitToast(
                                title = newest.title,
                                subtitle = newest.message
                            )
                            StudioSystemNotifier.showStudioNotification(
                                context = appContext,
                                title = newest.title,
                                body = newest.message,
                                isUrgent = newest.priority == "URGENT"
                            )
                        }
                    }
                    studioNotificationIdsSeen = currentIds
                }
            }
        }
        viewModelScope.launch {
            unlockRequests.collect { list ->
                val approvedIds = list.filter { it.status == "APPROVED" }.map { it.id }.toSet()
                val prev = approvedUnlockIdsSeen
                if (prev == null) {
                    approvedUnlockIdsSeen = approvedIds
                } else {
                    val newlyApproved = approvedIds - prev
                    if (newlyApproved.isNotEmpty()) {
                        val title = "Download Enabled"
                        val body = "Download access is now ON — ready to save losslessly to your device."
                        emitToast(title = title, subtitle = body)
                        StudioSystemNotifier.showStudioNotification(appContext, title, body)
                    }
                    approvedUnlockIdsSeen = approvedIds
                }
            }
        }
        viewModelScope.launch {
            editRequests.collect { list ->
                val resolvedIds = list.filter { it.status == "RESOLVED" }.map { it.id }.toSet()
                val prev = resolvedEditIdsSeen
                if (prev == null) {
                    resolvedEditIdsSeen = resolvedIds
                } else {
                    val newlyResolved = resolvedIds - prev
                    if (newlyResolved.isNotEmpty()) {
                        val title = "Retouching Complete"
                        val body = "Before / After comparison slider is ready in your vault."
                        emitToast(title = title, subtitle = body)
                        StudioSystemNotifier.showStudioNotification(appContext, title, body)
                    }
                    resolvedEditIdsSeen = resolvedIds
                }
            }
        }
    }

    fun markNotificationsRead() {
        _unreadNotificationCount.value = 0
    }

    fun emitToast(title: String, subtitle: String, playChime: Boolean = true) {
        val event = StudioToastEvent(title = title, subtitle = subtitle)
        _toastEvent.value = event
        if (playChime && _soundEnabled.value) {
            SoundNotificationEngine.playSoftChime(viewModelScope)
        }
        viewModelScope.launch {
            delay(3600L)
            if (_toastEvent.value?.id == event.id) {
                _toastEvent.value = null
            }
        }
    }

    fun dismissToast() {
        _toastEvent.value = null
    }

    fun dismissError() {
        _errorBanner.value = null
    }

    fun setAdminMode(mode: AdminExperienceMode, silent: Boolean = false) {
        if (!isSuperAdmin) return
        _adminMode.value = mode
        viewModelScope.launch { sessionStore.saveAdminMode(mode) }
        if (!silent) {
            emitToast(
                title = if (mode == AdminExperienceMode.ADMIN_COMMAND) "Admin Command Active" else "Normal User View",
                subtitle = if (mode == AdminExperienceMode.ADMIN_COMMAND) {
                    "Full studio analytics, Pro Color Studio & approval queue"
                } else {
                    "Client preview active with Admin Direct Download bypass"
                },
                playChime = false
            )
        }
    }

    fun toggleAdminMode() {
        setAdminMode(
            if (_adminMode.value == AdminExperienceMode.ADMIN_COMMAND) {
                AdminExperienceMode.NORMAL_USER_VIEW
            } else {
                AdminExperienceMode.ADMIN_COMMAND
            }
        )
    }

    fun selectFolderTab(tab: String) {
        _selectedFolderTab.value = tab
        viewModelScope.launch { sessionStore.saveSelectedFolderTab(tab) }
    }

    fun toggleSoundEnabled() {
        val next = !_soundEnabled.value
        _soundEnabled.value = next
        viewModelScope.launch { sessionStore.saveSoundEnabled(next) }
        if (next) {
            SoundNotificationEngine.playSoftChime(viewModelScope)
        }
    }

    fun toggleDarkMode(currentlyDark: Boolean) {
        val target = !currentlyDark
        _localDarkOverride.value = target
        viewModelScope.launch {
            repository.updateThemePreference(target)
        }
    }

    suspend fun loadBlobBase64(blobId: String): String? = repository.getPhotoBlobBase64(blobId)

    suspend fun loadOriginalBitmapForEditor(context: Context, photo: VaultPhoto): Bitmap? =
        withContext(Dispatchers.IO) {
            val bytes = LosslessDownloadManager.fetchOriginalBytes(
                context = context,
                photo = photo,
                loadReassembledBytes = { blobId, chunks, onProgress ->
                    repository.loadReassembledBlobBytes(blobId, chunks, onProgress)
                }
            ) ?: return@withContext null
            try {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                var sample = 1
                while ((opts.outWidth / sample) > 2048 || (opts.outHeight / sample) > 2048) {
                    sample *= 2
                }
                BitmapFactory.decodeByteArray(
                    bytes,
                    0,
                    bytes.size,
                    BitmapFactory.Options().apply {
                        inSampleSize = sample
                        inMutable = true
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                )
            } catch (_: Exception) {
                null
            }
        }

    suspend fun resolveCachedVideoFile(context: Context, photo: VaultPhoto): File? =
        LosslessDownloadManager.resolveCachedVideoFile(context, photo) { blobId, chunks, onProgress ->
            repository.loadReassembledBlobBytes(blobId, chunks, onProgress)
        }

    fun setOnlinePresence(online: Boolean) {
        viewModelScope.launch {
            repository.updateGpsAndPresence(online = online)
        }
    }

    suspend fun markOfflineForSignOut() {
        repository.updateGpsAndPresence(online = false)
    }

    fun verifyLoginGps(context: Context) {
        viewModelScope.launch {
            _busyMessage.value = "Verifying live GPS security check..."
            val res = LocationVerificationHelper.fetchVerifiedLocation(context)
            _busyMessage.value = null
            res.onSuccess { loc ->
                repository.updateGpsAndPresence(
                    online = true,
                    lat = loc.lat,
                    lng = loc.lng,
                    locationLabel = loc.label,
                    gpsVerified = true
                )
                _loginGpsChecked.value = true
                emitToast("GPS Verified", "Location confirmed: ${loc.label}", playChime = false)
            }.onFailure { err ->
                _errorBanner.value = err.localizedMessage ?: "GPS verification required to open vault"
            }
        }
    }

    fun completeOnboarding(
        context: Context,
        displayName: String,
        phone: String,
        avatarUri: Uri?,
        lat: Double,
        lng: Double,
        locationLabel: String
    ) {
        viewModelScope.launch {
            _busyMessage.value = "Setting up your private vault..."
            val avatarData = if (avatarUri != null) {
                ExifAndImageProcessor.encodeSmallAssetPngOrJpeg(context, avatarUri, maxPx = 320, preserveAlpha = false)
                    ?.let { "data:image/jpeg;base64,$it" }
            } else {
                currentUserPhotoUrl
            }
            val result = repository.completeClientOnboarding(
                displayName = displayName,
                phone = phone,
                avatarUrl = avatarData,
                lat = lat,
                lng = lng,
                locationLabel = locationLabel
            )
            _busyMessage.value = null
            result.onSuccess {
                _loginGpsChecked.value = true
                emitToast("Welcome to SubhaFrame Studio", "Your private gallery vault is verified & synced.")
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Could not save onboarding profile"
            }
        }
    }

    fun toggleFavorite(photo: VaultPhoto) {
        val alreadyFav = favorites.value.any { it.photoId == photo.id && it.userId == currentUserId }
        val name = userProfile.value?.displayName?.ifBlank { currentUserName } ?: currentUserName
        viewModelScope.launch {
            val res = repository.toggleFavorite(photo, name, alreadyFav)
            res.onSuccess {
                emitToast(
                    title = if (alreadyFav) "Removed from Mood Board" else "Added to Album & Mood Board",
                    subtitle = photo.title,
                    playChime = false
                )
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Unable to update favorite"
            }
        }
    }

    fun submitAlbumSelection(
        albumTitle: String,
        finishStyle: String,
        notes: String,
        selectedPhotos: List<VaultPhoto>,
        onSuccess: () -> Unit
    ) {
        val clientName = userProfile.value?.displayName?.ifBlank { currentUserName } ?: currentUserName
        viewModelScope.launch {
            _busyMessage.value = "Submitting album list to SubhaFrame Studio..."
            val res = repository.submitAlbumSelection(
                clientName = clientName,
                clientEmail = currentUserEmail,
                albumTitle = albumTitle,
                finishStyle = finishStyle,
                notes = notes,
                selectedPhotos = selectedPhotos
            )
            _busyMessage.value = null
            res.onSuccess {
                emitToast("Album Selection Submitted", "${selectedPhotos.size} frames sent to Admin for printing.")
                onSuccess()
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Unable to submit album selection"
            }
        }
    }

    fun exportAlbumPdf(
        context: Context,
        albumTitle: String,
        finishStyle: String,
        notes: String,
        selectedPhotos: List<VaultPhoto>
    ) {
        val clientName = userProfile.value?.displayName?.ifBlank { currentUserName } ?: currentUserName
        viewModelScope.launch {
            _busyMessage.value = "Generating luxury Album Print Sheet PDF..."
            val res = AlbumPdfExporter.exportAlbumSelectionPdf(
                context = context,
                clientName = clientName,
                clientEmail = currentUserEmail,
                albumTitle = albumTitle.ifBlank { "Wedding & Event Album" },
                finishStyle = finishStyle,
                notes = notes,
                selectedPhotos = selectedPhotos
            ) { photo ->
                val bytes = LosslessDownloadManager.fetchOriginalBytes(
                    context = context,
                    photo = photo,
                    loadReassembledBytes = { blobId, chunks, onProgress ->
                        repository.loadReassembledBlobBytes(blobId, chunks, onProgress)
                    }
                )
                if (bytes != null && !photo.isVideoAsset()) {
                    val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                } else null
            }
            _busyMessage.value = null
            res.onSuccess { fileName ->
                emitToast("Album PDF Exported", "Saved to Downloads/SubhaFrameStudio/$fileName")
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "PDF export failed"
            }
        }
    }

    fun requestDownloadAccess(photo: VaultPhoto) {
        val profile = userProfile.value
        val clientName = profile?.displayName?.ifBlank { currentUserName } ?: currentUserName
        viewModelScope.launch {
            val res = repository.submitDownloadAccessRequest(
                photo = photo,
                clientName = clientName,
                clientEmail = currentUserEmail
            )
            res.onSuccess {
                emitToast(
                    title = "Access Requested",
                    subtitle = "Smart Subha has been notified to enable download for \"${photo.title}\"."
                )
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Unable to request download access"
            }
        }
    }

    fun submitEditRequest(photo: VaultPhoto, message: String, onSuccess: () -> Unit) {
        val clientName = userProfile.value?.displayName?.ifBlank { currentUserName } ?: currentUserName
        viewModelScope.launch {
            _busyMessage.value = "Sending retouching request..."
            val res = repository.submitEditRequest(photo, clientName, message)
            _busyMessage.value = null
            res.onSuccess {
                emitToast("Edit Request Sent", "Our studio retoucher has received your notes.")
                onSuccess()
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Could not submit edit request"
            }
        }
    }

    fun downloadSingleOriginal(context: Context, photo: VaultPhoto) {
        viewModelScope.launch {
            _downloadProgress.value = DownloadProgressState(
                photoId = photo.id,
                title = photo.title.ifBlank { "Studio Master" },
                progress = 0.05f,
                statusLabel = "Preparing real-time lossless download..."
            )
            val res = LosslessDownloadManager.downloadSingleOriginal(
                context = context,
                photo = photo,
                loadReassembledBytes = { blobId, chunks, onChunkProgress ->
                    repository.loadReassembledBlobBytes(blobId, chunks, onChunkProgress)
                },
                onProgress = { progress, status ->
                    _downloadProgress.value = DownloadProgressState(
                        photoId = photo.id,
                        title = photo.title.ifBlank { "Studio Master" },
                        progress = progress,
                        statusLabel = status
                    )
                }
            )
            _downloadProgress.value = null
            res.onSuccess { savedPath ->
                val title = if (photo.isVideoAsset()) "Video Saved to Device" else "Saved to Photos Gallery"
                emitToast(title, savedPath)
                StudioSystemNotifier.showStudioNotification(
                    context = appContext,
                    title = title,
                    body = "${photo.title} saved losslessly at $savedPath"
                )
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Real-time download failed"
            }
        }
    }

    // --- ADMIN ACTIONS ---

    fun saveStudioConfig(updated: StudioConfig) {
        viewModelScope.launch {
            val res = repository.saveStudioConfig(updated)
            res.onSuccess {
                emitToast("Studio Config Synced", "Watermark & settings updated live for all clients.")
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Failed to save studio config"
            }
        }
    }

    fun uploadCustomWatermarkPng(context: Context, uri: Uri) {
        viewModelScope.launch {
            _busyMessage.value = "Uploading custom watermark PNG..."
            val b64 = ExifAndImageProcessor.encodeSmallAssetPngOrJpeg(context, uri, maxPx = 420, preserveAlpha = true)
            if (b64 == null) {
                _busyMessage.value = null
                _errorBanner.value = "Unable to decode watermark PNG"
                return@launch
            }
            val updated = studioConfig.value.copy(customWatermarkData = b64)
            val res = repository.saveStudioConfig(updated)
            _busyMessage.value = null
            res.onSuccess {
                emitToast("Custom Watermark Active", "New PNG logo synced live across galleries.")
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Failed to sync watermark PNG"
            }
        }
    }

    fun dismissUploadProgress() {
        _uploadProgress.value = null
    }

    fun uploadBulkMedia(
        context: Context,
        uris: List<Uri>,
        metadata: UploadMetadataConfig
    ) {
        if (uris.isEmpty()) return
        if (metadata.visibility != PhotoVisibility.PUBLIC && metadata.assignedUids.isEmpty()) {
            _errorBanner.value = "Select at least one client or switch audience to All Users before uploading."
            return
        }
        viewModelScope.launch {
            val total = uris.size
            var uploaded = 0
            var failed = 0
            val baseCustomTitle = metadata.customTitle.trim()

            _uploadProgress.value = UploadProgressState(
                totalFiles = total,
                completedFiles = 0,
                failedFiles = 0,
                currentFileIndex = 1,
                currentFileName = "Preparing $total file${if (total > 1) "s" else ""}...",
                overallProgress = 0.02f,
                statusLabel = "0 of $total uploaded • Starting lossless pipeline",
                isFinished = false
            )

            uris.forEachIndexed { index, uri ->
                val itemNum = index + 1
                val resolvedTitle = when {
                    baseCustomTitle.isNotBlank() && total == 1 -> baseCustomTitle
                    baseCustomTitle.isNotBlank() && total > 1 -> "$baseCustomTitle #$itemNum"
                    else -> ""
                }
                val displayName = resolvedTitle.ifBlank { "${metadata.folder.substringBefore(" ")} #$itemNum" }

                _uploadProgress.value = UploadProgressState(
                    totalFiles = total,
                    completedFiles = uploaded,
                    failedFiles = failed,
                    currentFileIndex = itemNum,
                    currentFileName = displayName,
                    overallProgress = ((index.toFloat() + 0.08f) / total.toFloat()).coerceIn(0f, 0.99f),
                    statusLabel = "Reading original file $itemNum of $total...",
                    isFinished = false
                )

                val processed = ExifAndImageProcessor.processLosslessMedia(
                    context = context,
                    uri = uri,
                    fallbackTitle = displayName
                )
                val finalItemName = resolvedTitle.ifBlank { processed.title.ifBlank { displayName } }

                val res = repository.uploadLosslessMedia(
                    processed = processed,
                    folder = metadata.folder,
                    visibility = metadata.visibility,
                    assignedUids = metadata.assignedUids,
                    lockDownload = metadata.lockDownload,
                    priceInr = 0L,
                    proofingMode = metadata.proofingMode,
                    customTitle = resolvedTitle,
                    description = metadata.description,
                    shootInfo = metadata.shootInfo,
                    customTags = metadata.customTags,
                    onChunkProgress = { chunkFraction ->
                        val overall = ((index.toFloat() + 0.15f + (chunkFraction * 0.85f)) / total.toFloat())
                            .coerceIn(0f, 0.99f)
                        _uploadProgress.value = UploadProgressState(
                            totalFiles = total,
                            completedFiles = uploaded,
                            failedFiles = failed,
                            currentFileIndex = itemNum,
                            currentFileName = finalItemName,
                            overallProgress = overall,
                            statusLabel = "Uploaded $uploaded of $total • Syncing \"$finalItemName\" (${(chunkFraction * 100).toInt()}%)",
                            isFinished = false
                        )
                    }
                )
                if (res.isSuccess) {
                    uploaded++
                } else {
                    failed++
                }
                _uploadProgress.value = UploadProgressState(
                    totalFiles = total,
                    completedFiles = uploaded,
                    failedFiles = failed,
                    currentFileIndex = itemNum,
                    currentFileName = finalItemName,
                    overallProgress = (itemNum.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                    statusLabel = "Uploaded $uploaded of $total file${if (total > 1) "s" else ""}",
                    isFinished = false
                )
            }

            _uploadProgress.value = UploadProgressState(
                totalFiles = total,
                completedFiles = uploaded,
                failedFiles = failed,
                currentFileIndex = total,
                currentFileName = if (failed == 0) "All files synced live" else "$uploaded synced • $failed failed",
                overallProgress = 1f,
                statusLabel = if (failed == 0) {
                    "Completed: $uploaded of $total uploaded in full original quality"
                } else {
                    "Finished: $uploaded of $total uploaded ($failed failed)"
                },
                isFinished = true
            )

            if (uploaded > 0) {
                emitToast(
                    "Upload Complete ($uploaded/$total)",
                    "$uploaded full-quality file${if (uploaded > 1) "s" else ""} synced live to client vault."
                )
            } else {
                _errorBanner.value = "Upload failed — verify network connection and try again."
            }
        }
    }

    fun uploadExternalMediaLink(
        title: String,
        url: String,
        isVideo: Boolean,
        metadata: UploadMetadataConfig,
        onSuccess: () -> Unit
    ) {
        if (metadata.visibility != PhotoVisibility.PUBLIC && metadata.assignedUids.isEmpty()) {
            _errorBanner.value = "Select at least one client or switch audience to All Users before linking."
            return
        }
        viewModelScope.launch {
            val resolvedTitle = title.trim().ifBlank { metadata.customTitle.trim() }
            _uploadProgress.value = UploadProgressState(
                totalFiles = 1,
                completedFiles = 0,
                currentFileIndex = 1,
                currentFileName = resolvedTitle.ifBlank { if (isVideo) "4K Studio Film" else "RAW Cloud Master" },
                overallProgress = 0.45f,
                statusLabel = "Linking high-resolution cloud master...",
                isFinished = false
            )
            val res = repository.uploadExternalMediaLink(
                title = resolvedTitle,
                mediaUrl = url,
                isVideo = isVideo,
                folder = metadata.folder,
                visibility = metadata.visibility,
                assignedUids = metadata.assignedUids,
                lockDownload = metadata.lockDownload,
                priceInr = 0L,
                description = metadata.description,
                shootInfo = metadata.shootInfo,
                customTags = metadata.customTags
            )
            res.onSuccess {
                _uploadProgress.value = UploadProgressState(
                    totalFiles = 1,
                    completedFiles = 1,
                    currentFileIndex = 1,
                    currentFileName = resolvedTitle.ifBlank { "Unlimited 4K/RAW Master" },
                    overallProgress = 1f,
                    statusLabel = "Completed: 1 of 1 linked live to vault",
                    isFinished = true
                )
                emitToast("Cloud Master Linked", "${resolvedTitle.ifBlank { "Unlimited 4K/RAW Master" }} is live in vault.")
                onSuccess()
            }.onFailure {
                _uploadProgress.value = null
                _errorBanner.value = it.localizedMessage ?: "Failed to link media URL"
            }
        }
    }

    fun publishProGradedEdit(photo: VaultPhoto, gradedBytes: ByteArray, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _busyMessage.value = "Publishing Pro Color Grade to client vault..."
            val res = repository.publishGradedPhotoEdit(photo, gradedBytes)
            _busyMessage.value = null
            res.onSuccess {
                emitToast("Color Grade Published", "Before / After slider is now live on \"${photo.title}\".")
                onSuccess()
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Failed to publish graded photo"
            }
        }
    }

    fun saveGradedPhotoToDownloads(context: Context, photoTitle: String, gradedBytes: ByteArray) {
        viewModelScope.launch {
            _busyMessage.value = "Saving color-graded master to Device Gallery..."
            val safe = photoTitle.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(36)
            val fileName = "SubhaFrame_ProGrade_${safe}_${System.currentTimeMillis() % 10000}.jpg"
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    LosslessDownloadManager.saveMediaToDeviceGallery(
                        context = context,
                        fileName = fileName,
                        mimeType = "image/jpeg",
                        isVideo = false,
                        bytes = gradedBytes
                    )
                }
            }
            _busyMessage.value = null
            result.onSuccess { savedPath ->
                emitToast("Graded Master Saved", savedPath)
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Failed to save graded photo"
            }
        }
    }

    fun togglePhotoLock(photo: VaultPhoto) {
        viewModelScope.launch {
            val res = repository.togglePhotoDownloadLock(photo.id, !photo.allowDownload)
            res.onSuccess {
                emitToast(
                    title = if (!photo.allowDownload) "Download Turned ON" else "Download Turned OFF",
                    subtitle = photo.title,
                    playChime = false
                )
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Could not toggle download setting"
            }
        }
    }

    fun deletePhoto(photo: VaultPhoto) {
        viewModelScope.launch {
            _busyMessage.value = "Deleting media & binary chunks..."
            val res = repository.deletePhotoAndBlobs(photo.id)
            _busyMessage.value = null
            res.onSuccess {
                emitToast("Media Permanently Deleted", photo.title, playChime = false)
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Failed to delete media"
            }
        }
    }

    fun updateAlbumSubmissionStatus(submission: AlbumSubmission, newStatus: String) {
        viewModelScope.launch {
            val res = repository.updateAlbumSubmissionStatus(submission.id, newStatus)
            res.onSuccess {
                emitToast("Album Status Updated", "${submission.albumTitle} → ${newStatus.replace("_", " ")}", playChime = false)
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Could not update album status"
            }
        }
    }

    fun reviewUnlockRequest(request: UnlockRequest, approve: Boolean) {
        viewModelScope.launch {
            val res = repository.reviewUnlockRequest(request, approve)
            res.onSuccess {
                emitToast(
                    title = if (approve) "Download Enabled" else "Request Declined",
                    subtitle = "${request.clientName} • ${request.photoTitle}"
                )
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Unable to process download request"
            }
        }
    }

    fun resolveEditRequest(context: Context, request: EditRequest, editedUri: Uri?) {
        val photo = photos.value.firstOrNull { it.id == request.photoId }
        if (photo == null) {
            _errorBanner.value = "Original photo no longer exists."
            return
        }
        viewModelScope.launch {
            _busyMessage.value = if (editedUri != null) "Uploading re-edited version..." else "Marking edit resolved..."
            val processed = if (editedUri != null) {
                ExifAndImageProcessor.processLosslessMedia(context, editedUri, "${photo.title} (Edited)")
            } else null
            val res = repository.resolveEditRequestWithEditedPhoto(
                request = request,
                targetPhoto = photo,
                editedProcessed = processed,
                adminNote = if (processed != null) "Re-edited version uploaded for Before/After review." else "Edit completed."
            )
            _busyMessage.value = null
            res.onSuccess {
                emitToast("Edit Request Resolved", "${request.clientName} notified with Before / After update.")
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Failed to resolve edit request"
            }
        }
    }

    fun sendStudioNotification(
        title: String,
        message: String,
        scope: NotificationTargetScope,
        targetUids: List<String>,
        isUrgent: Boolean,
        onSuccess: () -> Unit
    ) {
        val sender = userProfile.value?.displayName?.ifBlank { StudioConstants.BRAND_TRADEMARK }
            ?: StudioConstants.BRAND_TRADEMARK
        viewModelScope.launch {
            _busyMessage.value = "Sending live studio notification..."
            val res = repository.sendStudioNotification(
                title = title,
                message = message,
                targetScope = scope,
                targetUids = targetUids,
                senderName = sender,
                isUrgent = isUrgent
            )
            _busyMessage.value = null
            res.onSuccess {
                val audience = when (scope) {
                    NotificationTargetScope.ALL -> "all users"
                    NotificationTargetScope.SPECIFIC -> "selected client"
                    NotificationTargetScope.MULTI -> "${targetUids.size} selected clients"
                }
                emitToast("Notification Pushed Live", "Delivered in real time to $audience.")
                onSuccess()
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Failed to send studio notification"
            }
        }
    }

    fun deleteStudioNotification(notification: StudioNotification) {
        viewModelScope.launch {
            val res = repository.deleteStudioNotification(notification.id)
            res.onSuccess {
                emitToast("Notification Removed", notification.title, playChime = false)
            }.onFailure {
                _errorBanner.value = it.localizedMessage ?: "Could not delete notification"
            }
        }
    }

    private companion object {
        const val TAG = "StudioViewModel"
    }
}
