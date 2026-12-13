package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.AlbumSubmission
import com.example.data.StudioConfig
import com.example.data.StudioConstants
import com.example.data.VaultPhoto
import com.example.ui.components.CircularStudioLogo
import com.example.ui.components.FloatingGlassCard
import com.example.ui.components.MagneticActionButton
import com.example.ui.components.StudioAsyncPhoto
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepNavyTeal
import com.example.ui.theme.LocalStudioColors
import com.example.util.AlbumPdfExporter
import com.example.util.LocationVerificationHelper
import java.io.File

/**
 * Embedded In-App Portfolio Browser ("Meet SMART SUBHA" -> https://smartsubha.ai.studio).
 * Pressing Back navigates WebView history first before returning to the app.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun PortfolioInAppBrowserDialog(
    url: String = StudioConstants.PORTFOLIO_URL,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var pageTitle by remember { mutableStateOf("Meet SMART SUBHA") }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Surface(
                color = Color(0xFF0D1114),
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("portfolio_browser_close")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close Portfolio Browser", tint = Color.White)
                    }
                    CircularStudioLogo(size = 32.dp)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pageTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "smartsubha.ai.studio • ${StudioConstants.BRAND_TRADEMARK}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ChampagneGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        enabled = canGoBack,
                        onClick = { webViewRef?.goBack() }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = if (canGoBack) Color.White else Color.White.copy(alpha = 0.3f)
                        )
                    }
                    IconButton(
                        enabled = canGoForward,
                        onClick = { webViewRef?.goForward() }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Forward",
                            tint = if (canGoForward) Color.White else Color.White.copy(alpha = 0.3f)
                        )
                    }
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reload", tint = Color.White)
                    }
                    IconButton(
                        onClick = { LocationVerificationHelper.openExternalUrl(context, url) }
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = "Open in external browser", tint = ChampagneGold)
                    }
                }
            }

            if (loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    color = ChampagneGold,
                    modifier = Modifier.fillMaxWidth().height(3.dp)
                )
            }

            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                loadProgress = newProgress
                            }
                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                if (!title.isNullOrBlank()) pageTitle = title
                            }
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                val target = request?.url?.toString() ?: return false
                                return if (target.startsWith("http://") || target.startsWith("https://")) {
                                    false
                                } else {
                                    LocationVerificationHelper.openExternalUrl(ctx, target)
                                    true
                                }
                            }

                            override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                                canGoBack = view?.canGoBack() == true
                                canGoForward = view?.canGoForward() == true
                            }
                        }
                        loadUrl(url)
                        webViewRef = this
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
    }
}

/**
 * Dedicated 'Album Selection & Mood Board' Tab inside the Client Vault.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlbumMoodBoardSection(
    favoritedPhotos: List<VaultPhoto>,
    submissions: List<AlbumSubmission>,
    clientName: String,
    loadBlobBase64: suspend (String) -> String?,
    onPhotoClick: (VaultPhoto) -> Unit,
    onRemoveFavorite: (VaultPhoto) -> Unit,
    onExportPdf: (albumTitle: String, finishStyle: String, notes: String) -> Unit,
    onSubmitToAdmin: (albumTitle: String, finishStyle: String, notes: String, onDone: () -> Unit) -> Unit
) {
    val context = LocalContext.current
    val studioColors = LocalStudioColors.current

    var albumTitle by remember { mutableStateOf("Wedding & Event Fine Art Album") }
    var selectedFinish by remember { mutableStateOf(StudioConstants.ALBUM_FINISH_STYLES.first()) }
    var printNotes by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 146.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Curated Header & Export Controls
        item(key = "moodboard_controls") {
            FloatingGlassCard(cornerRadius = 22.dp, enableTilt = false) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = studioColors.heartRed.copy(alpha = 0.14f)) {
                            Icon(
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = studioColors.heartRed,
                                modifier = Modifier.padding(9.dp).size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Album Selection & Mood Board",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${favoritedPhotos.size} heart-favorited frames curated for luxury printing",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = albumTitle,
                        onValueChange = { albumTitle = it },
                        label = { Text("Album / Event Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("moodboard_title_input")
                    )

                    Text("Luxury Print Finish", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StudioConstants.ALBUM_FINISH_STYLES.forEach { style ->
                            FilterChip(
                                selected = selectedFinish == style,
                                onClick = { selectedFinish = style },
                                label = { Text(style) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = printNotes,
                        onValueChange = { printNotes = it },
                        label = { Text("Cover Embossing / Layout Notes (Optional)") },
                        placeholder = { Text("e.g., Gold foil couple initials on cover, spread #1 bridal portrait") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("moodboard_notes_input")
                    )

                    // Export PDF & Share Text Summary
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MagneticActionButton(
                            text = "Export PDF",
                            icon = Icons.Rounded.PictureAsPdf,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shimmerEnabled = false,
                            enabled = favoritedPhotos.isNotEmpty(),
                            testTagName = "moodboard_export_pdf_button",
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                            modifier = Modifier.weight(1f),
                            onClick = { onExportPdf(albumTitle, selectedFinish, printNotes) }
                        )
                        MagneticActionButton(
                            text = "Text Summary",
                            icon = Icons.Rounded.Share,
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            shimmerEnabled = false,
                            enabled = favoritedPhotos.isNotEmpty(),
                            testTagName = "moodboard_share_text_button",
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val txt = AlbumPdfExporter.buildTextSummary(
                                    clientName = clientName,
                                    albumTitle = albumTitle.ifBlank { "Wedding & Event Album" },
                                    finishStyle = selectedFinish,
                                    notes = printNotes,
                                    photos = favoritedPhotos
                                )
                                AlbumPdfExporter.shareTextSummary(context, txt)
                            }
                        )
                    }

                    MagneticActionButton(
                        text = "Submit Final Album List to Admin",
                        icon = Icons.Rounded.Send,
                        containerColor = DeepNavyTeal,
                        contentColor = Color.White,
                        borderColor = ChampagneGold.copy(alpha = 0.7f),
                        enabled = favoritedPhotos.isNotEmpty(),
                        testTagName = "moodboard_submit_admin_button",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        onClick = {
                            onSubmitToAdmin(albumTitle, selectedFinish, printNotes) {
                                printNotes = ""
                            }
                        }
                    )
                }
            }
        }

        // Visual Mood Board Grid (2-column pairs)
        if (favoritedPhotos.isEmpty()) {
            item(key = "moodboard_empty") {
                FloatingGlassCard(cornerRadius = 20.dp, enableTilt = false) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp)
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(34.dp)
                        )
                        Text("Your Mood Board Is Empty", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Tap the heart icon on your favorite frames in the gallery to curate your wedding or event album here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            val paired = favoritedPhotos.chunked(2)
            items(paired, key = { pair -> pair.joinToString("_") { it.id } }) { rowPhotos ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    rowPhotos.forEach { photo ->
                        FloatingGlassCard(
                            cornerRadius = 16.dp,
                            enableTilt = true,
                            onClick = { onPhotoClick(photo) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.85f)
                                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                                ) {
                                    StudioAsyncPhoto(
                                        imageSource = photo.displayPreviewSource(),
                                        contentDescription = photo.title,
                                        loadBlobBase64 = loadBlobBase64,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        onClick = { onRemoveFavorite(photo) },
                                        shape = CircleShape,
                                        color = Color(0xB3111827),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(32.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Favorite,
                                                contentDescription = "Remove from mood board",
                                                tint = studioColors.heartRed,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = photo.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${photo.folder} • ${photo.exifCamera}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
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

        // Submitted Album Orders Status History
        if (submissions.isNotEmpty()) {
            item(key = "submissions_history") {
                FloatingGlassCard(cornerRadius = 20.dp, enableTilt = false) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Submitted Print Lists (${submissions.size})", style = MaterialTheme.typography.titleMedium)
                        submissions.forEach { sub ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = studioColors.liveGreen,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(sub.albumTitle, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${sub.photoCount} frames • ${sub.finishStyle}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = sub.status.replace("_", " "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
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

/**
 * Fullscreen Lossless Client Video Player supporting multi-chunk cached videos & 4K HTTPS URLs.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LosslessVideoPlayerDialog(
    photo: VaultPhoto,
    studioConfig: StudioConfig,
    isSuperAdminBypass: Boolean,
    resolveVideoFile: suspend (VaultPhoto) -> File?,
    onDismiss: () -> Unit,
    onRequestUnlock: () -> Unit,
    onDownloadOriginal: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    var videoUri by remember(photo.id) { mutableStateOf<Uri?>(null) }
    var isLoading by remember(photo.id) { mutableStateOf(true) }
    var loadError by remember(photo.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(photo.id) {
        isLoading = true
        loadError = null
        if (photo.imageSource.startsWith("http://") || photo.imageSource.startsWith("https://")) {
            videoUri = Uri.parse(photo.imageSource)
        } else {
            val file = resolveVideoFile(photo)
            if (file != null) {
                videoUri = Uri.fromFile(file)
            } else {
                loadError = "Unable to stream or cache lossless video. Check your network connection."
            }
        }
        isLoading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF05070B))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E131B))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(Icons.Rounded.Videocam, contentDescription = null, tint = ChampagneGold)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(photo.title, style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                    Text(
                        text = "${photo.videoDurationLabel.ifBlank { "Lossless" }} • ${photo.fileSizeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("video_player_close")) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close video", tint = Color.White)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoading -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = ChampagneGold)
                            Spacer(Modifier.height(10.dp))
                            Text("Preparing lossless video stream...", color = Color.White.copy(alpha = 0.8f))
                        }
                    }
                    loadError != null -> {
                        Text(loadError!!, color = Color.White, modifier = Modifier.padding(24.dp))
                    }
                    videoUri != null -> {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setVideoURI(videoUri)
                                    setOnPreparedListener { mp ->
                                        mp.isLooping = false
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E131B))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (photo.shootInfo.isNotBlank() || photo.description.isNotBlank() || photo.customTags.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF111115),
                        border = BorderStroke(1.dp, Color(0xFF25252E)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("video_custom_metadata_card")
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            if (photo.shootInfo.isNotBlank()) {
                                Text(
                                    text = photo.shootInfo,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (photo.description.isNotBlank()) {
                                Text(
                                    text = photo.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (photo.customTags.isNotBlank()) {
                                val tags = remember(photo.customTags) {
                                    photo.customTags.split(",", "|", "\n").map { it.trim() }.filter { it.isNotBlank() }
                                }
                                if (tags.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        tags.forEach { tag ->
                                            Surface(
                                                shape = RoundedCornerShape(50.dp),
                                                color = Color(0xFF1B1B22),
                                                border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.35f))
                                            ) {
                                                Text(
                                                    text = tag,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ChampagneGold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (!photo.allowDownload) {
                    MagneticActionButton(
                        text = "Downloads Off • Request Access",
                        containerColor = Color(0xFF2B2418),
                        contentColor = Color(0xFFF9F2E4),
                        borderColor = ChampagneGold,
                        testTagName = "video_request_access_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onRequestUnlock
                    )
                    if (isSuperAdminBypass) {
                        MagneticActionButton(
                            text = "Admin: Download Lossless Video",
                            icon = Icons.Rounded.Download,
                            containerColor = DeepNavyTeal,
                            contentColor = Color.White,
                            testTagName = "video_admin_download_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onDownloadOriginal
                        )
                    }
                } else {
                    MagneticActionButton(
                        text = "Download Lossless Video Original",
                        icon = Icons.Rounded.Download,
                        containerColor = DeepNavyTeal,
                        contentColor = Color.White,
                        testTagName = "video_download_original_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onDownloadOriginal
                    )
                }
            }
        }
    }
}
