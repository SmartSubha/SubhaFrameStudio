package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.data.AdminExperienceMode
import com.example.data.StudioConstants
import com.example.data.VaultPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Context.studioDataStore by preferencesDataStore(name = "subhaframe_session_prefs")

data class PersistedSessionState(
    val selectedFolderTab: String = "All Photos",
    val adminModeName: String = AdminExperienceMode.ADMIN_COMMAND.name,
    val soundEnabled: Boolean = true
)

class SessionStateStore(private val context: Context) {
    private val KEY_FOLDER = stringPreferencesKey("selected_folder_tab")
    private val KEY_ADMIN_MODE = stringPreferencesKey("admin_mode")
    private val KEY_SOUND = booleanPreferencesKey("sound_enabled")

    val sessionFlow: Flow<PersistedSessionState> = context.studioDataStore.data.map { prefs ->
        PersistedSessionState(
            selectedFolderTab = prefs[KEY_FOLDER] ?: "All Photos",
            adminModeName = prefs[KEY_ADMIN_MODE] ?: AdminExperienceMode.ADMIN_COMMAND.name,
            soundEnabled = prefs[KEY_SOUND] ?: true
        )
    }

    suspend fun saveSelectedFolderTab(tab: String) {
        context.studioDataStore.edit { it[KEY_FOLDER] = tab }
    }

    suspend fun saveAdminMode(mode: AdminExperienceMode) {
        context.studioDataStore.edit { it[KEY_ADMIN_MODE] = mode.name }
    }

    suspend fun saveSoundEnabled(enabled: Boolean) {
        context.studioDataStore.edit { it[KEY_SOUND] = enabled }
    }
}

object NetworkStatusMonitor {
    fun isCurrentlyOnline(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun observeOnlineStatus(context: Context): Flow<Boolean> = callbackFlow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (cm == null) {
            trySend(true)
            close()
            return@callbackFlow
        }
        trySend(isCurrentlyOnline(context))
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onLost(network: Network) {
                trySend(isCurrentlyOnline(context))
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
            }
        }
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            cm.registerNetworkCallback(req, callback)
        } catch (_: Exception) {
            trySend(true)
        }
        awaitClose {
            try {
                cm.unregisterNetworkCallback(callback)
            } catch (_: Exception) {
            }
        }
    }.distinctUntilChanged()
}

object AlbumPdfExporter {
    suspend fun exportAlbumSelectionPdf(
        context: Context,
        clientName: String,
        clientEmail: String,
        albumTitle: String,
        finishStyle: String,
        notes: String,
        selectedPhotos: List<VaultPhoto>,
        loadThumbBitmap: suspend (VaultPhoto) -> Bitmap?
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (selectedPhotos.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Select at least one favorited photo to export PDF."))
            }

            val pdf = PdfDocument()
            val pageWidth = 595 // A4 width at 72dpi
            val pageHeight = 842 // A4 height at 72dpi

            val bgPaint = Paint().apply { color = Color.parseColor("#F7F6F2") }
            val headerBgPaint = Paint().apply { color = Color.parseColor("#0D1114") }
            val goldPaint = Paint().apply {
                color = Color.parseColor("#C89B54")
                strokeWidth = 2f
                style = Paint.Style.STROKE
            }
            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val subPaint = Paint().apply {
                color = Color.parseColor("#C89B54")
                textSize = 10f
                letterSpacing = 0.16f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val headingPaint = Paint().apply {
                color = Color.parseColor("#111827")
                textSize = 14f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = Color.parseColor("#4B5563")
                textSize = 10.5f
                isAntiAlias = true
            }
            val cardPaint = Paint().apply {
                color = Color.WHITE
                isAntiAlias = true
            }
            val borderPaint = Paint().apply {
                color = Color.parseColor("#E5E2DC")
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }

            val logoBmp = BitmapFactory.decodeResource(context.resources, R.drawable.img_subhaframe_logo_circle)
            val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())

            var pageNum = 1
            var page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            var canvas: Canvas = page.canvas

            fun drawPageBase(isFirst: Boolean) {
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), pageHeight.toFloat(), bgPaint)
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), if (isFirst) 104f else 62f, headerBgPaint)
                if (logoBmp != null) {
                    val sz = if (isFirst) 62 else 38
                    canvas.drawBitmap(logoBmp, null, Rect(28, 18, 28 + sz, 18 + sz), null)
                }
                val textX = if (isFirst) 104f else 78f
                canvas.drawText("SubhaFrame Studio", textX, if (isFirst) 48f else 36f, titlePaint)
                canvas.drawText(StudioConstants.BRAND_TRADEMARK, textX, if (isFirst) 68f else 50f, subPaint)
                if (isFirst) {
                    val rightPaint = Paint(bodyPaint).apply { color = Color.parseColor("#D1D5DB"); textAlign = Paint.Align.RIGHT }
                    canvas.drawText("ALBUM PRINT SHEET", pageWidth - 28f, 46f, rightPaint)
                    canvas.drawText(dateStr, pageWidth - 28f, 64f, rightPaint)
                }
            }

            drawPageBase(isFirst = true)
            var cursorY = 128f

            // Client & Album Summary Card
            canvas.drawRoundRect(28f, cursorY, pageWidth - 28f, cursorY + 92f, 12f, 12f, cardPaint)
            canvas.drawRoundRect(28f, cursorY, pageWidth - 28f, cursorY + 92f, 12f, 12f, borderPaint)
            canvas.drawText("Album Title: $albumTitle", 44f, cursorY + 24f, headingPaint)
            canvas.drawText("Client: $clientName ($clientEmail)", 44f, cursorY + 44f, bodyPaint)
            canvas.drawText("Preferred Print Finish: $finishStyle  •  Selected Frames: ${selectedPhotos.size}", 44f, cursorY + 62f, bodyPaint)
            if (notes.isNotBlank()) {
                canvas.drawText("Studio Notes: ${notes.take(86)}", 44f, cursorY + 80f, bodyPaint)
            }
            cursorY += 112f

            selectedPhotos.forEachIndexed { idx, photo ->
                if (cursorY > pageHeight - 108f) {
                    pdf.finishPage(page)
                    pageNum++
                    page = pdf.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                    canvas = page.canvas
                    drawPageBase(isFirst = false)
                    cursorY = 84f
                }

                canvas.drawRoundRect(28f, cursorY, pageWidth - 28f, cursorY + 76f, 10f, 10f, cardPaint)
                canvas.drawRoundRect(28f, cursorY, pageWidth - 28f, cursorY + 76f, 10f, 10f, borderPaint)

                val thumb = loadThumbBitmap(photo)
                if (thumb != null) {
                    canvas.drawBitmap(thumb, null, Rect(38, (cursorY + 8).toInt(), 98, (cursorY + 68).toInt()), null)
                } else {
                    canvas.drawRect(38f, cursorY + 8f, 98f, cursorY + 68f, goldPaint)
                }

                canvas.drawText("${idx + 1}. ${photo.title.take(46)}", 112f, cursorY + 26f, headingPaint)
                canvas.drawText(
                    "Folder: ${photo.folder}  •  Resolution: ${photo.widthPx}x${photo.heightPx}  •  ${photo.fileSizeLabel}",
                    112f,
                    cursorY + 45f,
                    bodyPaint
                )
                canvas.drawText(
                    "EXIF: ${photo.exifCamera} • ${photo.exifLens} • ${photo.exifAperture} • ${photo.exifIso}",
                    112f,
                    cursorY + 62f,
                    bodyPaint
                )
                cursorY += 86f
            }

            pdf.finishPage(page)
            val out = ByteArrayOutputStream()
            pdf.writeTo(out)
            pdf.close()

            val fileName = "SubhaFrame_Album_${System.currentTimeMillis() % 100000}.pdf"
            savePdfBytesToDownloads(context, fileName, out.toByteArray())
            Result.success(fileName)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun savePdfBytesToDownloads(context: Context, fileName: String, bytes: ByteArray) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/SubhaFrameStudio")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create Downloads PDF entry")
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
        } else {
            val dir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "SubhaFrameStudio")
            dir.mkdirs()
            FileOutputStream(File(dir, fileName)).use { it.write(bytes) }
        }
    }

    fun buildTextSummary(
        clientName: String,
        albumTitle: String,
        finishStyle: String,
        notes: String,
        photos: List<VaultPhoto>
    ): String = buildString {
        appendLine("SUBHA Frame STUDIO — ${StudioConstants.BRAND_TRADEMARK}")
        appendLine("Album Selection & Mood Board Summary")
        appendLine("----------------------------------------")
        appendLine("Album: $albumTitle")
        appendLine("Client: $clientName")
        appendLine("Print Finish: $finishStyle")
        appendLine("Total Selected Frames: ${photos.size}")
        if (notes.isNotBlank()) appendLine("Notes: $notes")
        appendLine()
        photos.forEachIndexed { i, p ->
            appendLine("${i + 1}. ${p.title} [${p.folder}] (${p.widthPx}x${p.heightPx}, ${p.exifCamera})")
        }
        appendLine()
        appendLine("Studio WhatsApp: ${StudioConstants.DEFAULT_WHATSAPP_URL}")
    }

    fun shareTextSummary(context: Context, summary: String) {
        try {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "SubhaFrame Studio — Album Selection List")
                putExtra(Intent.EXTRA_TEXT, summary)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(send, "Share Album Selection").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
        }
    }
}
