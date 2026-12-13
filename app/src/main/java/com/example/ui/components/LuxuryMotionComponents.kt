package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.DownloadProgressState
import com.example.data.StudioConfig
import com.example.data.StudioConstants
import com.example.data.StudioNotification
import com.example.data.StudioToastEvent
import com.example.ui.theme.CinzelHeritageFamily
import com.example.ui.theme.DiyaGold
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Signature naux.party atmospheric darkroom backdrop — pitch obsidian canvas
 * with a soft subtle top-center ambient violet/volt halo and zero visual clutter.
 */
@Composable
fun StudioLuxuryBackdrop(
    modifier: Modifier = Modifier,
    showMandala: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val studioColors = LocalStudioColors.current
    val bg = MaterialTheme.colorScheme.background
    val primaryGlow = if (studioColors.isDark) studioColors.sindoorAccent else studioColors.goldAccent
    val secondaryGlow = studioColors.goldAccent

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
            .drawBehind {
                val topCenter = Offset(size.width * 0.5f, -size.height * 0.05f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryGlow.copy(alpha = if (studioColors.isDark) 0.14f else 0.05f),
                            Color.Transparent
                        ),
                        center = topCenter,
                        radius = size.minDimension * 0.95f
                    ),
                    radius = size.minDimension * 0.95f,
                    center = topCenter
                )
                if (studioColors.isDark) {
                    val cornerGlow = Offset(size.width * 0.88f, size.height * 0.14f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                secondaryGlow.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = cornerGlow,
                            radius = size.minDimension * 0.55f
                        ),
                        radius = size.minDimension * 0.55f,
                        center = cornerGlow
                    )
                }
            },
        content = content
    )
}

/**
 * Minimalist naux.party geometric studio sound/lens wave rings overlay for dark hero panels.
 */
@Composable
fun SharodiyaLotusWatermarkCanvas(
    tint: Color = DiyaGold,
    alpha: Float = 0.10f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width * 0.90f, size.height * 0.50f)
        val r = size.minDimension * 0.85f
        val lineColor = tint.copy(alpha = alpha)
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f)
        drawCircle(color = lineColor, radius = r, center = c, style = stroke)
        drawCircle(color = lineColor.copy(alpha = alpha * 0.7f), radius = r * 0.66f, center = c, style = stroke)
        drawCircle(color = lineColor.copy(alpha = alpha * 0.45f), radius = r * 0.34f, center = c, style = stroke)
    }
}

/**
 * Minimal naux.party hairline divider with subtle center dot.
 */
@Composable
fun SharodiyaAlponaDivider(
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.outlineVariant
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(accentColor.copy(alpha = 0.7f))
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .size(4.dp)
                .clip(CircleShape)
                .background(LocalStudioColors.current.goldAccent.copy(alpha = 0.8f))
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(accentColor.copy(alpha = 0.7f))
        )
    }
}

/**
 * Sleek naux.party matte carbon surface card with razor-crisp 1dp hairline border
 * and subtle spring tactile press feedback.
 */
@Composable
fun FloatingGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    enableTilt: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val studioColors = LocalStudioColors.current
    var isPressed by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "card_scale"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val borderColor = if (isPressed) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = shape,
        color = surfaceColor,
        shadowElevation = if (studioColors.isDark) 0.dp else 2.dp,
        tonalElevation = 0.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick != null) {
                    Modifier.pointerInput(onClick) {
                        detectTapGestures(
                            onPress = {
                                isPressed = true
                                tryAwaitRelease()
                                isPressed = false
                            },
                            onTap = { onClick() }
                        )
                    }
                } else Modifier
            )
    ) {
        Box(content = content)
    }
}

/**
 * Signature naux.party tactile pill CTA button with spring press scale and subtle sweep.
 */
@Composable
fun MagneticActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String = "magnetic_button",
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    borderColor: Color? = null,
    shimmerEnabled: Boolean = true,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var magX by remember { mutableFloatStateOf(0f) }
    var magY by remember { mutableFloatStateOf(0f) }

    val animScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "mag_scale"
    )
    val animX by animateFloatAsState(
        targetValue = magX,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
        label = "mag_x"
    )
    val animY by animateFloatAsState(
        targetValue = magY,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
        label = "mag_y"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "btn_shimmer")
    val shimmerProgress by shimmerTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val shape = RoundedCornerShape(50.dp)
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.4f),
        contentColor = contentColor,
        border = borderColor?.let { BorderStroke(1.dp, it) },
        shadowElevation = 0.dp,
        modifier = modifier
            .testTag(testTagName)
            .graphicsLayer {
                scaleX = animScale
                scaleY = animScale
                translationX = animX
                translationY = animY
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectDragGestures(
                    onDrag = { change, dragAmount ->
                        magX = (magX + dragAmount.x * 0.10f).coerceIn(-8f, 8f)
                        magY = (magY + dragAmount.y * 0.10f).coerceIn(-5f, 5f)
                        change.consume()
                    },
                    onDragEnd = {
                        magX = 0f
                        magY = 0f
                    },
                    onDragCancel = {
                        magX = 0f
                        magY = 0f
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier
                .drawBehind {
                    if (shimmerEnabled && enabled) {
                        val bandWidth = size.width * 0.30f
                        val startX = shimmerProgress * size.width
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent
                                ),
                                start = Offset(startX, 0f),
                                end = Offset(startX + bandWidth, size.height)
                            )
                        )
                    }
                }
                .padding(contentPadding),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = contentColor
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Circular uploaded "SUBHA Frame STUDIO" emblem framed with a crisp naux.party signal rim.
 */
@Composable
fun CircularStudioLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val studioColors = LocalStudioColors.current
    val rimColor = if (studioColors.isDark) studioColors.goldAccent.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outline
    Image(
        painter = painterResource(id = R.drawable.img_subhaframe_logo_circle),
        contentDescription = "SubhaFrame Studio Logo — SMART SUBHA ®",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(1.5.dp, rimColor, CircleShape)
    )
}

@Composable
fun SubhaFrameBrandMark(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    forceLightInk: Boolean = false
) {
    val studioColors = LocalStudioColors.current
    val inkColor = if (forceLightInk) Color(0xFFF5F5F7) else MaterialTheme.colorScheme.onSurface
    val subColor = if (forceLightInk) {
        DiyaGold
    } else if (studioColors.isDark) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    if (compact) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = modifier
        ) {
            CircularStudioLogo(size = 36.dp)
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = "SubhaFrame",
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    letterSpacing = (-0.4).sp,
                    lineHeight = 18.sp,
                    color = inkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = StudioConstants.BRAND_TRADEMARK,
                    fontFamily = CinzelHeritageFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 9.sp,
                    letterSpacing = 1.2.sp,
                    color = subColor,
                    maxLines = 1
                )
            }
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = modifier
        ) {
            CircularStudioLogo(size = 96.dp)
            Text(
                text = StudioConstants.BRAND_TRADEMARK,
                fontFamily = CinzelHeritageFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 2.4.sp,
                color = subColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Memory-bounded decoded ImageBitmap LRU Cache for 0ms instant photo display during scrolling & lightbox opens.
 */
private object StudioDecodedBitmapCache {
    private val maxKb = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L).toInt().coerceIn(8 * 1024, 48 * 1024)
    private val cache = object : android.util.LruCache<String, ImageBitmap>(maxKb) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return ((value.width * value.height * 4) / 1024).coerceAtLeast(1)
        }
    }

    fun get(key: String): ImageBitmap? = cache.get(key)
    fun put(key: String, bitmap: ImageBitmap) {
        cache.put(key, bitmap)
    }

    fun decodeSampled(bytes: ByteArray, maxDimension: Int = 1280): ImageBitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while ((bounds.outWidth / sample) > maxDimension || (bounds.outHeight / sample) > maxDimension) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Ultra-low-latency photo renderer backed by in-memory ImageBitmap LRU cache + Coil HTTP cache.
 */
@Composable
fun StudioAsyncPhoto(
    imageSource: String,
    contentDescription: String,
    loadBlobBase64: suspend (String) -> String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val bundledRes = remember(imageSource) { StudioConstants.resolveBundledDrawable(imageSource) }
    var decodedImage by remember(imageSource) { mutableStateOf(StudioDecodedBitmapCache.get(imageSource)) }
    var isLoadingBlob by remember(imageSource) { mutableStateOf(false) }

    LaunchedEffect(imageSource) {
        val cached = StudioDecodedBitmapCache.get(imageSource)
        if (cached != null) {
            decodedImage = cached
            isLoadingBlob = false
            return@LaunchedEffect
        }
        decodedImage = null
        if (imageSource.startsWith("blob:")) {
            isLoadingBlob = true
            val blobId = imageSource.removePrefix("blob:")
            val b64 = loadBlobBase64(blobId)
            val img = withContext(Dispatchers.Default) {
                if (!b64.isNullOrBlank()) {
                    try {
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        StudioDecodedBitmapCache.decodeSampled(bytes)
                    } catch (_: Exception) {
                        null
                    }
                } else null
            }
            if (img != null) {
                StudioDecodedBitmapCache.put(imageSource, img)
                decodedImage = img
            }
            isLoadingBlob = false
        } else if (imageSource.startsWith("data:image")) {
            isLoadingBlob = true
            val pureB64 = imageSource.substringAfter("base64,", "")
            val img = withContext(Dispatchers.Default) {
                try {
                    val bytes = Base64.decode(pureB64, Base64.DEFAULT)
                    StudioDecodedBitmapCache.decodeSampled(bytes)
                } catch (_: Exception) {
                    null
                }
            }
            if (img != null) {
                StudioDecodedBitmapCache.put(imageSource, img)
                decodedImage = img
            }
            isLoadingBlob = false
        }
    }

    when {
        bundledRes != null -> {
            Image(
                painter = painterResource(id = bundledRes),
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        decodedImage != null -> {
            Image(
                bitmap = decodedImage!!,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        imageSource.startsWith("http://") || imageSource.startsWith("https://") -> {
            AsyncImage(
                model = imageSource,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
        else -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (isLoadingBlob) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    SubhaFrameBrandMark(compact = true)
                }
            }
        }
    }
}

/**
 * Live-synced Watermark Overlay supporting Proofing Mode (Center/Custom X-Y + Corner)
 * vs Bottom-Right Signature Only, plus optional custom uploaded watermark PNG.
 */
@Composable
fun WatermarkOverlay(
    config: StudioConfig,
    proofingModeOverride: Boolean? = null,
    modifier: Modifier = Modifier
) {
    val activeProofing = proofingModeOverride ?: config.proofingMode
    val customBitmap = remember(config.customWatermarkData) {
        if (config.customWatermarkData.isNotBlank()) {
            try {
                val bytes = Base64.decode(config.customWatermarkData, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (_: Exception) {
                null
            }
        } else null
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val density = LocalDensity.current

        val baseSizeDp = with(density) { (minOf(wPx, hPx) * config.watermarkScale.toFloat().coerceIn(0.18f, 0.85f)).toDp() }
        val opacity = config.watermarkOpacity.toFloat().coerceIn(0.08f, 1f)

        if (activeProofing) {
            val posX = if (config.watermarkX in 0.0..1.0) config.watermarkX.toFloat() else 0.5f
            val posY = if (config.watermarkY in 0.0..1.0) config.watermarkY.toFloat() else 0.5f
            val halfPx = with(density) { (baseSizeDp / 2f).toPx() }
            val offsetX = (posX * wPx - halfPx).coerceIn(0f, (wPx - halfPx * 2).coerceAtLeast(0f))
            val offsetY = (posY * hPx - halfPx * 0.65f).coerceIn(0f, (hPx - halfPx * 1.3f).coerceAtLeast(0f))

            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                    .alpha(opacity)
            ) {
                if (customBitmap != null) {
                    Image(
                        bitmap = customBitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.size(baseSizeDp),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.img_subhaframe_watermark),
                        contentDescription = null,
                        modifier = Modifier.size(baseSizeDp),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }

        // Bottom-right Studio Signature (always subtly shown on proofs & signature mode)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
                .alpha((opacity * 0.88f).coerceAtLeast(0.42f))
                .background(Color.Black.copy(alpha = 0.28f), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Text(
                text = "SUBHA Frame STUDIO",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 8.sp,
                letterSpacing = 0.8.sp,
                color = Color.White
            )
        }
    }
}

/**
 * Interactive Before / After Split Comparison Slider when Admin uploads a re-edited version.
 */
@Composable
fun BeforeAfterComparisonSlider(
    beforeSource: String,
    afterSource: String,
    loadBlobBase64: suspend (String) -> String?,
    watermarkConfig: StudioConfig,
    modifier: Modifier = Modifier
) {
    var splitFraction by remember { mutableFloatStateOf(0.5f) }

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    val delta = dragAmount / size.width.toFloat().coerceAtLeast(1f)
                    splitFraction = (splitFraction + delta).coerceIn(0.08f, 0.92f)
                }
            }
    ) {
        val fullWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)

        // Full AFTER image underneath
        StudioAsyncPhoto(
            imageSource = afterSource,
            contentDescription = "Edited After photo",
            loadBlobBase64 = loadBlobBase64,
            modifier = Modifier.fillMaxSize()
        )

        // Clipped BEFORE image on the left half
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(right = size.width * splitFraction) {
                        this@drawWithContent.drawContent()
                    }
                }
        ) {
            StudioAsyncPhoto(
                imageSource = beforeSource,
                contentDescription = "Original Before photo",
                loadBlobBase64 = loadBlobBase64,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle watermark
        WatermarkOverlay(config = watermarkConfig, proofingModeOverride = false)

        // Divider Line & Draggable Handle
        val dividerX = (fullWidthPx * splitFraction).roundToInt()
        Box(
            modifier = Modifier
                .offset { IntOffset(dividerX - 1, 0) }
                .width(2.dp)
                .fillMaxHeight()
                .background(Color.White.copy(alpha = 0.92f))
        )
        Surface(
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 6.dp,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset((dividerX - 20.dp.toPx()).roundToInt(), 0) }
                .size(40.dp)
                .testTag("before_after_handle")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = "Drag to compare Before and After",
                    tint = Color(0xFF111827),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Before / After Labels
        Surface(
            color = Color.Black.copy(alpha = 0.58f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Text(
                text = "Before",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        ) {
            Text(
                text = "After",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

/**
 * Frosted Dark Blur Shield overlaid immediately on focus loss / app switcher pause.
 */
@Composable
fun AntiScreenshotShieldOverlay(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xF708080A)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.padding(32.dp)
            ) {
                CircularStudioLogo(size = 86.dp)
                Text(
                    text = StudioConstants.BRAND_TRADEMARK,
                    fontFamily = CinzelHeritageFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 2.4.sp,
                    color = DiyaGold
                )
                Text(
                    text = "Protected Content • SubhaFrame Studio",
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Screenshots, screen recording, and image extraction are disabled to protect private studio photography.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/**
 * Sleek Animated Glass Toast Banner for real-time Firestore events.
 */
@Composable
fun AnimatedGlassToastHost(
    toast: StudioToastEvent?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        if (toast != null) {
            val studioColors = LocalStudioColors.current
            Surface(
                onClick = onDismiss,
                shape = RoundedCornerShape(18.dp),
                color = studioColors.glassSurface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = toast.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = toast.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Real-Time Download Progress Floating Glass Pill showing live streaming % & direct device Gallery save.
 */
@Composable
fun LiveDownloadProgressPill(
    state: DownloadProgressState?,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
    ) {
        if (state != null) {
            val studioColors = LocalStudioColors.current
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = studioColors.glassSurface,
                border = BorderStroke(1.dp, studioColors.goldAccent.copy(alpha = 0.55f)),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .testTag("live_download_progress_pill")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = studioColors.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${(state.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = studioColors.goldAccent
                        )
                    }
                    LinearProgressIndicator(
                        progress = { state.progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = studioColors.goldAccent,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Text(
                        text = state.statusLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * Luxury Studio Notification Inbox showing all real-time Admin broadcasts & private client messages.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationInboxSheet(
    notifications: List<StudioNotification>,
    onDismiss: () -> Unit
) {
    val studioColors = LocalStudioColors.current
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularStudioLogo(size = 38.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Studio Inbox & Alerts",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Direct announcements & messages from ${StudioConstants.BRAND_TRADEMARK}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_notifications_sheet")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close studio inbox")
                }
            }

            if (notifications.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = studioColors.goldAccent,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "No Studio Messages Yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "When Admin sends a live announcement, private delivery update, or custom message, it appears here immediately.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(notifications, key = { it.id }) { notif ->
                        val isUrgent = notif.priority.equals("URGENT", ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isUrgent) {
                                studioColors.goldAccent.copy(alpha = 0.14f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isUrgent) studioColors.goldAccent else studioColors.glassBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (isUrgent) Icons.Rounded.PriorityHigh else Icons.Rounded.Campaign,
                                        contentDescription = null,
                                        tint = if (isUrgent) studioColors.goldAccent else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (notif.broadcastAll) "STUDIO BROADCAST" else "PRIVATE MESSAGE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isUrgent) studioColors.goldAccent else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    notif.createdAt?.toDate()?.let { d ->
                                        Text(
                                            text = dateFmt.format(d),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = notif.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = notif.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "— ${notif.senderName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = studioColors.goldAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
