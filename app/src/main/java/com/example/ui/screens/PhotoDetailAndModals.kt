package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.StudioConfig
import com.example.data.VaultPhoto
import com.example.ui.components.BeforeAfterComparisonSlider
import com.example.ui.components.FloatingGlassCard
import com.example.ui.components.MagneticActionButton
import com.example.ui.components.StudioAsyncPhoto
import com.example.ui.components.WatermarkOverlay
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepNavyTeal
import com.example.ui.theme.LocalStudioColors
import com.example.util.LocationVerificationHelper
import com.example.util.SoundNotificationEngine
import kotlinx.coroutines.delay

/**
 * Fullscreen Luxury Lightbox with pinch-zoom, EXIF camera specs,
 * interactive Before / After comparison slider, Pro Color Studio entry, and unlock / download actions.
 */
@Composable
fun PhotoLightboxDialog(
    photo: VaultPhoto,
    studioConfig: StudioConfig,
    isFavorited: Boolean,
    isSuperAdminBypass: Boolean,
    loadBlobBase64: suspend (String) -> String?,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRequestUnlock: () -> Unit,
    onRequestEdit: () -> Unit,
    onDownloadOriginal: () -> Unit,
    onOpenProEditor: (() -> Unit)? = null
) {
    BackHandler(onBack = onDismiss)
    val studioColors = LocalStudioColors.current
    var showCompareSlider by remember(photo.id) { mutableStateOf(photo.hasEditedVersion && photo.editedImageSource.isNotBlank()) }
    var zoomScale by remember(photo.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(photo.id) { mutableStateOf(Offset.Zero) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (zoomScale * zoomChange).coerceIn(1f, 3.5f)
        zoomScale = nextScale
        panOffset = if (nextScale > 1.02f) {
            Offset(
                x = (panOffset.x + panChange.x).coerceIn(-350f, 350f),
                y = (panOffset.y + panChange.y).coerceIn(-350f, 350f)
            )
        } else Offset.Zero
    }

    val unlockPrice = if (photo.priceInr > 0) photo.priceInr else studioConfig.pricePerPhoto

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF5080B10))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = photo.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${photo.folder} • ${photo.widthPx}×${photo.heightPx} • ${photo.fileSizeLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                    if (photo.hasEditedVersion && photo.editedImageSource.isNotBlank()) {
                        Surface(
                            onClick = { showCompareSlider = !showCompareSlider },
                            shape = RoundedCornerShape(50.dp),
                            color = if (showCompareSlider) ChampagneGold else Color.White.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("lightbox_toggle_compare")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Compare,
                                    contentDescription = "Toggle Before / After slider",
                                    tint = if (showCompareSlider) Color.Black else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Before/After",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (showCompareSlider) Color.Black else Color.White
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .testTag("lightbox_close_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close lightbox", tint = Color.White)
                    }
                }

                // Image Viewport (Before/After Slider OR Pinch-Zoomable Frame)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.78f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF111827))
                ) {
                    if (showCompareSlider && photo.hasEditedVersion && photo.editedImageSource.isNotBlank()) {
                        BeforeAfterComparisonSlider(
                            beforeSource = photo.thumbnailSource.ifBlank { photo.imageSource },
                            afterSource = photo.editedImageSource,
                            loadBlobBase64 = loadBlobBase64,
                            watermarkConfig = studioConfig,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .transformable(state = transformState)
                                .graphicsLayer {
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    translationX = panOffset.x
                                    translationY = panOffset.y
                                }
                        ) {
                            StudioAsyncPhoto(
                                imageSource = photo.displayPreviewSource(),
                                contentDescription = photo.title,
                                loadBlobBase64 = loadBlobBase64,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                            WatermarkOverlay(
                                config = studioConfig,
                                proofingModeOverride = photo.proofingMode
                            )
                        }
                    }
                }

                // EXIF Camera Badge Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF111827),
                    border = BorderStroke(1.dp, Color(0xFF263042)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ChampagneGold.copy(alpha = 0.18f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier
                                    .padding(10.dp)
                                    .size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "EXIF CAMERA SPECIFICATIONS",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                            Text(
                                text = "${photo.exifCamera} • ${photo.exifLens}",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Aperture ${photo.exifAperture}  •  Shutter ${photo.exifShutter}  •  ${photo.exifIso}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }

                // Quick Actions Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MagneticActionButton(
                        text = if (isFavorited) "In Album" else "Add to Album",
                        icon = if (isFavorited) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        containerColor = if (isFavorited) studioColors.heartRed else Color(0xFF1E293B),
                        contentColor = Color.White,
                        shimmerEnabled = false,
                        testTagName = "lightbox_favorite_button",
                        modifier = Modifier.weight(1f),
                        onClick = onToggleFavorite
                    )
                    MagneticActionButton(
                        text = "Need Edit",
                        icon = Icons.Rounded.Edit,
                        containerColor = Color(0xFF1E293B),
                        contentColor = Color.White,
                        shimmerEnabled = false,
                        testTagName = "lightbox_need_edit_button",
                        modifier = Modifier.weight(1f),
                        onClick = onRequestEdit
                    )
                }

                // Admin Pro Color Grading Studio shortcut
                if (isSuperAdminBypass && !photo.isVideoAsset() && onOpenProEditor != null) {
                    MagneticActionButton(
                        text = "Open in Pro Color Grading Studio",
                        icon = Icons.Rounded.Palette,
                        containerColor = Color(0xFF1C2738),
                        contentColor = ChampagneGold,
                        borderColor = ChampagneGold.copy(alpha = 0.55f),
                        testTagName = "lightbox_pro_editor_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onOpenProEditor
                    )
                }

                // Primary Download / Razorpay Unlock CTA
                if (!photo.allowDownload) {
                    MagneticActionButton(
                        text = "Pay ₹$unlockPrice to Smart Subha To Download This",
                        icon = Icons.Rounded.Lock,
                        containerColor = Color(0xFF2B2418),
                        contentColor = Color(0xFFF9F2E4),
                        borderColor = ChampagneGold,
                        testTagName = "lightbox_pay_unlock_button",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        onClick = onRequestUnlock
                    )
                    if (isSuperAdminBypass) {
                        MagneticActionButton(
                            text = "Admin: Download Free (Lossless Bypass)",
                            icon = Icons.Rounded.AutoAwesome,
                            containerColor = DeepNavyTeal,
                            contentColor = Color.White,
                            testTagName = "lightbox_admin_free_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onDownloadOriginal
                        )
                    }
                } else {
                    MagneticActionButton(
                        text = "Download Original (100% Lossless)",
                        icon = Icons.Rounded.Download,
                        containerColor = DeepNavyTeal,
                        contentColor = Color.White,
                        testTagName = "lightbox_download_original_button",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        onClick = onDownloadOriginal
                    )
                }
            }
        }
    }
}

private fun launchUpiOrExternalIntent(context: Context, url: String): Boolean {
    return try {
        val intent = if (url.startsWith("intent://")) {
            Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
        } else {
            Intent(Intent.ACTION_VIEW, Uri.parse(url))
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(Intent.createChooser(intent, "Complete UPI Payment").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: Exception) {
        try {
            val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
            true
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * Return-Safe UPI & Razorpay Checkout Modal.
 * Launches embedded Razorpay WebView that hands off `upi://`, `tez://`, `phonepe://`, `paytmmp://`,
 * and `intent://` links cleanly to external UPI apps and returns seamlessly back to this modal.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RazorpayUnlockModal(
    photo: VaultPhoto,
    studioConfig: StudioConfig,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitTransactionId: (String) -> Unit
) {
    val context = LocalContext.current
    val price = if (photo.priceInr > 0) photo.priceInr else studioConfig.pricePerPhoto
    val baseUrl = studioConfig.razorpayBaseUrl.trimEnd('/')
    val paymentUrl = "$baseUrl/$price"

    var txnId by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    var showEmbeddedRazorpay by remember { mutableStateOf(false) }
    var launchedUpiAppNotice by remember { mutableStateOf(false) }
    var webProgress by remember { mutableIntStateOf(0) }

    BackHandler {
        if (showEmbeddedRazorpay) {
            showEmbeddedRazorpay = false
        } else {
            onDismiss()
        }
    }

    if (showEmbeddedRazorpay) {
        Dialog(
            onDismissRequest = { showEmbeddedRazorpay = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Surface(color = Color(0xFF0D1114), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                    ) {
                        IconButton(onClick = { showEmbeddedRazorpay = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Back to Transaction ID", tint = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Smart Subha Razorpay UPI (₹$price)", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("Opens GPay / PhonePe / Paytm & returns here automatically", style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
                        }
                        TextButton(onClick = { showEmbeddedRazorpay = false }) {
                            Text("Done / Enter ID", color = ChampagneGold)
                        }
                    }
                }
                if (webProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { webProgress / 100f },
                        color = ChampagneGold,
                        modifier = Modifier.fillMaxWidth().height(3.dp)
                    )
                }
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.javaScriptCanOpenWindowsAutomatically = true
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    webProgress = newProgress
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val target = request?.url?.toString() ?: return false
                                    val lower = target.lowercase()
                                    val isUpiOrIntent = lower.startsWith("upi://") ||
                                        lower.startsWith("tez://") ||
                                        lower.startsWith("gpay://") ||
                                        lower.startsWith("phonepe://") ||
                                        lower.startsWith("paytmmp://") ||
                                        lower.startsWith("bhim://") ||
                                        lower.startsWith("credpay://") ||
                                        lower.startsWith("intent://")
                                    if (isUpiOrIntent) {
                                        launchedUpiAppNotice = true
                                        launchUpiOrExternalIntent(ctx, target)
                                        // Return straight to the TXN ID entry screen once the user comes back
                                        showEmbeddedRazorpay = false
                                        return true
                                    }
                                    return false
                                }
                            }
                            loadUrl(paymentUrl)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
            }
        }
        return
    }

    Dialog(onDismissRequest = onDismiss) {
        FloatingGlassCard(
            cornerRadius = 24.dp,
            enableTilt = false,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Unlock Lossless Original",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = photo.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close modal")
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Step 1: Pay ₹$price via UPI / Razorpay",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Opens GPay, PhonePe, Paytm or BHIM smoothly and returns you right back to this screen to submit your Payment / UTR ID.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (launchedUpiAppNotice) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LocalStudioColors.current.liveGreenContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Welcome back from your UPI app! Paste your Razorpay Payment ID or UPI UTR below for instant unlock.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                MagneticActionButton(
                    text = "Pay ₹$price with UPI Apps (In-App)",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    containerColor = DeepNavyTeal,
                    contentColor = Color.White,
                    testTagName = "razorpay_pay_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    onClick = { showEmbeddedRazorpay = true }
                )

                TextButton(
                    onClick = {
                        launchedUpiAppNotice = true
                        LocationVerificationHelper.openExternalUrl(context, paymentUrl)
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Or open checkout in external browser")
                }

                OutlinedTextField(
                    value = txnId,
                    onValueChange = { txnId = it; inputError = null },
                    label = { Text("Step 2: Razorpay / UPI Payment ID") },
                    placeholder = { Text("e.g., pay_Qx92Lm78 or 12-digit UTR") },
                    leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("razorpay_txn_input")
                )

                if (!inputError.isNullOrBlank()) {
                    Text(
                        text = inputError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                MagneticActionButton(
                    text = if (isBusy) "Submitting..." else "Submit Instant Unlock Request",
                    testTagName = "razorpay_submit_unlock_button",
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    onClick = {
                        if (txnId.trim().length < 3) {
                            inputError = "Please enter your Razorpay Payment / UPI UTR ID."
                        } else {
                            onSubmitTransactionId(txnId.trim())
                        }
                    }
                )
            }
        }
    }
}

/**
 * Custom "Need Edit" Retouching Request Modal.
 */
@Composable
fun NeedEditRequestModal(
    photo: VaultPhoto,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitEdit: (String) -> Unit
) {
    var message by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Request Retouching Edit",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Describe the adjustments you want for \"${photo.title}\". Once Smart Subha publishes the color-graded frame, you can compare Before & After live.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it; err = null },
                    label = { Text("Retouching instructions") },
                    placeholder = { Text("e.g., Remove background person & warm up golden highlights") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("need_edit_message_input")
                )
                if (!err.isNullOrBlank()) {
                    Text(
                        text = err!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            MagneticActionButton(
                text = if (isBusy) "Sending..." else "Send Request",
                testTagName = "need_edit_submit_button",
                enabled = !isBusy,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                onClick = {
                    if (message.trim().length < 3) {
                        err = "Please describe your edit (at least 3 characters)."
                    } else {
                        onSubmitEdit(message.trim())
                    }
                }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Cinematic Fullscreen Ken Burns Slideshow with ambient background music toggle.
 */
@Composable
fun CinematicSlideshowDialog(
    photos: List<VaultPhoto>,
    studioConfig: StudioConfig,
    loadBlobBase64: suspend (String) -> String?,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val slideFrames = remember(photos) { photos.filter { !it.isVideoAsset() } }
    if (slideFrames.isEmpty()) {
        onDismiss()
        return
    }
    val scope = rememberCoroutineScope()
    var currentIndex by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(true) }
    var musicEnabled by remember { mutableStateOf(true) }

    DisposableEffect(musicEnabled) {
        if (musicEnabled) {
            SoundNotificationEngine.startAmbientPad(scope)
        } else {
            SoundNotificationEngine.stopAmbientPad()
        }
        onDispose {
            SoundNotificationEngine.stopAmbientPad()
        }
    }

    LaunchedEffect(isPlaying, currentIndex, slideFrames.size) {
        if (isPlaying && slideFrames.size > 1) {
            delay(4800L)
            currentIndex = (currentIndex + 1) % slideFrames.size
        }
    }

    val kenBurns = rememberInfiniteTransition(label = "ken_burns")
    val kbScale by kenBurns.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kb_scale"
    )
    val kbPanX by kenBurns.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "kb_pan_x"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF05070B))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val activePhoto = slideFrames[currentIndex.coerceIn(0, slideFrames.lastIndex)]

            AnimatedContent(
                targetState = activePhoto,
                transitionSpec = { fadeIn(tween(800)) togetherWith fadeOut(tween(800)) },
                label = "slideshow_frame"
            ) { frame ->
                Box(modifier = Modifier.fillMaxSize()) {
                    StudioAsyncPhoto(
                        imageSource = frame.displayPreviewSource(),
                        contentDescription = frame.title,
                        loadBlobBase64 = loadBlobBase64,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = kbScale
                                scaleY = kbScale
                                translationX = kbPanX
                            }
                    )
                    WatermarkOverlay(
                        config = studioConfig,
                        proofingModeOverride = false
                    )
                }
            }

            // Top Cinema Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color(0x88080B10))
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = activePhoto.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Frame ${currentIndex + 1} of ${slideFrames.size} • ${activePhoto.exifCamera}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold
                    )
                }
                IconButton(
                    onClick = { musicEnabled = !musicEnabled },
                    modifier = Modifier.testTag("slideshow_music_toggle")
                ) {
                    Icon(
                        imageVector = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                        contentDescription = if (musicEnabled) "Mute ambient music" else "Play ambient music",
                        tint = if (musicEnabled) ChampagneGold else Color.White.copy(alpha = 0.6f)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("slideshow_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close slideshow", tint = Color.White)
                }
            }

            // Bottom Cinema Controls
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = Color(0xB3111827),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    IconButton(
                        onClick = {
                            currentIndex = if (currentIndex == 0) slideFrames.lastIndex else currentIndex - 1
                        }
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous frame", tint = Color.White)
                    }
                    Surface(
                        onClick = { isPlaying = !isPlaying },
                        shape = CircleShape,
                        color = ChampagneGold,
                        modifier = Modifier
                            .size(46.dp)
                            .testTag("slideshow_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause slideshow" else "Play slideshow",
                                tint = Color(0xFF080B10)
                            )
                        }
                    }
                    IconButton(
                        onClick = { currentIndex = (currentIndex + 1) % slideFrames.size }
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next frame", tint = Color.White)
                    }
                }
            }
        }
    }
}
