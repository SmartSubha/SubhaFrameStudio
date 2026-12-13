package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.VaultPhoto
import com.example.ui.components.MagneticActionButton
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.DeepNavyTeal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class ProEditorTab(val label: String) {
    PRESETS("LUT Presets"),
    LIGHT("Light & Tone"),
    COLOR("Color & Split"),
    DETAIL("Detail & FX"),
    TRANSFORM("Crop & Rotate")
}

enum class AspectCropMode(val label: String, val ratio: Float?) {
    FREE("Original", null),
    SQUARE("1:1", 1f),
    PORTRAIT_4_5("4:5", 0.8f),
    DSLR_3_2("3:2", 1.5f),
    CINEMA_16_9("16:9", 16f / 9f)
}

enum class SplitToneTint(val label: String, val rBias: Float, val gBias: Float, val bBias: Float) {
    NONE("Neutral", 0f, 0f, 0f),
    GOLD("Champagne Gold", 24f, 16f, -14f),
    ROSE("Bridal Rose", 24f, -6f, 8f),
    TEAL("Cinema Teal", -16f, 12f, 20f),
    NAVY("Midnight Navy", -18f, -6f, 24f),
    EMERALD("Editorial Emerald", -14f, 18f, 4f)
}

data class ProGradeParams(
    val presetName: String = "Original",
    val exposureEv: Float = 0f,       // -2.0 .. +2.0
    val contrast: Float = 0f,         // -100 .. +100
    val highlights: Float = 0f,       // -100 .. +100
    val shadows: Float = 0f,          // -100 .. +100
    val whites: Float = 0f,           // -100 .. +100
    val blacks: Float = 0f,           // -100 .. +100
    val gamma: Float = 1.0f,          // 0.6 .. 1.6
    val temperature: Float = 0f,      // -100 .. +100
    val tint: Float = 0f,             // -100 .. +100
    val vibrance: Float = 0f,         // -100 .. +100
    val saturation: Float = 0f,       // -100 .. +100
    val highlightTone: SplitToneTint = SplitToneTint.NONE,
    val shadowTone: SplitToneTint = SplitToneTint.NONE,
    val splitStrength: Float = 0.45f, // 0 .. 1
    val clarity: Float = 0f,          // 0 .. 100
    val sharpen: Float = 0f,          // 0 .. 100
    val ortonGlow: Float = 0f,        // 0 .. 100 (Bridal Dream Glow)
    val vignette: Float = 0f,         // 0 .. 100
    val filmGrain: Float = 0f,        // 0 .. 100
    val rotate90Steps: Int = 0,       // 0..3
    val straightenDeg: Float = 0f,    // -15 .. +15
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val cropMode: AspectCropMode = AspectCropMode.FREE
)

private val PRO_LUT_PRESETS: List<Pair<String, ProGradeParams>> = listOf(
    "Original" to ProGradeParams(presetName = "Original"),
    "Royal Bridal" to ProGradeParams(
        presetName = "Royal Bridal",
        exposureEv = 0.18f, contrast = 14f, highlights = -18f, shadows = 24f,
        temperature = 18f, vibrance = 22f, saturation = 8f,
        highlightTone = SplitToneTint.GOLD, shadowTone = SplitToneTint.NAVY, splitStrength = 0.35f,
        ortonGlow = 26f, vignette = 18f
    ),
    "Portra 400" to ProGradeParams(
        presetName = "Portra 400",
        exposureEv = 0.22f, contrast = 8f, highlights = -24f, shadows = 20f, blacks = 10f,
        temperature = 14f, tint = 6f, vibrance = 16f, saturation = -6f,
        highlightTone = SplitToneTint.GOLD, shadowTone = SplitToneTint.EMERALD, splitStrength = 0.28f,
        filmGrain = 24f
    ),
    "Moody Teal" to ProGradeParams(
        presetName = "Moody Teal",
        exposureEv = -0.15f, contrast = 26f, highlights = -22f, shadows = -10f, blacks = -12f,
        temperature = -14f, vibrance = 18f, saturation = -12f,
        highlightTone = SplitToneTint.GOLD, shadowTone = SplitToneTint.TEAL, splitStrength = 0.65f,
        clarity = 28f, vignette = 34f
    ),
    "Noir B&W" to ProGradeParams(
        presetName = "Noir B&W",
        exposureEv = 0.08f, contrast = 36f, highlights = -12f, shadows = -8f, whites = 18f, blacks = -16f,
        saturation = -100f, clarity = 34f, sharpen = 24f, filmGrain = 32f, vignette = 28f
    ),
    "Golden Hour" to ProGradeParams(
        presetName = "Golden Hour",
        exposureEv = 0.15f, contrast = 16f, highlights = -16f, shadows = 18f,
        temperature = 36f, tint = 8f, vibrance = 26f,
        highlightTone = SplitToneTint.GOLD, shadowTone = SplitToneTint.ROSE, splitStrength = 0.45f,
        ortonGlow = 22f, vignette = 20f
    ),
    "Velvet Matte" to ProGradeParams(
        presetName = "Velvet Matte",
        exposureEv = 0.1f, contrast = -12f, highlights = -20f, shadows = 28f, blacks = 24f,
        temperature = 8f, saturation = -14f, vibrance = 10f,
        shadowTone = SplitToneTint.NAVY, splitStrength = 0.3f, filmGrain = 18f
    ),
    "Studio Crisp" to ProGradeParams(
        presetName = "Studio Crisp",
        exposureEv = 0.12f, contrast = 22f, whites = 16f, blacks = -8f,
        vibrance = 18f, clarity = 32f, sharpen = 35f
    )
)

data class RgbHistogramData(
    val r: FloatArray,
    val g: FloatArray,
    val b: FloatArray
)

/**
 * High-speed Pro Photographer Grading Engine (LUT Tone Curves + Split Toning + Vibrance +
 * Clarity + Bridal Orton Glow + Vignette + Film Grain + Geometry/Aspect Crop + RGB Histogram).
 */
private object ProColorGradingEngine {
    fun renderGradedBitmap(source: Bitmap, params: ProGradeParams, maxEdge: Int): Bitmap {
        // 1. Scale working copy to target edge
        val working = scaleDown(source, maxEdge)

        // 2. Geometry: Rotate + Straighten + Flip + Aspect Crop
        val transformed = applyGeometry(working, params)

        val w = transformed.width
        val h = transformed.height
        val pixels = IntArray(w * h)
        transformed.getPixels(pixels, 0, w, 0, 0, w, h)

        val expMul = 2.0.pow(params.exposureEv.toDouble()).toFloat()
        val contrastFactor = ((100f + params.contrast) / 100f).let { it * it }
        val invGamma = (1f / params.gamma.coerceIn(0.6f, 1.6f)).toDouble()
        val satMul = 1f + (params.saturation / 100f)
        val vibAmt = params.vibrance / 100f
        val tempShift = params.temperature * 0.48f
        val tintShift = params.tint * 0.36f
        val hiAmt = params.highlights * 0.55f
        val shAmt = params.shadows * 0.55f
        val whAmt = params.whites * 0.42f
        val blAmt = params.blacks * 0.42f
        val clarityAmt = (params.clarity / 100f) * 0.32f
        val splitStr = params.splitStrength.coerceIn(0f, 1f)
        val grainAmp = (params.filmGrain / 100f) * 28f
        val rng = Random(4200)

        for (i in pixels.indices) {
            val px = pixels[i]
            var r = ((px shr 16) and 0xFF).toFloat()
            var g = ((px shr 8) and 0xFF).toFloat()
            var b = (px and 0xFF).toFloat()

            // Exposure
            r *= expMul
            g *= expMul
            b *= expMul

            // White Balance (Temperature & Tint)
            r += tempShift + tintShift * 0.35f
            g -= tintShift * 0.7f
            b -= tempShift - tintShift * 0.35f

            // Luminance masks for Shadows / Highlights / Whites / Blacks
            val luma01 = ((0.299f * r + 0.587f * g + 0.114f * b) / 255f).coerceIn(0f, 1f)
            val shadowMask = (1f - luma01) * (1f - luma01)
            val highlightMask = luma01 * luma01
            val whiteMask = ((luma01 - 0.65f) / 0.35f).coerceIn(0f, 1f)
            val blackMask = ((0.35f - luma01) / 0.35f).coerceIn(0f, 1f)

            val toneDelta = shAmt * shadowMask + hiAmt * highlightMask + whAmt * whiteMask + blAmt * blackMask
            r += toneDelta
            g += toneDelta
            b += toneDelta

            // Split-Toning (Highlights & Shadows)
            if (params.highlightTone != SplitToneTint.NONE) {
                val m = highlightMask * splitStr
                r += params.highlightTone.rBias * m
                g += params.highlightTone.gBias * m
                b += params.highlightTone.bBias * m
            }
            if (params.shadowTone != SplitToneTint.NONE) {
                val m = shadowMask * splitStr
                r += params.shadowTone.rBias * m
                g += params.shadowTone.gBias * m
                b += params.shadowTone.bBias * m
            }

            // Contrast & Midtone Clarity S-curve
            r = (r - 128f) * contrastFactor + 128f
            g = (g - 128f) * contrastFactor + 128f
            b = (b - 128f) * contrastFactor + 128f

            if (clarityAmt > 0.001f) {
                val midWeight = 1f - abs(luma01 - 0.5f) * 2f
                val boost = 1f + clarityAmt * midWeight
                r = (r - 128f) * boost + 128f
                g = (g - 128f) * boost + 128f
                b = (b - 128f) * boost + 128f
            }

            // Gamma
            if (abs(params.gamma - 1f) > 0.01f) {
                r = (r.coerceIn(0f, 255f) / 255f).toDouble().pow(invGamma).toFloat() * 255f
                g = (g.coerceIn(0f, 255f) / 255f).toDouble().pow(invGamma).toFloat() * 255f
                b = (b.coerceIn(0f, 255f) / 255f).toDouble().pow(invGamma).toFloat() * 255f
            }

            // Vibrance (smart skin-tone-aware saturation) & Saturation
            val gray = 0.299f * r + 0.587f * g + 0.114f * b
            val maxC = maxOf(r, maxOf(g, b))
            val minC = minOf(r, minOf(g, b))
            val curSat = if (maxC > 1f) (maxC - minC) / maxC else 0f
            val effectiveSat = (satMul + vibAmt * (1f - curSat)).coerceAtLeast(0f)
            r = gray + (r - gray) * effectiveSat
            g = gray + (g - gray) * effectiveSat
            b = gray + (b - gray) * effectiveSat

            // Film Grain
            if (grainAmp > 0.5f) {
                val n = (rng.nextFloat() * 2f - 1f) * grainAmp
                r += n
                g += n
                b += n
            }

            val ri = r.roundToInt().coerceIn(0, 255)
            val gi = g.roundToInt().coerceIn(0, 255)
            val bi = b.roundToInt().coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (ri shl 16) or (gi shl 8) or bi
        }

        // Fast Unsharp Mask Sharpening
        if (params.sharpen > 1f && w > 4 && h > 4) {
            val amount = (params.sharpen / 100f) * 0.65f
            val copy = pixels.copyOf()
            for (y in 1 until h - 1) {
                val row = y * w
                for (x in 1 until w - 1) {
                    val idx = row + x
                    val c = copy[idx]
                    val l = copy[idx - 1]
                    val rPx = copy[idx + 1]
                    val u = copy[idx - w]
                    val d = copy[idx + w]

                    val cr = (c shr 16) and 0xFF
                    val cg = (c shr 8) and 0xFF
                    val cb = c and 0xFF

                    val ar = (((l shr 16) and 0xFF) + ((rPx shr 16) and 0xFF) + ((u shr 16) and 0xFF) + ((d shr 16) and 0xFF)) / 4
                    val ag = (((l shr 8) and 0xFF) + ((rPx shr 8) and 0xFF) + ((u shr 8) and 0xFF) + ((d shr 8) and 0xFF)) / 4
                    val ab = ((l and 0xFF) + (rPx and 0xFF) + (u and 0xFF) + (d and 0xFF)) / 4

                    val nr = (cr + (cr - ar) * amount).roundToInt().coerceIn(0, 255)
                    val ng = (cg + (cg - ag) * amount).roundToInt().coerceIn(0, 255)
                    val nb = (cb + (cb - ab) * amount).roundToInt().coerceIn(0, 255)
                    pixels[idx] = (0xFF shl 24) or (nr shl 16) or (ng shl 8) or nb
                }
            }
        }

        val outBmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBmp.setPixels(pixels, 0, w, 0, 0, w, h)
        val canvas = AndroidCanvas(outBmp)

        // Bridal Orton Soft Dream Glow
        if (params.ortonGlow > 1f) {
            val glowSmall = Bitmap.createScaledBitmap(outBmp, (w / 10).coerceAtLeast(8), (h / 10).coerceAtLeast(8), true)
            val glowBig = Bitmap.createScaledBitmap(glowSmall, w, h, true)
            val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                alpha = ((params.ortonGlow / 100f) * 95f).roundToInt().coerceIn(0, 120)
            }
            canvas.drawBitmap(glowBig, 0f, 0f, paint)
        }

        // Cinematic Vignette
        if (params.vignette > 1f) {
            val radius = maxOf(w, h) * 0.72f
            val alpha = ((params.vignette / 100f) * 205f).roundToInt().coerceIn(0, 220)
            val vignettePaint = Paint().apply {
                shader = RadialGradient(
                    w / 2f,
                    h / 2f,
                    radius,
                    intArrayOf(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT, AndroidColor.argb(alpha, 8, 10, 14)),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), vignettePaint)
        }

        return outBmp
    }

    private fun scaleDown(src: Bitmap, maxEdge: Int): Bitmap {
        val m = maxOf(src.width, src.height)
        if (m <= maxEdge) return src
        val ratio = maxEdge.toFloat() / m.toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (src.width * ratio).roundToInt().coerceAtLeast(1),
            (src.height * ratio).roundToInt().coerceAtLeast(1),
            true
        )
    }

    private fun applyGeometry(src: Bitmap, params: ProGradeParams): Bitmap {
        val matrix = Matrix()
        val totalRot = (params.rotate90Steps * 90f) + params.straightenDeg
        if (abs(totalRot) > 0.01f) {
            matrix.postRotate(totalRot)
        }
        val sx = if (params.flipH) -1f else 1f
        val sy = if (params.flipV) -1f else 1f
        if (sx < 0f || sy < 0f) {
            matrix.postScale(sx, sy)
        }
        var res = if (!matrix.isIdentity) {
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        } else src

        // Auto-crop black corners when fine-straightened
        if (abs(params.straightenDeg) > 0.2f) {
            val rad = abs(params.straightenDeg) * PI / 180.0
            val shrink = (1.0 / (cos(rad) + sin(rad))).toFloat().coerceIn(0.75f, 1f)
            val cw = (res.width * shrink).roundToInt().coerceAtLeast(16)
            val ch = (res.height * shrink).roundToInt().coerceAtLeast(16)
            val cx = ((res.width - cw) / 2).coerceAtLeast(0)
            val cy = ((res.height - ch) / 2).coerceAtLeast(0)
            res = Bitmap.createBitmap(res, cx, cy, cw, ch)
        }

        val targetRatio = params.cropMode.ratio
        if (targetRatio != null) {
            val curRatio = res.width.toFloat() / res.height.toFloat()
            val (cw, ch) = if (curRatio > targetRatio) {
                (res.height * targetRatio).roundToInt().coerceAtLeast(16) to res.height
            } else {
                res.width to (res.width / targetRatio).roundToInt().coerceAtLeast(16)
            }
            val cx = ((res.width - cw) / 2).coerceAtLeast(0)
            val cy = ((res.height - ch) / 2).coerceAtLeast(0)
            res = Bitmap.createBitmap(res, cx, cy, cw.coerceAtMost(res.width), ch.coerceAtMost(res.height))
        }
        return res
    }

    fun computeHistogram(bmp: Bitmap): RgbHistogramData {
        val bins = 48
        val rBins = FloatArray(bins)
        val gBins = FloatArray(bins)
        val bBins = FloatArray(bins)
        val stepX = (bmp.width / 64).coerceAtLeast(1)
        val stepY = (bmp.height / 64).coerceAtLeast(1)
        var maxCount = 1f
        var y = 0
        while (y < bmp.height) {
            var x = 0
            while (x < bmp.width) {
                val px = bmp.getPixel(x, y)
                val ri = (((px shr 16) and 0xFF) * (bins - 1)) / 255
                val gi = (((px shr 8) and 0xFF) * (bins - 1)) / 255
                val bi = ((px and 0xFF) * (bins - 1)) / 255
                rBins[ri]++
                gBins[gi]++
                bBins[bi]++
                if (rBins[ri] > maxCount) maxCount = rBins[ri]
                if (gBins[gi] > maxCount) maxCount = gBins[gi]
                if (bBins[bi] > maxCount) maxCount = bBins[bi]
                x += stepX
            }
            y += stepY
        }
        for (i in 0 until bins) {
            rBins[i] /= maxCount
            gBins[i] /= maxCount
            bBins[i] /= maxCount
        }
        return RgbHistogramData(rBins, gBins, bBins)
    }
}

@Composable
fun ProPhotoEditorScreen(
    photo: VaultPhoto,
    loadOriginalBitmap: suspend (VaultPhoto) -> Bitmap?,
    onDismiss: () -> Unit,
    onExportLosslessJpeg: (ByteArray) -> Unit,
    onPublishEditedToVault: (ByteArray) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember(photo.id) { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember(photo.id) { mutableStateOf<Bitmap?>(null) }
    var histogram by remember(photo.id) { mutableStateOf<RgbHistogramData?>(null) }
    var isLoadingSource by remember(photo.id) { mutableStateOf(true) }
    var isRenderingExport by remember { mutableStateOf(false) }

    var params by remember(photo.id) { mutableStateOf(ProGradeParams()) }
    var undoStack by remember(photo.id) { mutableStateOf<List<ProGradeParams>>(emptyList()) }
    var redoStack by remember(photo.id) { mutableStateOf<List<ProGradeParams>>(emptyList()) }
    var activeTab by remember { mutableStateOf(ProEditorTab.PRESETS) }
    var showOriginalCompare by remember { mutableStateOf(false) }
    var showGridOverlay by remember { mutableStateOf(false) }

    fun pushParams(next: ProGradeParams) {
        undoStack = (undoStack + params).takeLast(25)
        redoStack = emptyList()
        params = next
    }

    LaunchedEffect(photo.id) {
        isLoadingSource = true
        sourceBitmap = loadOriginalBitmap(photo)
        isLoadingSource = false
    }

    LaunchedEffect(sourceBitmap, params) {
        val src = sourceBitmap ?: return@LaunchedEffect
        delay(28L)
        val (rendered, hist) = withContext(Dispatchers.Default) {
            val bmp = ProColorGradingEngine.renderGradedBitmap(src, params, maxEdge = 920)
            bmp to ProColorGradingEngine.computeHistogram(bmp)
        }
        previewBitmap = rendered
        histogram = hist
    }

    fun renderFullResAndInvoke(onReady: (ByteArray) -> Unit) {
        val src = sourceBitmap ?: return
        scope.launch {
            isRenderingExport = true
            val bytes = withContext(Dispatchers.Default) {
                val full = ProColorGradingEngine.renderGradedBitmap(src, params, maxEdge = 1600)
                var quality = 94
                var outBytes: ByteArray
                do {
                    val out = ByteArrayOutputStream()
                    full.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    outBytes = out.toByteArray()
                    quality -= 6
                } while (outBytes.size > 520_000 && quality >= 64)
                outBytes
            }
            isRenderingExport = false
            onReady(bytes)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF070A0F))
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Pro Studio Top Toolbar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F141D))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("pro_editor_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Pro Color Studio", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pro Color Grading Studio",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${photo.title} • ${params.presetName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    enabled = undoStack.isNotEmpty(),
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            val prev = undoStack.last()
                            undoStack = undoStack.dropLast(1)
                            redoStack = redoStack + params
                            params = prev
                        }
                    },
                    modifier = Modifier.testTag("pro_editor_undo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (undoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.28f)
                    )
                }
                IconButton(
                    enabled = redoStack.isNotEmpty(),
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            val next = redoStack.last()
                            redoStack = redoStack.dropLast(1)
                            undoStack = undoStack + params
                            params = next
                        }
                    },
                    modifier = Modifier.testTag("pro_editor_redo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Redo,
                        contentDescription = "Redo",
                        tint = if (redoStack.isNotEmpty()) Color.White else Color.White.copy(alpha = 0.28f)
                    )
                }
                IconButton(
                    onClick = { pushParams(ProGradeParams()) },
                    modifier = Modifier.testTag("pro_editor_reset_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset all grades", tint = Color.White)
                }
            }

            // Live Canvas Viewport + RGB Histogram + Hold-to-Compare
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.05f)
                    .background(Color(0xFF05070B))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                showOriginalCompare = true
                                tryAwaitRelease()
                                showOriginalCompare = false
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                when {
                    isLoadingSource -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = ChampagneGold)
                            Spacer(Modifier.height(10.dp))
                            Text("Loading full-resolution frame...", color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    sourceBitmap == null -> {
                        Text("Unable to decode photo for editing.", color = Color.White)
                    }
                    else -> {
                        val shownBmp = if (showOriginalCompare) sourceBitmap!! else (previewBitmap ?: sourceBitmap!!)
                        Image(
                            bitmap = shownBmp.asImageBitmap(),
                            contentDescription = "Live graded preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp)
                        )

                        // Rule-of-Thirds Photographer Composition Grid
                        if (showGridOverlay) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                                val c = Color.White.copy(alpha = 0.35f)
                                drawLine(c, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.dp.toPx())
                                drawLine(c, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1.dp.toPx())
                                drawLine(c, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1.dp.toPx())
                                drawLine(c, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1.dp.toPx())
                            }
                        }

                        // Live RGB Histogram Overlay (Top-Right)
                        histogram?.let { hist ->
                            Surface(
                                color = Color(0xB30B0F17),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                                    .width(126.dp)
                                    .height(50.dp)
                            ) {
                                RgbHistogramCanvas(hist, modifier = Modifier.fillMaxSize().padding(6.dp))
                            }
                        }

                        // Hold-to-Compare & Grid Toggle Pills (Top-Left)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                        ) {
                            Surface(
                                color = if (showOriginalCompare) ChampagneGold else Color(0xB3111827),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Compare,
                                        contentDescription = null,
                                        tint = if (showOriginalCompare) Color.Black else Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (showOriginalCompare) "ORIGINAL" else "Hold Image = Before",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (showOriginalCompare) Color.Black else Color.White
                                    )
                                }
                            }
                            Surface(
                                onClick = { showGridOverlay = !showGridOverlay },
                                color = if (showGridOverlay) DeepNavyTeal else Color(0xB3111827),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.GridOn,
                                    contentDescription = "Rule of thirds grid",
                                    tint = Color.White,
                                    modifier = Modifier.padding(5.dp).size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Pro Control Deck
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1.0f)
                    .background(Color(0xFF0E131B))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Tool Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProEditorTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { activeTab = tab },
                            shape = RoundedCornerShape(50.dp),
                            color = if (selected) ChampagneGold else Color(0xFF1A2230),
                            modifier = Modifier.testTag("pro_editor_tab_${tab.name.lowercase()}")
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color(0xFF080B10) else Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Active Tab Controls
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    when (activeTab) {
                        ProEditorTab.PRESETS -> {
                            Text(
                                text = "Pro Wedding & Cinema Film LUTs",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PRO_LUT_PRESETS.forEach { (name, preset) ->
                                    val isSel = params.presetName == name
                                    Surface(
                                        onClick = {
                                            pushParams(
                                                preset.copy(
                                                    rotate90Steps = params.rotate90Steps,
                                                    straightenDeg = params.straightenDeg,
                                                    flipH = params.flipH,
                                                    flipV = params.flipV,
                                                    cropMode = params.cropMode
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSel) DeepNavyTeal else Color(0xFF18202C),
                                        border = BorderStroke(
                                            1.2.dp,
                                            if (isSel) ChampagneGold else Color.White.copy(alpha = 0.14f)
                                        ),
                                        modifier = Modifier.testTag("pro_preset_${name.lowercase().replace(" ", "_")}")
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = if (isSel) ChampagneGold else Color.White.copy(alpha = 0.7f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.height(5.dp))
                                            Text(
                                                text = name,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            ProGradeSlider("Quick Exposure (EV)", params.exposureEv, -2f..2f, "${String.format(Locale.US, "%+.2f", params.exposureEv)} EV") {
                                params = params.copy(exposureEv = it)
                            }
                            ProGradeSlider("Quick Contrast", params.contrast, -100f..100f, "${params.contrast.roundToInt()}") {
                                params = params.copy(contrast = it)
                            }
                        }

                        ProEditorTab.LIGHT -> {
                            ProGradeSlider("Exposure", params.exposureEv, -2f..2f, "${String.format(Locale.US, "%+.2f", params.exposureEv)} EV") {
                                params = params.copy(exposureEv = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Contrast", params.contrast, -100f..100f, "${params.contrast.roundToInt()}") {
                                params = params.copy(contrast = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Highlights", params.highlights, -100f..100f, "${params.highlights.roundToInt()}") {
                                params = params.copy(highlights = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Shadows", params.shadows, -100f..100f, "${params.shadows.roundToInt()}") {
                                params = params.copy(shadows = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Whites", params.whites, -100f..100f, "${params.whites.roundToInt()}") {
                                params = params.copy(whites = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Blacks", params.blacks, -100f..100f, "${params.blacks.roundToInt()}") {
                                params = params.copy(blacks = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Midtone Gamma", params.gamma, 0.6f..1.6f, String.format(Locale.US, "%.2f", params.gamma)) {
                                params = params.copy(gamma = it, presetName = "Custom Grade")
                            }
                        }

                        ProEditorTab.COLOR -> {
                            ProGradeSlider("Temperature (Warm/Cool)", params.temperature, -100f..100f, "${params.temperature.roundToInt()}") {
                                params = params.copy(temperature = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Tint (Green/Magenta)", params.tint, -100f..100f, "${params.tint.roundToInt()}") {
                                params = params.copy(tint = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Vibrance (Skin-Safe)", params.vibrance, -100f..100f, "${params.vibrance.roundToInt()}") {
                                params = params.copy(vibrance = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Saturation", params.saturation, -100f..100f, "${params.saturation.roundToInt()}") {
                                params = params.copy(saturation = it, presetName = "Custom Grade")
                            }
                            Text("Split-Tone Highlights", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SplitToneTint.entries.forEach { t ->
                                    FilterChip(
                                        selected = params.highlightTone == t,
                                        onClick = { pushParams(params.copy(highlightTone = t, presetName = "Custom Grade")) },
                                        label = { Text(t.label, fontSize = 11.sp) }
                                    )
                                }
                            }
                            Text("Split-Tone Shadows", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SplitToneTint.entries.forEach { t ->
                                    FilterChip(
                                        selected = params.shadowTone == t,
                                        onClick = { pushParams(params.copy(shadowTone = t, presetName = "Custom Grade")) },
                                        label = { Text(t.label, fontSize = 11.sp) }
                                    )
                                }
                            }
                            ProGradeSlider("Split-Tone Balance", params.splitStrength, 0f..1f, "${(params.splitStrength * 100).roundToInt()}%") {
                                params = params.copy(splitStrength = it)
                            }
                        }

                        ProEditorTab.DETAIL -> {
                            ProGradeSlider("Clarity (Local Contrast)", params.clarity, 0f..100f, "${params.clarity.roundToInt()}") {
                                params = params.copy(clarity = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Unsharp Mask Sharpen", params.sharpen, 0f..100f, "${params.sharpen.roundToInt()}") {
                                params = params.copy(sharpen = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Bridal Orton Dream Glow", params.ortonGlow, 0f..100f, "${params.ortonGlow.roundToInt()}") {
                                params = params.copy(ortonGlow = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Cinematic Vignette", params.vignette, 0f..100f, "${params.vignette.roundToInt()}") {
                                params = params.copy(vignette = it, presetName = "Custom Grade")
                            }
                            ProGradeSlider("Analog 35mm Film Grain", params.filmGrain, 0f..100f, "${params.filmGrain.roundToInt()}") {
                                params = params.copy(filmGrain = it, presetName = "Custom Grade")
                            }
                        }

                        ProEditorTab.TRANSFORM -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    onClick = { pushParams(params.copy(rotate90Steps = (params.rotate90Steps + 3) % 4)) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF1A2230),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = "Rotate Left", tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("-90°", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Surface(
                                    onClick = { pushParams(params.copy(rotate90Steps = (params.rotate90Steps + 1) % 4)) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF1A2230),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate Right", tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("+90°", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Surface(
                                    onClick = { pushParams(params.copy(flipH = !params.flipH)) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (params.flipH) DeepNavyTeal else Color(0xFF1A2230),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Flip, contentDescription = "Flip Horizontal", tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Flip H", color = Color.White, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                            ProGradeSlider("Horizon Straighten", params.straightenDeg, -15f..15f, "${String.format(Locale.US, "%+.1f", params.straightenDeg)}°") {
                                params = params.copy(straightenDeg = it)
                            }
                            Text("Aspect Ratio Crop", style = MaterialTheme.typography.labelMedium, color = ChampagneGold)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AspectCropMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = params.cropMode == mode,
                                        onClick = { pushParams(params.copy(cropMode = mode)) },
                                        label = { Text(mode.label) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Export & Publish Bottom Action Bar
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MagneticActionButton(
                        text = if (isRenderingExport) "Rendering..." else "Export JPEG",
                        icon = Icons.Rounded.Download,
                        containerColor = Color(0xFF1E293B),
                        contentColor = Color.White,
                        shimmerEnabled = false,
                        enabled = !isRenderingExport && sourceBitmap != null,
                        testTagName = "pro_editor_export_button",
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f),
                        onClick = { renderFullResAndInvoke(onExportLosslessJpeg) }
                    )
                    MagneticActionButton(
                        text = if (isRenderingExport) "Publishing..." else "Publish to Vault",
                        icon = Icons.Rounded.CloudUpload,
                        containerColor = DeepNavyTeal,
                        contentColor = Color.White,
                        borderColor = ChampagneGold.copy(alpha = 0.7f),
                        enabled = !isRenderingExport && sourceBitmap != null,
                        testTagName = "pro_editor_publish_button",
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1.3f),
                        onClick = { renderFullResAndInvoke(onPublishEditedToVault) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProGradeSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
            Text(text = valueLabel, style = MaterialTheme.typography.labelSmall, color = ChampagneGold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ChampagneGold,
                activeTrackColor = ChampagneGold,
                inactiveTrackColor = Color.White.copy(alpha = 0.2f)
            ),
            modifier = Modifier.height(34.dp)
        )
    }
}

@Composable
private fun RgbHistogramCanvas(
    hist: RgbHistogramData,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val bins = hist.r.size
        if (bins < 2) return@Canvas
        val stepX = size.width / (bins - 1)

        fun drawChannel(values: FloatArray, color: Color) {
            val path = Path().apply {
                moveTo(0f, size.height)
                values.forEachIndexed { idx, v ->
                    lineTo(idx * stepX, size.height * (1f - v.coerceIn(0f, 1f)))
                }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path = path, color = color)
        }

        drawChannel(hist.r, Color(0x66EF4444))
        drawChannel(hist.g, Color(0x6610B981))
        drawChannel(hist.b, Color(0x663B82F6))
    }
}
