package com.example.data

import android.content.Context
import android.util.Base64
import android.util.LruCache
import com.example.R
import com.example.util.LocalVaultCache
import com.example.util.ProcessedUploadMedia
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID

class SubhaFrameRepository(
    private val db: FirebaseFirestore,
    private val appContext: Context? = null,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ).apply {
            try {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
            } catch (_: IllegalStateException) {
            }
        },
        appContext = context.applicationContext
    )

    private val blobMemoryCache = LruCache<String, String>(28)

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun extractFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    // --- REAL-TIME STREAMS ---

    fun observeStudioConfig(): Flow<StudioConfig> = flow {
        val uid = requireUserId()
        val path = "studio_config/${StudioConstants.CONFIG_DOC_ID}"
        emitAll(
            db.collection("studio_config").document(StudioConstants.CONFIG_DOC_ID)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(StudioConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: StudioConfig()
                    } else {
                        StudioConfig()
                    }
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeAllClients(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePhotos(userId: String, isAdmin: Boolean): Flow<List<VaultPhoto>> = flow {
        val uid = requireUserId()
        val path = "photos"
        val stream = if (isAdmin) {
            db.collection("photos")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VaultPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
        } else {
            val publicFlow = db.collection("photos")
                .whereEqualTo("publicAccess", true)
                .snapshots()
                .map { it.toObjects(VaultPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            val assignedFlow = db.collection("photos")
                .whereArrayContains("assignedUids", userId)
                .snapshots()
                .map { it.toObjects(VaultPhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            combine(publicFlow, assignedFlow) { pub, assigned ->
                (pub + assigned)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
        }
        emitAll(
            stream.catch { error ->
                val fsErr = extractFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                val toLog = fsErr ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                }
                throw error
            }
        )
    }

    fun observeFavorites(userId: String, isAdmin: Boolean): Flow<List<PhotoFavorite>> = flow {
        val uid = requireUserId()
        val path = "favorites"
        val query = if (isAdmin) {
            db.collection("favorites")
        } else {
            db.collection("favorites").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(PhotoFavorite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeAlbumSubmissions(userId: String, isAdmin: Boolean): Flow<List<AlbumSubmission>> = flow {
        val uid = requireUserId()
        val path = "album_submissions"
        val query = if (isAdmin) {
            db.collection("album_submissions")
        } else {
            db.collection("album_submissions").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(AlbumSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUnlockRequests(userId: String, isAdmin: Boolean): Flow<List<UnlockRequest>> = flow {
        val uid = requireUserId()
        val path = "unlock_requests"
        val query = if (isAdmin) {
            db.collection("unlock_requests")
        } else {
            db.collection("unlock_requests").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(UnlockRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeEditRequests(userId: String, isAdmin: Boolean): Flow<List<EditRequest>> = flow {
        val uid = requireUserId()
        val path = "edit_requests"
        val query = if (isAdmin) {
            db.collection("edit_requests")
        } else {
            db.collection("edit_requests").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(EditRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeEmailNotifications(): Flow<List<EmailNotificationLog>> = flow {
        val uid = requireUserId()
        val path = "email_notifications"
        emitAll(
            db.collection("email_notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(EmailNotificationLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = extractFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun getPhotoBlobBase64(blobId: String): String? {
        blobMemoryCache.get(blobId)?.let { return it }
        return try {
            requireUserId()
            val snap = db.collection("photo_blobs").document(blobId).get().await()
            val data = snap.getString("base64Data")
            if (!data.isNullOrBlank()) {
                blobMemoryCache.put(blobId, data)
            }
            data
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "photo_blobs/$blobId")
            null
        }
    }

    /**
     * Reassembles multi-chunk lossless photo/video binary payloads seamlessly.
     */
    suspend fun loadReassembledBlobBytes(baseBlobId: String, chunkCount: Long): ByteArray? =
        withContext(Dispatchers.IO) {
            try {
                requireUserId()
                if (chunkCount <= 1L) {
                    val b64 = getPhotoBlobBase64(baseBlobId) ?: return@withContext null
                    return@withContext Base64.decode(b64, Base64.DEFAULT)
                }
                val prefix = if (baseBlobId.endsWith("_chunk_0")) {
                    baseBlobId.removeSuffix("_chunk_0")
                } else {
                    baseBlobId
                }
                val out = ByteArrayOutputStream()
                for (i in 0 until chunkCount) {
                    val chunkDocId = if (baseBlobId.endsWith("_chunk_0")) {
                        "${prefix}_chunk_$i"
                    } else if (i == 0L) {
                        baseBlobId
                    } else {
                        "${prefix}_chunk_$i"
                    }
                    val b64 = getPhotoBlobBase64(chunkDocId) ?: return@withContext null
                    out.write(Base64.decode(b64, Base64.DEFAULT))
                }
                out.toByteArray()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.GET, "photo_blobs/$baseBlobId")
                null
            }
        }

    // --- USER PROFILE & PRESENCE ---

    suspend fun ensureUserProfileExists(
        email: String,
        displayName: String,
        avatarUrl: String?,
        isAdmin: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { email.substringBefore("@") }.take(80)
                val payload = mutableMapOf<String, Any>(
                    "uid" to uid,
                    "email" to email.take(160),
                    "displayName" to safeName,
                    "phone" to "",
                    "onboardingComplete" to isAdmin,
                    "darkModeEnabled" to false,
                    "online" to true,
                    "gpsVerified" to isAdmin,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!avatarUrl.isNullOrBlank() && avatarUrl.length <= 350000) {
                    payload["avatarUrl"] = avatarUrl
                }
                if (isAdmin) {
                    payload["locationLabel"] = "Kolkata, WB • Studio HQ"
                    payload["lastLat"] = 22.5726
                    payload["lastLng"] = 88.3639
                }
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "online" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun completeClientOnboarding(
        displayName: String,
        phone: String,
        avatarUrl: String?,
        lat: Double,
        lng: Double,
        locationLabel: String
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().take(80),
                "phone" to phone.trim().take(30),
                "onboardingComplete" to true,
                "online" to true,
                "lastLat" to lat.coerceIn(-90.0, 90.0),
                "lastLng" to lng.coerceIn(-180.0, 180.0),
                "locationLabel" to locationLabel.take(160),
                "gpsVerified" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!avatarUrl.isNullOrBlank() && avatarUrl.length <= 350000) {
                updates["avatarUrl"] = avatarUrl
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGpsAndPresence(
        online: Boolean,
        lat: Double? = null,
        lng: Double? = null,
        locationLabel: String? = null,
        gpsVerified: Boolean? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid"
        return try {
            val updates = mutableMapOf<String, Any>(
                "online" to online,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (lat != null) updates["lastLat"] = lat.coerceIn(-90.0, 90.0)
            if (lng != null) updates["lastLng"] = lng.coerceIn(-180.0, 180.0)
            if (!locationLabel.isNullOrBlank()) updates["locationLabel"] = locationLabel.take(160)
            if (gpsVerified != null) updates["gpsVerified"] = gpsVerified
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateThemePreference(darkMode: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "darkModeEnabled" to darkMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN SEEDING & STUDIO CONFIG ---

    suspend fun seedInitialStudioShowcaseIfEmpty(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val configRef = db.collection("studio_config").document(StudioConstants.CONFIG_DOC_ID)
            val cfgSnap = configRef.get().await()
            if (!cfgSnap.exists()) {
                val cfgPayload = mapOf(
                    "watermarkX" to 0.5,
                    "watermarkY" to 0.5,
                    "watermarkScale" to 0.34,
                    "watermarkOpacity" to 0.72,
                    "proofingMode" to true,
                    "razorpayBaseUrl" to StudioConstants.DEFAULT_RAZORPAY_URL,
                    "pricePerPhoto" to StudioConstants.DEFAULT_PRICE_INR,
                    "whatsappUrl" to StudioConstants.DEFAULT_WHATSAPP_URL,
                    "studioName" to StudioConstants.DEFAULT_STUDIO_NAME,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                configRef.set(cfgPayload).await()
            } else {
                // Auto-upgrade legacy placeholder WhatsApp number to 9641695332
                val currentWa = cfgSnap.getString("whatsappUrl").orEmpty()
                if (currentWa.contains("919876543210") || currentWa.isBlank()) {
                    configRef.update(
                        mapOf(
                            "whatsappUrl" to StudioConstants.DEFAULT_WHATSAPP_URL,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            val existingPhotos = db.collection("photos").limit(1).get().await()
            if (existingPhotos.isEmpty) {
                val batch = db.batch()
                val starterFrames = listOf(
                    Triple("showcase_portrait_01", "Golden Hour Bridal Portrait", mapOf(
                        "folder" to "Portraits",
                        "mediaType" to "PHOTO",
                        "mimeType" to "image/jpeg",
                        "chunkCount" to 1L,
                        "visibility" to "PUBLIC",
                        "assignedUids" to emptyList<String>(),
                        "publicAccess" to true,
                        "allowDownload" to false,
                        "priceInr" to 5L,
                        "imageSource" to "res:img_showcase_portrait",
                        "hasEditedVersion" to false,
                        "exifCamera" to "Canon EOS 1500D",
                        "exifLens" to "85mm f/1.4",
                        "exifAperture" to "f/1.8",
                        "exifShutter" to "1/640s",
                        "exifIso" to "ISO 100",
                        "widthPx" to 3840L,
                        "heightPx" to 5120L,
                        "fileSizeLabel" to "6.8 MB RAW-JPG",
                        "proofingMode" to true
                    )),
                    Triple("showcase_couple_02", "Royal Archway Retouched Suite", mapOf(
                        "folder" to "Portraits",
                        "mediaType" to "PHOTO",
                        "mimeType" to "image/jpeg",
                        "chunkCount" to 1L,
                        "visibility" to "PUBLIC",
                        "assignedUids" to emptyList<String>(),
                        "publicAccess" to true,
                        "allowDownload" to true,
                        "priceInr" to 5L,
                        "imageSource" to "res:img_showcase_couple_before",
                        "editedImageSource" to "res:img_showcase_couple_after",
                        "hasEditedVersion" to true,
                        "exifCamera" to "Sony A7 IV",
                        "exifLens" to "50mm f/1.2 GM",
                        "exifAperture" to "f/1.8",
                        "exifShutter" to "1/500s",
                        "exifIso" to "ISO 160",
                        "widthPx" to 4200L,
                        "heightPx" to 5600L,
                        "fileSizeLabel" to "8.2 MB RAW-JPG",
                        "proofingMode" to false
                    )),
                    Triple("showcase_ceremony_03", "Courtyard Marigold Celebration", mapOf(
                        "folder" to "Event Highlights",
                        "mediaType" to "PHOTO",
                        "mimeType" to "image/jpeg",
                        "chunkCount" to 1L,
                        "visibility" to "PUBLIC",
                        "assignedUids" to emptyList<String>(),
                        "publicAccess" to true,
                        "allowDownload" to true,
                        "priceInr" to 5L,
                        "imageSource" to "res:img_showcase_ceremony",
                        "hasEditedVersion" to false,
                        "exifCamera" to "Nikon Z6 II",
                        "exifLens" to "35mm f/1.8 S",
                        "exifAperture" to "f/2.2",
                        "exifShutter" to "1/320s",
                        "exifIso" to "ISO 400",
                        "widthPx" to 5400L,
                        "heightPx" to 4050L,
                        "fileSizeLabel" to "7.1 MB RAW-JPG",
                        "proofingMode" to false
                    )),
                    Triple("showcase_editorial_04", "Heritage Archway Signature Proof", mapOf(
                        "folder" to "Public Showcase",
                        "mediaType" to "PHOTO",
                        "mimeType" to "image/jpeg",
                        "chunkCount" to 1L,
                        "visibility" to "PUBLIC",
                        "assignedUids" to emptyList<String>(),
                        "publicAccess" to true,
                        "allowDownload" to false,
                        "priceInr" to 5L,
                        "imageSource" to "res:img_showcase_couple_after",
                        "hasEditedVersion" to false,
                        "exifCamera" to "Canon EOS R5",
                        "exifLens" to "50mm f/1.8",
                        "exifAperture" to "f/1.8",
                        "exifShutter" to "1/500s",
                        "exifIso" to "ISO 100",
                        "widthPx" to 4500L,
                        "heightPx" to 6000L,
                        "fileSizeLabel" to "9.4 MB RAW-JPG",
                        "proofingMode" to true
                    ))
                )
                starterFrames.forEach { (docId, title, extra) ->
                    val payload = HashMap<String, Any>(extra).apply {
                        put("title", title)
                        put("uploadedByUid", uid)
                        put("createdAt", FieldValue.serverTimestamp())
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    batch.set(db.collection("photos").document(docId), payload)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "studio_config/main")
            Result.failure(e)
        }
    }

    suspend fun saveStudioConfig(config: StudioConfig): Result<Unit> {
        val path = "studio_config/${StudioConstants.CONFIG_DOC_ID}"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "watermarkX" to config.watermarkX.coerceIn(0.0, 1.0),
                "watermarkY" to config.watermarkY.coerceIn(0.0, 1.0),
                "watermarkScale" to config.watermarkScale.coerceIn(0.1, 1.0),
                "watermarkOpacity" to config.watermarkOpacity.coerceIn(0.05, 1.0),
                "proofingMode" to config.proofingMode,
                "razorpayBaseUrl" to config.razorpayBaseUrl.trim().ifBlank { StudioConstants.DEFAULT_RAZORPAY_URL }.take(200),
                "pricePerPhoto" to config.pricePerPhoto.coerceIn(1L, 100000L),
                "whatsappUrl" to config.whatsappUrl.trim().ifBlank { StudioConstants.DEFAULT_WHATSAPP_URL }.take(200),
                "studioName" to config.studioName.trim().ifBlank { StudioConstants.DEFAULT_STUDIO_NAME }.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (config.customWatermarkData.isNotBlank() && config.customWatermarkData.length <= 350000) {
                payload["customWatermarkData"] = config.customWatermarkData
            }
            db.collection("studio_config").document(StudioConstants.CONFIG_DOC_ID)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN LOSSLESS PHOTO & VIDEO UPLOADS + EXTERNAL HIGH-RES URL ---

    suspend fun uploadLosslessMedia(
        processed: ProcessedUploadMedia,
        folder: String,
        visibility: PhotoVisibility,
        assignedUids: List<String>,
        lockDownload: Boolean,
        priceInr: Long,
        proofingMode: Boolean
    ): Result<Unit> {
        val photoId = "${if (processed.mediaType == "VIDEO") "video" else "photo"}_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        return try {
            val uid = requireUserId()
            val publicAccess = visibility == PhotoVisibility.PUBLIC
            val safeAssigned = if (publicAccess) emptyList() else assignedUids.distinct().take(100)
            val safeFolder = when {
                processed.mediaType == "VIDEO" -> "Videos"
                folder in StudioConstants.FOLDERS -> folder
                else -> "Portraits"
            }

            // Write thumbnail blob
            val thumbBlobId = "${photoId}_thumb"
            blobMemoryCache.put(thumbBlobId, processed.thumbnailBase64)
            db.collection("photo_blobs").document(thumbBlobId).set(
                mapOf(
                    "photoId" to photoId,
                    "variant" to "THUMBNAIL",
                    "chunkIndex" to 0L,
                    "base64Data" to processed.thumbnailBase64,
                    "mimeType" to "image/jpeg",
                    "publicAccess" to publicAccess,
                    "assignedUids" to safeAssigned,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Write all lossless original binary chunks
            val chunks = processed.originalChunksBase64
            val variantName = if (processed.mediaType == "VIDEO") "VIDEO_CHUNK" else "ORIGINAL"
            chunks.forEachIndexed { idx, chunkB64 ->
                val chunkDocId = "${photoId}_chunk_$idx"
                blobMemoryCache.put(chunkDocId, chunkB64)
                db.collection("photo_blobs").document(chunkDocId).set(
                    mapOf(
                        "photoId" to photoId,
                        "variant" to variantName,
                        "chunkIndex" to idx.toLong(),
                        "base64Data" to chunkB64,
                        "mimeType" to processed.mimeType,
                        "publicAccess" to publicAccess,
                        "assignedUids" to safeAssigned,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val firstSource = "blob:${photoId}_chunk_0"
            // Cache raw lossless file locally right away
            appContext?.let { ctx ->
                val ext = if (processed.mediaType == "VIDEO") "mp4" else "jpg"
                LocalVaultCache.saveCachedMedia(ctx, "${photoId}_${firstSource.hashCode()}", processed.rawOriginalBytes, ext)
            }

            val photoPayload = mutableMapOf<String, Any>(
                "title" to processed.title.ifBlank { "Studio Delivery" }.take(120),
                "folder" to safeFolder,
                "mediaType" to processed.mediaType,
                "mimeType" to processed.mimeType,
                "chunkCount" to chunks.size.toLong().coerceAtLeast(1L),
                "thumbnailSource" to "blob:$thumbBlobId",
                "visibility" to visibility.wireValue,
                "assignedUids" to safeAssigned,
                "publicAccess" to publicAccess,
                "allowDownload" to !lockDownload,
                "priceInr" to priceInr.coerceIn(0L, 100000L),
                "imageSource" to firstSource,
                "hasEditedVersion" to false,
                "exifCamera" to processed.exifCamera,
                "exifLens" to processed.exifLens,
                "exifAperture" to processed.exifAperture,
                "exifShutter" to processed.exifShutter,
                "exifIso" to processed.exifIso,
                "widthPx" to processed.widthPx,
                "heightPx" to processed.heightPx,
                "fileSizeLabel" to processed.fileSizeLabel,
                "proofingMode" to proofingMode,
                "uploadedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (processed.videoDurationLabel.isNotBlank()) {
                photoPayload["videoDurationLabel"] = processed.videoDurationLabel
            }

            db.collection("photos").document(photoId).set(photoPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "photos/$photoId")
            Result.failure(e)
        }
    }

    suspend fun uploadExternalMediaLink(
        title: String,
        mediaUrl: String,
        isVideo: Boolean,
        folder: String,
        visibility: PhotoVisibility,
        assignedUids: List<String>,
        lockDownload: Boolean,
        priceInr: Long
    ): Result<Unit> {
        val photoId = "cloud_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        return try {
            val uid = requireUserId()
            val cleanUrl = mediaUrl.trim()
            require(cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://")) {
                "Enter a valid https:// link to your lossless photo or 4K video."
            }
            val publicAccess = visibility == PhotoVisibility.PUBLIC
            val safeAssigned = if (publicAccess) emptyList() else assignedUids.distinct().take(100)
            val safeFolder = if (isVideo) "Videos" else if (folder in StudioConstants.FOLDERS) folder else "Portraits"

            val payload = mutableMapOf<String, Any>(
                "title" to title.trim().ifBlank { if (isVideo) "4K Studio Film" else "Ultra-HD Master" }.take(120),
                "folder" to safeFolder,
                "mediaType" to if (isVideo) "VIDEO" else "PHOTO",
                "mimeType" to if (isVideo) "video/mp4" else "image/jpeg",
                "chunkCount" to 1L,
                "visibility" to visibility.wireValue,
                "assignedUids" to safeAssigned,
                "publicAccess" to publicAccess,
                "allowDownload" to !lockDownload,
                "priceInr" to priceInr.coerceIn(0L, 100000L),
                "imageSource" to cleanUrl.take(2000),
                "hasEditedVersion" to false,
                "exifCamera" to if (isVideo) "4K Cinema Master" else "Full-Frame RAW Master",
                "exifLens" to "Lossless Cloud Link",
                "exifAperture" to "f/1.4",
                "exifShutter" to if (isVideo) "60fps" else "1/500s",
                "exifIso" to "ISO 100",
                "widthPx" to if (isVideo) 3840L else 6000L,
                "heightPx" to if (isVideo) 2160L else 4000L,
                "fileSizeLabel" to "Unlimited Cloud Master",
                "proofingMode" to !isVideo,
                "uploadedByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isVideo) {
                payload["thumbnailSource"] = "res:img_showcase_ceremony"
                payload["videoDurationLabel"] = "4K UHD"
            }

            db.collection("photos").document(photoId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "photos/$photoId")
            Result.failure(e)
        }
    }

    /**
     * Publishes a color-graded output directly from the Pro Photo Editor onto a VaultPhoto
     * so clients immediately see the interactive Before / After Split Comparison Slider.
     */
    suspend fun publishGradedPhotoEdit(
        targetPhoto: VaultPhoto,
        gradedJpegBytes: ByteArray
    ): Result<Unit> {
        val blobId = "${targetPhoto.id}_graded_${System.currentTimeMillis() % 100000}"
        return try {
            requireUserId()
            val encoded = Base64.encodeToString(gradedJpegBytes, Base64.NO_WRAP)
            blobMemoryCache.put(blobId, encoded)
            val batch = db.batch()
            batch.set(
                db.collection("photo_blobs").document(blobId),
                mapOf(
                    "photoId" to targetPhoto.id,
                    "variant" to "EDITED",
                    "chunkIndex" to 0L,
                    "base64Data" to encoded,
                    "mimeType" to "image/jpeg",
                    "publicAccess" to targetPhoto.publicAccess,
                    "assignedUids" to targetPhoto.assignedUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("photos").document(targetPhoto.id),
                mapOf(
                    "editedImageSource" to "blob:$blobId",
                    "hasEditedVersion" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "photos/${targetPhoto.id}")
            Result.failure(e)
        }
    }

    suspend fun togglePhotoDownloadLock(photoId: String, allowDownload: Boolean): Result<Unit> {
        val path = "photos/$photoId"
        return try {
            requireUserId()
            db.collection("photos").document(photoId).update(
                mapOf(
                    "allowDownload" to allowDownload,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Full Admin Data Delete: removes photo/video metadata AND all associated lossless binary chunks.
     */
    suspend fun deletePhotoAndBlobs(photoId: String): Result<Unit> {
        val path = "photos/$photoId"
        return try {
            requireUserId()
            val relatedBlobs = db.collection("photo_blobs")
                .whereEqualTo("photoId", photoId)
                .get()
                .await()
            val batch = db.batch()
            relatedBlobs.documents.forEach { doc ->
                blobMemoryCache.remove(doc.id)
                batch.delete(doc.reference)
            }
            batch.delete(db.collection("photos").document(photoId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- CLIENT FAVORITES, ALBUM MOOD BOARD SUBMISSIONS, UNLOCK & EDIT REQUESTS ---

    suspend fun toggleFavorite(
        photo: VaultPhoto,
        clientName: String,
        currentlyFavorited: Boolean
    ): Result<Unit> {
        var path = "favorites"
        return try {
            val uid = requireUserId()
            val favId = "${uid}_${photo.id}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            path = "favorites/$favId"
            val docRef = db.collection("favorites").document(favId)
            if (currentlyFavorited) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "photoId" to photo.id,
                        "clientName" to clientName.ifBlank { "Client" }.take(80),
                        "photoTitle" to photo.title.ifBlank { "Studio Frame" }.take(120),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAlbumSelection(
        clientName: String,
        clientEmail: String,
        albumTitle: String,
        finishStyle: String,
        notes: String,
        selectedPhotos: List<VaultPhoto>
    ): Result<Unit> {
        val subId = "album_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "album_submissions/$subId"
        return try {
            val uid = requireUserId()
            require(selectedPhotos.isNotEmpty()) { "Favorite at least one photo before submitting your album list." }
            val safeFinish = if (finishStyle in StudioConstants.ALBUM_FINISH_STYLES) finishStyle else "Velvet Matte"
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "clientName" to clientName.ifBlank { "Client" }.take(80),
                "clientEmail" to clientEmail.ifBlank { "client@subhaframe.studio" }.take(160),
                "albumTitle" to albumTitle.trim().ifBlank { "Wedding & Event Album" }.take(120),
                "finishStyle" to safeFinish,
                "photoIds" to selectedPhotos.map { it.id }.take(200),
                "photoTitles" to selectedPhotos.map { it.title.take(100) }.take(200),
                "photoCount" to selectedPhotos.size.toLong().coerceIn(1L, 200L),
                "status" to "SUBMITTED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (notes.trim().isNotBlank()) {
                payload["notes"] = notes.trim().take(600)
            }
            db.collection("album_submissions").document(subId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAlbumSubmissionStatus(submissionId: String, newStatus: String): Result<Unit> {
        val path = "album_submissions/$submissionId"
        return try {
            requireUserId()
            db.collection("album_submissions").document(submissionId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitUnlockRequest(
        photo: VaultPhoto,
        clientName: String,
        clientEmail: String,
        amountInr: Long,
        transactionId: String
    ): Result<Unit> {
        val reqId = "unlock_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "unlock_requests/$reqId"
        return try {
            val uid = requireUserId()
            val cleanTxn = transactionId.trim()
            require(cleanTxn.length in 3..80) { "Enter a valid Razorpay / UPI Payment ID (3–80 chars)." }
            db.collection("unlock_requests").document(reqId).set(
                mapOf(
                    "userId" to uid,
                    "clientName" to clientName.ifBlank { "Client" }.take(80),
                    "clientEmail" to clientEmail.ifBlank { "client@subhaframe.studio" }.take(160),
                    "photoId" to photo.id,
                    "photoTitle" to photo.title.ifBlank { "Studio Frame" }.take(120),
                    "amountInr" to amountInr.coerceIn(1L, 100000L),
                    "transactionId" to cleanTxn,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewUnlockRequest(request: UnlockRequest, approve: Boolean): Result<Unit> {
        val path = "unlock_requests/${request.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("unlock_requests").document(request.id),
                mapOf(
                    "status" to if (approve) "APPROVED" else "REJECTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                batch.update(
                    db.collection("photos").document(request.photoId),
                    mapOf(
                        "allowDownload" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitEditRequest(
        photo: VaultPhoto,
        clientName: String,
        message: String
    ): Result<Unit> {
        val reqId = "edit_${UUID.randomUUID().toString().replace("-", "").take(14)}"
        val path = "edit_requests/$reqId"
        return try {
            val uid = requireUserId()
            val cleanMsg = message.trim()
            require(cleanMsg.length in 3..500) { "Please describe your requested edit (at least 3 characters)." }
            db.collection("edit_requests").document(reqId).set(
                mapOf(
                    "userId" to uid,
                    "clientName" to clientName.ifBlank { "Client" }.take(80),
                    "photoId" to photo.id,
                    "photoTitle" to photo.title.ifBlank { "Studio Frame" }.take(120),
                    "message" to cleanMsg,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveEditRequestWithEditedPhoto(
        request: EditRequest,
        targetPhoto: VaultPhoto,
        editedProcessed: ProcessedUploadMedia?,
        adminNote: String
    ): Result<Unit> {
        val path = "edit_requests/${request.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            if (editedProcessed != null && editedProcessed.thumbnailBase64.isNotBlank()) {
                val blobId = "${targetPhoto.id}_edited_${System.currentTimeMillis() % 10000}"
                val b64 = editedProcessed.originalChunksBase64.firstOrNull() ?: editedProcessed.thumbnailBase64
                blobMemoryCache.put(blobId, b64)
                batch.set(
                    db.collection("photo_blobs").document(blobId),
                    mapOf(
                        "photoId" to targetPhoto.id,
                        "variant" to "EDITED",
                        "chunkIndex" to 0L,
                        "base64Data" to b64,
                        "mimeType" to "image/jpeg",
                        "publicAccess" to targetPhoto.publicAccess,
                        "assignedUids" to targetPhoto.assignedUids,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    db.collection("photos").document(targetPhoto.id),
                    mapOf(
                        "editedImageSource" to "blob:$blobId",
                        "hasEditedVersion" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val editUpdates = mutableMapOf<String, Any>(
                "status" to "RESOLVED",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (adminNote.isNotBlank()) {
                editUpdates["adminNote"] = adminNote.trim().take(300)
            }
            batch.update(db.collection("edit_requests").document(request.id), editUpdates)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
