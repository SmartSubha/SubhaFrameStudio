package com.example.util

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Geocoder
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import com.example.data.StudioConstants
import com.example.data.VaultPhoto
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class ProcessedUploadMedia(
    val title: String,
    val mediaType: String, // "PHOTO" or "VIDEO"
    val mimeType: String,
    val originalChunksBase64: List<String>,
    val thumbnailBase64: String,
    val rawOriginalBytes: ByteArray,
    val videoDurationLabel: String,
    val exifCamera: String,
    val exifLens: String,
    val exifAperture: String,
    val exifShutter: String,
    val exifIso: String,
    val widthPx: Long,
    val heightPx: Long,
    val fileSizeLabel: String
)

data class VerifiedLocationResult(
    val lat: Double,
    val lng: Double,
    val label: String
)

object LocalVaultCache {
    private fun cacheDir(context: Context): File =
        File(context.filesDir, "lossless_vault_cache").apply { mkdirs() }

    fun saveCachedMedia(context: Context, key: String, bytes: ByteArray, ext: String): File {
        val safe = key.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val file = File(cacheDir(context), "$safe.$ext")
        FileOutputStream(file).use { it.write(bytes) }
        return file
    }

    fun getCachedMedia(context: Context, key: String, ext: String): File? {
        val safe = key.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val file = File(cacheDir(context), "$safe.$ext")
        return if (file.exists() && file.length() > 0L) file else null
    }
}

object ExifAndImageProcessor {
    // 540 KB raw bytes => ~720 KB Base64 per Firestore chunk doc (strictly under 850KB rule limit)
    private const val RAW_CHUNK_SIZE = 540_000
    private const val MAX_CHUNKS = 45 // Up to ~24MB direct lossless Firestore sync per file

    private fun chunkBytesToBase64(bytes: ByteArray): List<String> {
        if (bytes.isEmpty()) return emptyList()
        val chunks = mutableListOf<String>()
        var offset = 0
        while (offset < bytes.size && chunks.size < MAX_CHUNKS) {
            val len = minOf(RAW_CHUNK_SIZE, bytes.size - offset)
            val slice = bytes.copyOfRange(offset, offset + len)
            chunks.add(Base64.encodeToString(slice, Base64.NO_WRAP))
            offset += len
        }
        return chunks
    }

    private fun formatFileSize(byteCount: Int): String {
        val mb = byteCount / (1024.0 * 1024.0)
        return if (mb >= 1.0) String.format(Locale.US, "%.1f MB Lossless", mb)
        else String.format(Locale.US, "%d KB Lossless", maxOf(1, byteCount / 1024))
    }

    suspend fun processLosslessMedia(
        context: Context,
        uri: Uri,
        fallbackTitle: String
    ): ProcessedUploadMedia = withContext(Dispatchers.IO) {
        val detectedMime = context.contentResolver.getType(uri) ?: "image/jpeg"
        val isVideo = detectedMime.startsWith("video/", ignoreCase = true)

        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: ByteArray(0)
        val sizeLabel = formatFileSize(rawBytes.size)

        if (isVideo) {
            var width = 1920L
            var height = 1080L
            var durationLabel = "00:00"
            var thumbB64 = ""
            try {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
                val totalSec = (durMs / 1000L).coerceAtLeast(0L)
                durationLabel = String.format(Locale.US, "%02d:%02d", totalSec / 60L, totalSec % 60L)
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toLongOrNull() ?: 1920L
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toLongOrNull() ?: 1080L
                val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.frameAtTime
                retriever.release()
                if (frame != null) {
                    val scaled = scaleBitmapMax(frame, 960)
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    thumbB64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                }
            } catch (_: Exception) {
            }

            if (thumbB64.isBlank()) {
                val fallback = Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)
                val out = ByteArrayOutputStream()
                fallback.compress(Bitmap.CompressFormat.JPEG, 70, out)
                thumbB64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            }

            val chunks = chunkBytesToBase64(rawBytes)
            ProcessedUploadMedia(
                title = fallbackTitle.take(120),
                mediaType = "VIDEO",
                mimeType = detectedMime.take(60),
                originalChunksBase64 = chunks,
                thumbnailBase64 = thumbB64,
                rawOriginalBytes = rawBytes,
                videoDurationLabel = durationLabel,
                exifCamera = "Cinema Lossless Video",
                exifLens = "${width}×${height}",
                exifAperture = "RAW Master",
                exifShutter = durationLabel,
                exifIso = "Zero-Loss",
                widthPx = width.coerceIn(0L, 20000L),
                heightPx = height.coerceIn(0L, 20000L),
                fileSizeLabel = sizeLabel.take(40)
            )
        } else {
            var camera = "Studio DSLR"
            var lens = "50mm Prime"
            var aperture = "f/1.8"
            var shutter = "1/500s"
            var iso = "ISO 100"

            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val exif = ExifInterface(stream)
                    val make = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim().orEmpty()
                    val model = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim().orEmpty()
                    if (model.isNotEmpty()) {
                        camera = if (make.isNotEmpty() && !model.startsWith(make, ignoreCase = true)) {
                            "$make $model"
                        } else model
                    }
                    exif.getAttribute(ExifInterface.TAG_F_NUMBER)?.let { aperture = "f/$it" }
                    exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME)?.toDoubleOrNull()?.let { expTime ->
                        shutter = if (expTime > 0 && expTime < 1.0) "1/${(1.0 / expTime).toInt()}s" else "${expTime}s"
                    }
                    (exif.getAttribute("PhotographicSensitivity") ?: exif.getAttribute("ISOSpeedRatings"))?.let { iso = "ISO $it" }
                    exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH)?.let { fl ->
                        val parts = fl.split("/")
                        val mm = if (parts.size == 2 && (parts[1].toDoubleOrNull() ?: 0.0) > 0) {
                            (parts[0].toDouble() / parts[1].toDouble()).toInt()
                        } else fl.toDoubleOrNull()?.toInt()
                        if (mm != null && mm > 0) lens = "${mm}mm $aperture"
                    }
                }
            } catch (_: Exception) {
            }

            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
            val originalWidth = boundsOpts.outWidth.toLong().coerceAtLeast(1200L)
            val originalHeight = boundsOpts.outHeight.toLong().coerceAtLeast(1600L)

            // Fast preview thumbnail for smooth 60fps masonry scrolling
            var sampleSize = 1
            while ((boundsOpts.outWidth / sampleSize) > 1080 || (boundsOpts.outHeight / sampleSize) > 1080) {
                sampleSize *= 2
            }
            val thumbBmp = BitmapFactory.decodeByteArray(
                rawBytes,
                0,
                rawBytes.size,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            ) ?: Bitmap.createBitmap(800, 1000, Bitmap.Config.ARGB_8888)
            var q = 84
            var thumbBytes: ByteArray
            do {
                val out = ByteArrayOutputStream()
                thumbBmp.compress(Bitmap.CompressFormat.JPEG, q, out)
                thumbBytes = out.toByteArray()
                q -= 10
            } while (thumbBytes.size > 380_000 && q >= 44)
            val thumbB64 = Base64.encodeToString(thumbBytes, Base64.NO_WRAP)

            // Store FULL 100% lossless original bytes across Firestore chunks!
            val originalChunks = chunkBytesToBase64(rawBytes)

            ProcessedUploadMedia(
                title = fallbackTitle.take(120),
                mediaType = "PHOTO",
                mimeType = detectedMime.take(60),
                originalChunksBase64 = originalChunks,
                thumbnailBase64 = thumbB64,
                rawOriginalBytes = rawBytes,
                videoDurationLabel = "",
                exifCamera = camera.take(80),
                exifLens = lens.take(80),
                exifAperture = aperture.take(30),
                exifShutter = shutter.take(30),
                exifIso = iso.take(30),
                widthPx = originalWidth.coerceIn(0L, 20000L),
                heightPx = originalHeight.coerceIn(0L, 20000L),
                fileSizeLabel = sizeLabel.take(40)
            )
        }
    }

    private fun scaleBitmapMax(src: Bitmap, maxDim: Int): Bitmap {
        val maxCur = maxOf(src.width, src.height)
        if (maxCur <= maxDim) return src
        val ratio = maxDim.toFloat() / maxCur.toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (src.width * ratio).toInt().coerceAtLeast(1),
            (src.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    suspend fun encodeSmallAssetPngOrJpeg(
        context: Context,
        uri: Uri,
        maxPx: Int = 512,
        preserveAlpha: Boolean = false
    ): String? = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@withContext null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
            var sample = 1
            while ((bounds.outWidth / sample) > maxPx || (bounds.outHeight / sample) > maxPx) {
                sample *= 2
            }
            val bmp = BitmapFactory.decodeByteArray(
                raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return@withContext null
            val out = ByteArrayOutputStream()
            if (preserveAlpha) {
                bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
            } else {
                bmp.compress(Bitmap.CompressFormat.JPEG, 78, out)
            }
            val bytes = out.toByteArray()
            if (bytes.size > 240_000) {
                val out2 = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 60, out2)
                Base64.encodeToString(out2.toByteArray(), Base64.NO_WRAP)
            } else {
                Base64.encodeToString(bytes, Base64.NO_WRAP)
            }
        } catch (_: Exception) {
            null
        }
    }
}

object SoundNotificationEngine {
    private var ambientJob: Job? = null

    fun playSoftChime(scope: CoroutineScope) {
        scope.launch(Dispatchers.Default) {
            try {
                val sampleRate = 22050
                val durationSec = 0.45
                val numSamples = (sampleRate * durationSec).toInt()
                val buffer = ShortArray(numSamples)
                val f1 = 659.25
                val f2 = 987.77
                for (i in 0 until numSamples) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-t * 7.5)
                    val s1 = sin(2.0 * PI * f1 * t) * 0.5
                    val s2 = if (t > 0.08) sin(2.0 * PI * f2 * (t - 0.08)) * 0.4 else 0.0
                    buffer[i] = ((s1 + s2) * env * 9000.0).toInt().coerceIn(-32767, 32767).toShort()
                }
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(buffer, 0, buffer.size)
                track.play()
                kotlinx.coroutines.delay(500)
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    fun startAmbientPad(scope: CoroutineScope) {
        stopAmbientPad()
        ambientJob = scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val chunkSamples = sampleRate / 2
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(chunkSamples * 2)
            var track: AudioTrack? = null
            try {
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                track.play()
                val buf = ShortArray(chunkSamples)
                var sampleCursor = 0L
                val chords = listOf(
                    doubleArrayOf(220.0, 277.18, 329.63),
                    doubleArrayOf(196.0, 246.94, 293.66),
                    doubleArrayOf(146.83, 220.0, 293.66),
                    doubleArrayOf(164.81, 246.94, 329.63)
                )
                while (isActive) {
                    val chordIdx = ((sampleCursor / (sampleRate * 4)) % chords.size).toInt()
                    val freqs = chords[chordIdx]
                    for (i in 0 until chunkSamples) {
                        val t = (sampleCursor + i).toDouble() / sampleRate
                        val swell = 0.5 + 0.5 * sin(2.0 * PI * 0.125 * t)
                        val wave = (sin(2.0 * PI * freqs[0] * t) +
                            0.7 * sin(2.0 * PI * freqs[1] * t) +
                            0.5 * sin(2.0 * PI * freqs[2] * t)) / 2.2
                        buf[i] = (wave * swell * 2800.0).toInt().coerceIn(-32767, 32767).toShort()
                    }
                    sampleCursor += chunkSamples
                    track.write(buf, 0, buf.size)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    fun stopAmbientPad() {
        ambientJob?.cancel()
        ambientJob = null
    }
}

object LosslessDownloadManager {
    private val httpClient = OkHttpClient()

    suspend fun fetchOriginalBytes(
        context: Context,
        photo: VaultPhoto,
        loadReassembledBytes: suspend (String, Long) -> ByteArray?
    ): ByteArray? = withContext(Dispatchers.IO) {
        try {
            val source = if (!photo.isVideoAsset() && photo.hasEditedVersion && photo.editedImageSource.isNotBlank()) {
                photo.editedImageSource
            } else {
                photo.imageSource
            }
            val ext = if (photo.isVideoAsset()) "mp4" else "jpg"
            LocalVaultCache.getCachedMedia(context, "${photo.id}_${source.hashCode()}", ext)?.let { cached ->
                return@withContext cached.readBytes()
            }

            val bytes = when {
                source.startsWith("res:") -> {
                    val resId = StudioConstants.resolveBundledDrawable(source) ?: return@withContext null
                    context.resources.openRawResource(resId).use { it.readBytes() }
                }
                source.startsWith("blob:") -> {
                    val blobId = source.removePrefix("blob:")
                    val chunks = if (source == photo.imageSource) photo.chunkCount.coerceAtLeast(1L) else 1L
                    loadReassembledBytes(blobId, chunks)
                }
                source.startsWith("http://") || source.startsWith("https://") -> {
                    val req = Request.Builder().url(source).build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) resp.body?.bytes() else null
                    }
                }
                else -> null
            }
            if (bytes != null && bytes.isNotEmpty()) {
                LocalVaultCache.saveCachedMedia(context, "${photo.id}_${source.hashCode()}", bytes, ext)
            }
            bytes
        } catch (_: Exception) {
            null
        }
    }

    suspend fun resolveCachedVideoFile(
        context: Context,
        photo: VaultPhoto,
        loadReassembledBytes: suspend (String, Long) -> ByteArray?
    ): File? = withContext(Dispatchers.IO) {
        val key = "${photo.id}_${photo.imageSource.hashCode()}"
        LocalVaultCache.getCachedMedia(context, key, "mp4")?.let { return@withContext it }
        val bytes = fetchOriginalBytes(context, photo, loadReassembledBytes) ?: return@withContext null
        LocalVaultCache.saveCachedMedia(context, key, bytes, "mp4")
    }

    suspend fun downloadSingleOriginal(
        context: Context,
        photo: VaultPhoto,
        loadReassembledBytes: suspend (String, Long) -> ByteArray?
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bytes = fetchOriginalBytes(context, photo, loadReassembledBytes)
                ?: return@withContext Result.failure(IllegalStateException("Original lossless file unavailable"))
            val safeName = photo.title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(40)
            val ext = if (photo.isVideoAsset()) "mp4" else "jpg"
            val mime = if (photo.isVideoAsset()) (photo.mimeType.ifBlank { "video/mp4" }) else "image/jpeg"
            val fileName = "SubhaFrame_${safeName}_${System.currentTimeMillis() % 10000}.$ext"
            saveBytesToDownloads(context, fileName, mime, bytes)
            Result.success(fileName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun downloadVaultZip(
        context: Context,
        photos: List<VaultPhoto>,
        loadReassembledBytes: suspend (String, Long) -> ByteArray?
    ): Result<Pair<String, Int>> = withContext(Dispatchers.IO) {
        try {
            if (photos.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("No unlocked items available for ZIP"))
            }
            val zipOutBytes = ByteArrayOutputStream()
            var count = 0
            ZipOutputStream(zipOutBytes).use { zos ->
                photos.forEachIndexed { idx, photo ->
                    val bytes = fetchOriginalBytes(context, photo, loadReassembledBytes)
                    if (bytes != null && bytes.isNotEmpty()) {
                        val safeName = photo.title.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(36)
                        val ext = if (photo.isVideoAsset()) "mp4" else "jpg"
                        val entry = ZipEntry("${idx + 1}_${safeName}.$ext")
                        zos.putNextEntry(entry)
                        zos.write(bytes)
                        zos.closeEntry()
                        count++
                    }
                }
            }
            if (count == 0) {
                return@withContext Result.failure(IllegalStateException("Could not collect lossless media for ZIP"))
            }
            val zipFileName = "SubhaFrame_Vault_${System.currentTimeMillis() % 100000}.zip"
            saveBytesToDownloads(context, zipFileName, "application/zip", zipOutBytes.toByteArray())
            Result.success(zipFileName to count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun saveBytesToDownloads(context: Context, fileName: String, mimeType: String, bytes: ByteArray) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/SubhaFrameStudio")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create Downloads entry")
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "SubhaFrameStudio")
            dir.mkdirs()
            FileOutputStream(File(dir, fileName)).use { it.write(bytes) }
        }
    }
}

object LocationVerificationHelper {
    @SuppressLint("MissingPermission")
    suspend fun fetchVerifiedLocation(context: Context): Result<VerifiedLocationResult> =
        withContext(Dispatchers.IO) {
            try {
                val fused = LocationServices.getFusedLocationProviderClient(context)
                val cts = CancellationTokenSource()
                val loc = try {
                    fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token).await()
                } catch (_: Exception) {
                    null
                } ?: try {
                    fused.lastLocation.await()
                } catch (_: Exception) {
                    null
                }

                if (loc == null) {
                    return@withContext Result.failure(
                        IllegalStateException("GPS signal unavailable. Enable Location Services and retry.")
                    )
                }

                val label = resolveCityLabel(context, loc.latitude, loc.longitude)
                Result.success(VerifiedLocationResult(loc.latitude, loc.longitude, label))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun resolveCityLabel(context: Context, lat: Double, lng: Double): String {
        return try {
            @Suppress("DEPRECATION")
            val results = Geocoder(context, Locale.getDefault()).getFromLocation(lat, lng, 1)
            val addr = results?.firstOrNull()
            val parts = listOfNotNull(
                addr?.locality ?: addr?.subAdminArea,
                addr?.adminArea
            ).filter { it.isNotBlank() }
            if (parts.isNotEmpty()) parts.joinToString(", ")
            else String.format(Locale.US, "%.4f, %.4f", lat, lng)
        } catch (_: Exception) {
            String.format(Locale.US, "%.4f, %.4f", lat, lng)
        }
    }

    fun openExternalUrl(context: Context, url: String): Boolean {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openGoogleMapsPin(context: Context, lat: Double, lng: Double, label: String) {
        val encoded = Uri.encode(label.ifBlank { "Client Location" })
        val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encoded)")
        val fallback = Uri.parse("https://maps.google.com/?q=$lat,$lng")
        if (!openExternalUrl(context, uri.toString())) {
            openExternalUrl(context, fallback.toString())
        }
    }
}
