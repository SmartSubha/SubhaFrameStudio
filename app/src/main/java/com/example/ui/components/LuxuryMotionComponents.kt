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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.StudioConfig
import com.example.data.StudioConstants
import com.example.data.StudioToastEvent
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.LocalStudioColors
import com.example.ui.theme.PlayfairDisplayFamily
import com.example.ui.theme.PlusJakartaSansFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/**
 * Floating 3D Glass Card with smooth perspective tilt (rotationX / rotationY),
 * soft ambient glow border, and elevated depth shadow.
 */
@Composable
fun FloatingGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    enableTilt: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val studioColors = LocalStudioColors.current
    var cardSize by remember { mutableStateOf(IntSize.Zero) }
    var targetRotX by remember { mutableFloatStateOf(0f) }
    var targetRotY by remember { mutableFloatStateOf(0f) }
    var isPressed by remember { mutableStateOf(false) }

    val rotX by animateFloatAsState(
        targetValue = targetRotX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "card_rot_x"
    )
    val rotY by animateFloatAsState(
        targetValue = targetRotY,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "card_rot_y"
    )
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "card_scale"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = Brush.linearGradient(
        colors = if (isPressed) {
            listOf(
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                studioColors.goldAccent.copy(alpha = 0.45f)
            )
        } else {
            listOf(
                studioColors.glassBorder,
                studioColors.glassBorder.copy(alpha = 0.6f)
            )
        }
    )

    Box(
        modifier = modifier
            .onSizeChanged { cardSize = it }
            .graphicsLayer {
                rotationX = rotX
                rotationY = rotY
                scaleX = scale
                scaleY = scale
                cameraDistance = 16f * density
            }
            .shadow(
                elevation = if (isPressed) 14.dp else 8.dp,
                shape = shape,
                ambientColor = studioColors.ambientGlow,
                spotColor = studioColors.ambientGlow
            )
            .clip(shape)
            .background(studioColors.glassSurface)
            .border(BorderStroke(1.dp, borderBrush), shape)
            .then(
                if (enableTilt && onClick != null) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = { offset ->
                                isPressed = true
                                if (cardSize.width > 0 && cardSize.height > 0) {
                                    val nx = (offset.x / cardSize.width) * 2f - 1f
                                    val ny = (offset.y / cardSize.height) * 2f - 1f
                                    targetRotY = (nx * 4.5f).coerceIn(-5f, 5f)
                                    targetRotX = (-ny * 4.5f).coerceIn(-5f, 5f)
                                }
                                tryAwaitRelease()
                                isPressed = false
                                targetRotX = 0f
                                targetRotY = 0f
                            },
                            onTap = { onClick() }
                        )
                    }
                } else if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else Modifier
            ),
        content = content
    )
}

/**
 * Magnetic Action Button with spring press scale (0.94f), magnetic pull offset,
 * tactile radial feedback, and passing light shimmer sweep.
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
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 13.dp)
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var magX by remember { mutableFloatStateOf(0f) }
    var magY by remember { mutableFloatStateOf(0f) }

    val animScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "mag_scale"
    )
    val animX by animateFloatAsState(
        targetValue = magX,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow),
        label = "mag_x"
    )
    val animY by animateFloatAsState(
        targetValue = magY,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessLow),
        label = "mag_y"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "btn_shimmer")
    val shimmerProgress by shimmerTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val shape = RoundedCornerShape(14.dp)
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        color = if (enabled) containerColor else containerColor.copy(alpha = 0.45f),
        contentColor = contentColor,
        border = borderColor?.let { BorderStroke(1.dp, it) },
        shadowElevation = if (pressed) 2.dp else 6.dp,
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
                        magX = (magX + dragAmount.x * 0.12f).coerceIn(-10f, 10f)
                        magY = (magY + dragAmount.y * 0.12f).coerceIn(-6f, 6f)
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
                        val bandWidth = size.width * 0.35f
                        val startX = shimmerProgress * size.width
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.18f),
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
                    style = MaterialTheme.typography.labelLarge,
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
 * Circular uploaded "SUBHA Frame STUDIO" emblem with "SMART SUBHA ®" trademark underneath.
 */
@Composable
fun CircularStudioLogo(
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    Image(
        painter = painterResource(id = R.drawable.img_subhaframe_logo_circle),
        contentDescription = "SubhaFrame Studio Logo — SMART SUBHA ®",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .shadow(elevation = 6.dp, shape = CircleShape, ambientColor = ChampagneGold, spotColor = ChampagneGold)
            .clip(CircleShape)
            .border(1.5.dp, ChampagneGold.copy(alpha = 0.85f), CircleShape)
    )
}

@Composable
fun SubhaFrameBrandMark(
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    forceLightInk: Boolean = false
) {
    val inkColor = if (forceLightInk) Color(0xFFF7F6F2) else MaterialTheme.colorScheme.onSurface
    val subColor = if (forceLightInk) ChampagneGold else MaterialTheme.colorScheme.primary

    if (compact) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = modifier
        ) {
            CircularStudioLogo(size = 38.dp)
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = "SubhaFrame Studio",
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    color = inkColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = StudioConstants.BRAND_TRADEMARK,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    letterSpacing = 1.4.sp,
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
            CircularStudioLogo(size = 122.dp)
            Text(
                text = StudioConstants.BRAND_TRADEMARK,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 13.sp,
                letterSpacing = 2.8.sp,
                color = ChampagneGold,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Loads bundled res:, Firestore blob:, data:image base64, or https:// images seamlessly.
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
    var decodedBitmap by remember(imageSource) { mutableStateOf<Bitmap?>(null) }
    var isLoadingBlob by remember(imageSource) { mutableStateOf(false) }

    LaunchedEffect(imageSource) {
        decodedBitmap = null
        if (imageSource.startsWith("blob:")) {
            isLoadingBlob = true
            val blobId = imageSource.removePrefix("blob:")
            val b64 = loadBlobBase64(blobId)
            decodedBitmap = withContext(Dispatchers.Default) {
                try {
                    if (!b64.isNullOrBlank()) {
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    } else null
                } catch (_: Exception) {
                    null
                }
            }
            isLoadingBlob = false
        } else if (imageSource.startsWith("data:image")) {
            isLoadingBlob = true
            val pureB64 = imageSource.substringAfter("base64,", "")
            decodedBitmap = withContext(Dispatchers.Default) {
                try {
                    val bytes = Base64.decode(pureB64, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                } catch (_: Exception) {
                    null
                }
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
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap!!.asImageBitmap(),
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
                        modifier = Modifier.size(24.dp),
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
                .background(Color(0xF2080B10)),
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
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    letterSpacing = 2.4.sp,
                    color = ChampagneGold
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
