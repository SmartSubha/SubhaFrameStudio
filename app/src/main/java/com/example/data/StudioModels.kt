package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

object StudioConstants {
    val SUPER_ADMIN_EMAILS = setOf(
        "iamsubha4200@gmail.com",
        "sanpuianup88@gmail.com"
    )

    const val DEFAULT_RAZORPAY_URL = "https://razorpay.me/@subhajitsanpui"
    const val DEFAULT_WHATSAPP_NUMBER = "9641695332"
    const val DEFAULT_WHATSAPP_URL = "https://wa.me/919641695332"
    const val PORTFOLIO_URL = "https://smartsubha.ai.studio"
    const val BRAND_TRADEMARK = "SMART SUBHA ®"
    const val DEFAULT_PRICE_INR = 5L
    const val DEFAULT_STUDIO_NAME = "SubhaFrame Studio"
    const val CONFIG_DOC_ID = "main"

    val FOLDERS = listOf("Portraits", "Event Highlights", "Public Showcase", "Videos")
    val GALLERY_TABS = listOf(
        "All Photos",
        "Portraits",
        "Event Highlights",
        "Public Showcase",
        "Videos",
        "Album & Mood Board"
    )
    val ALBUM_FINISH_STYLES = listOf("Velvet Matte", "Metallic Silk", "Fine Art Linen")

    fun isSuperAdminEmail(email: String?): Boolean {
        if (email.isNullOrBlank()) return false
        return email.trim().lowercase() in SUPER_ADMIN_EMAILS
    }

    @DrawableRes
    fun resolveBundledDrawable(imageSource: String): Int? = null
}

enum class NotificationTargetScope(val wireValue: String, val label: String) {
    ALL("ALL", "All Users"),
    SPECIFIC("SPECIFIC", "Specific Client"),
    MULTI("MULTI", "Selected Clients");

    companion object {
        fun fromWire(raw: String?): NotificationTargetScope =
            entries.firstOrNull { it.wireValue == raw } ?: ALL
    }
}

enum class PhotoVisibility(val wireValue: String, val label: String) {
    SINGLE_CLIENT("SINGLE_CLIENT", "Specific Client"),
    MULTI_CLIENT("MULTI_CLIENT", "Multi-Select Clients"),
    PUBLIC("PUBLIC", "All (Public Showcase)");

    companion object {
        fun fromWire(raw: String?): PhotoVisibility =
            entries.firstOrNull { it.wireValue == raw } ?: PUBLIC
    }
}

enum class AdminExperienceMode {
    ADMIN_COMMAND,
    NORMAL_USER_VIEW
}

@Keep
@IgnoreExtraProperties
data class StudioConfig(
    @DocumentId val id: String = StudioConstants.CONFIG_DOC_ID,
    val watermarkX: Double = 0.5,
    val watermarkY: Double = 0.5,
    val watermarkScale: Double = 0.32,
    val watermarkOpacity: Double = 0.72,
    val proofingMode: Boolean = true,
    val razorpayBaseUrl: String = StudioConstants.DEFAULT_RAZORPAY_URL,
    val pricePerPhoto: Long = StudioConstants.DEFAULT_PRICE_INR,
    val whatsappUrl: String = StudioConstants.DEFAULT_WHATSAPP_URL,
    val studioName: String = StudioConstants.DEFAULT_STUDIO_NAME,
    val customWatermarkData: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val phone: String = "",
    val avatarUrl: String = "",
    val onboardingComplete: Boolean = false,
    val darkModeEnabled: Boolean = true,
    val online: Boolean = false,
    val lastLat: Double = 0.0,
    val lastLng: Double = 0.0,
    val locationLabel: String = "",
    val gpsVerified: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultPhoto(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val shootInfo: String = "",
    val customTags: String = "",
    val folder: String = "Portraits",
    val mediaType: String = "PHOTO",
    val mimeType: String = "image/jpeg",
    val chunkCount: Long = 1L,
    val thumbnailSource: String = "",
    val videoDurationLabel: String = "",
    val visibility: String = "PUBLIC",
    val assignedUids: List<String> = emptyList(),
    val publicAccess: Boolean = true,
    val allowDownload: Boolean = false,
    val priceInr: Long = StudioConstants.DEFAULT_PRICE_INR,
    val imageSource: String = "",
    val editedImageSource: String = "",
    val hasEditedVersion: Boolean = false,
    val exifCamera: String = "Canon EOS R5",
    val exifLens: String = "50mm f/1.4",
    val exifAperture: String = "f/1.8",
    val exifShutter: String = "1/500s",
    val exifIso: String = "ISO 100",
    val widthPx: Long = 4000L,
    val heightPx: Long = 5333L,
    val fileSizeLabel: String = "5.4 MB",
    val proofingMode: Boolean = true,
    val uploadedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isVideoAsset(): Boolean = mediaType.equals("VIDEO", ignoreCase = true)
    fun displayPreviewSource(): String = when {
        isVideoAsset() && thumbnailSource.isNotBlank() -> thumbnailSource
        hasEditedVersion && editedImageSource.isNotBlank() -> editedImageSource
        thumbnailSource.isNotBlank() -> thumbnailSource
        else -> imageSource
    }
}

@Keep
@IgnoreExtraProperties
data class PhotoBlob(
    @DocumentId val id: String = "",
    val photoId: String = "",
    val variant: String = "ORIGINAL",
    val chunkIndex: Long = 0L,
    val base64Data: String = "",
    val mimeType: String = "image/jpeg",
    val publicAccess: Boolean = true,
    val assignedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PhotoFavorite(
    @DocumentId val id: String = "",
    val userId: String = "",
    val photoId: String = "",
    val clientName: String = "",
    val photoTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AlbumSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val clientEmail: String = "",
    val albumTitle: String = "",
    val finishStyle: String = "Velvet Matte",
    val notes: String = "",
    val photoIds: List<String> = emptyList(),
    val photoTitles: List<String> = emptyList(),
    val photoCount: Long = 0L,
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UnlockRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val clientEmail: String = "",
    val photoId: String = "",
    val photoTitle: String = "",
    val amountInr: Long = StudioConstants.DEFAULT_PRICE_INR,
    val transactionId: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EditRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clientName: String = "",
    val photoId: String = "",
    val photoTitle: String = "",
    val message: String = "",
    val status: String = "PENDING",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmailNotificationLog(
    @DocumentId val id: String = "",
    val recipientEmail: String = "",
    val recipientName: String = "",
    val eventType: String = "NEW_UPLOAD",
    val subject: String = "",
    val status: String = "QUEUED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudioNotification(
    @DocumentId val id: String = "",
    val title: String = "",
    val message: String = "",
    val targetScope: String = "ALL",
    val targetUids: List<String> = emptyList(),
    val broadcastAll: Boolean = true,
    val senderName: String = StudioConstants.BRAND_TRADEMARK,
    val senderUid: String = "",
    val priority: String = "NORMAL",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class DownloadProgressState(
    val photoId: String,
    val title: String,
    val progress: Float,
    val statusLabel: String
)

data class UploadMetadataConfig(
    val customTitle: String = "",
    val description: String = "",
    val shootInfo: String = "",
    val customTags: String = "",
    val folder: String = "Portraits",
    val visibility: PhotoVisibility = PhotoVisibility.PUBLIC,
    val assignedUids: List<String> = emptyList(),
    val lockDownload: Boolean = false,
    val proofingMode: Boolean = true
)

data class UploadProgressState(
    val totalFiles: Int,
    val completedFiles: Int,
    val failedFiles: Int = 0,
    val currentFileIndex: Int = 1,
    val currentFileName: String = "",
    val overallProgress: Float = 0f,
    val statusLabel: String = "",
    val isFinished: Boolean = false
)

data class StudioToastEvent(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val subtitle: String,
    val isAccent: Boolean = true
)
