package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class FlixoraRepository(
    private val db: FirebaseFirestore
) {
    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
    }

    private fun isCurrentUserAdmin(): Boolean {
        val u = auth.currentUser ?: return false
        return isVerifiedAdminEmail(u.email, u.isEmailVerified)
    }

    private fun logStreamErrorIfActive(uid: String, error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, op, path)
        }
    }

    // --- User Profile Streams ---
    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap ->
                if (snap.exists()) {
                    snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else null
            }
            .catch { error ->
                logStreamErrorIfActive(uid, error, OperationType.GET, "users/$uid")
                throw error
            }

    fun observeAllMembers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, "users")
                    throw error
                }
        )
    }

    // --- Atomic Case-Insensitive Username Check & Profile Save ---
    suspend fun isUsernameAvailable(username: String, currentUid: String): Result<Boolean> {
        val lower = username.trim().lowercase(Locale.US)
        if (!Regex("^[a-z0-9._]{3,30}$").matches(lower)) {
            return Result.success(false)
        }
        return try {
            requireUserId()
            val doc = db.collection("usernames").document(lower).get().await()
            val available = !doc.exists() || doc.getString("uid") == currentUid
            Result.success(available)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$lower")
            Result.failure(e)
        }
    }

    suspend fun createProfile(
        fullName: String,
        username: String,
        profilePic: String,
        bio: String,
        instagramLink: String,
        telegramLink: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val cleanName = fullName.trim()
        val cleanUser = username.trim()
        val userLower = cleanUser.lowercase(Locale.US)
        val cleanBio = bio.trim()
        val cleanIg = instagramLink.trim()
        val cleanTg = telegramLink.trim()

        if (cleanName.isBlank() || cleanName.length > 80) {
            return Result.failure(IllegalArgumentException("Full name must be 1–80 characters."))
        }
        if (!Regex("^[a-zA-Z0-9._]{3,30}$").matches(cleanUser)) {
            return Result.failure(IllegalArgumentException("Username must be 3–30 chars (letters, numbers, . or _)."))
        }
        if (!isValidHttpUrl(cleanIg) || !isValidHttpUrl(cleanTg)) {
            return Result.failure(IllegalArgumentException("Social links must start with https:// or http://"))
        }
        if (cleanBio.length > 300) {
            return Result.failure(IllegalArgumentException("Bio must be 300 characters or fewer."))
        }

        val role = if (isCurrentUserAdmin()) "admin" else "user"
        return try {
            val claimRef = db.collection("usernames").document(userLower)
            val existingClaim = claimRef.get().await()
            if (existingClaim.exists() && existingClaim.getString("uid") != uid) {
                return Result.failure(IllegalStateException("That @username is already taken. Try another."))
            }

            val batch = db.batch()
            if (!existingClaim.exists()) {
                batch.set(
                    claimRef,
                    mapOf(
                        "uid" to uid,
                        "usernameLower" to userLower,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val userRef = db.collection("users").document(uid)
            val userData = mapOf(
                "uid" to uid,
                "fullName" to cleanName,
                "username" to cleanUser,
                "usernameLower" to userLower,
                "profilePic" to profilePic.trim(),
                "bio" to cleanBio,
                "instagramLink" to cleanIg,
                "telegramLink" to cleanTg,
                "blocked" to false,
                "role" to role,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(userRef, userData)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid")
            val msg = if (e.message?.contains("PERMISSION_DENIED", true) == true) {
                "Username may already be taken or you lack permission."
            } else e.localizedMessage ?: "Failed to create profile."
            Result.failure(Exception(msg, e))
        }
    }

    suspend fun updateProfile(
        existingProfile: UserProfile,
        fullName: String,
        username: String,
        profilePic: String,
        bio: String,
        instagramLink: String,
        telegramLink: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val cleanName = fullName.trim()
        val cleanUser = username.trim()
        val newLower = cleanUser.lowercase(Locale.US)
        val oldLower = existingProfile.usernameLower.ifBlank { existingProfile.username.lowercase(Locale.US) }
        val cleanBio = bio.trim()
        val cleanIg = instagramLink.trim()
        val cleanTg = telegramLink.trim()

        if (cleanName.isBlank() || cleanName.length > 80) {
            return Result.failure(IllegalArgumentException("Full name must be 1–80 characters."))
        }
        if (!Regex("^[a-zA-Z0-9._]{3,30}$").matches(cleanUser)) {
            return Result.failure(IllegalArgumentException("Username must be 3–30 chars (letters, numbers, . or _)."))
        }
        if (!isValidHttpUrl(cleanIg) || !isValidHttpUrl(cleanTg)) {
            return Result.failure(IllegalArgumentException("Social links must start with https:// or http://"))
        }
        if (cleanBio.length > 300) {
            return Result.failure(IllegalArgumentException("Bio must be 300 characters or fewer."))
        }

        return try {
            val batch = db.batch()
            if (newLower != oldLower) {
                val newClaimRef = db.collection("usernames").document(newLower)
                val existingClaim = newClaimRef.get().await()
                if (existingClaim.exists() && existingClaim.getString("uid") != uid) {
                    return Result.failure(IllegalStateException("That @username is already taken."))
                }
                if (!existingClaim.exists()) {
                    batch.set(
                        newClaimRef,
                        mapOf(
                            "uid" to uid,
                            "usernameLower" to newLower,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (oldLower.isNotBlank()) {
                    batch.delete(db.collection("usernames").document(oldLower))
                }
            }
            val userRef = db.collection("users").document(existingProfile.uid.ifBlank { uid })
            batch.update(
                userRef,
                mapOf(
                    "fullName" to cleanName,
                    "username" to cleanUser,
                    "usernameLower" to newLower,
                    "profilePic" to profilePic.trim(),
                    "bio" to cleanBio,
                    "instagramLink" to cleanIg,
                    "telegramLink" to cleanTg,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun setMemberBlocked(targetUid: String, blocked: Boolean): Result<Unit> {
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            db.collection("users").document(targetUid)
                .update(
                    mapOf(
                        "blocked" to blocked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun deleteMemberAccount(member: UserProfile): Result<Unit> {
        val targetUid = member.uid.ifBlank { member.docId }
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val batch = db.batch()
            if (member.usernameLower.isNotBlank()) {
                batch.delete(db.collection("usernames").document(member.usernameLower))
            }
            batch.delete(db.collection("users").document(targetUid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$targetUid")
            Result.failure(e)
        }
    }

    // --- Catalog Content ---
    fun observeContent(): Flow<List<MediaContent>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("content")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MediaContent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, "content")
                    throw error
                }
        )
    }

    suspend fun saveContent(
        existingId: String?,
        title: String,
        type: String,
        posterUrl: String,
        bannerUrl: String,
        description: String,
        releaseYear: Long,
        genre: String,
        duration: String,
        category: String,
        streamUrl: String,
        downloadUrl: String,
        featured: Boolean,
        trending: Boolean,
        popular: Boolean
    ): Result<String> {
        val cleanTitle = title.trim()
        val cleanPoster = posterUrl.trim()
        val cleanBanner = bannerUrl.trim()
        val cleanDesc = description.trim()
        val cleanGenre = genre.trim()
        val cleanDuration = duration.trim()
        val cleanStream = streamUrl.trim()
        val cleanDownload = downloadUrl.trim()

        if (cleanTitle.isBlank() || cleanTitle.length > 150) {
            return Result.failure(IllegalArgumentException("Title must be 1–150 characters."))
        }
        if (cleanGenre.isBlank() || cleanGenre.length > 100) {
            return Result.failure(IllegalArgumentException("Genre is required (max 100 chars)."))
        }
        if (releaseYear !in 1900L..2100L) {
            return Result.failure(IllegalArgumentException("Release year must be between 1900 and 2100."))
        }
        if (!isValidHttpUrl(cleanPoster) || !isValidHttpUrl(cleanBanner) ||
            !isValidHttpUrl(cleanStream) || !isValidHttpUrl(cleanDownload)
        ) {
            return Result.failure(IllegalArgumentException("All URLs must start with https:// or http:// (or be empty)."))
        }

        return try {
            val uid = requireUserId()
            check(isCurrentUserAdmin()) { "Only the verified Admin can manage content." }
            val docRef = if (existingId.isNullOrBlank()) {
                db.collection("content").document()
            } else {
                db.collection("content").document(existingId)
            }
            if (existingId.isNullOrBlank()) {
                val payload = mapOf(
                    "title" to cleanTitle,
                    "type" to type,
                    "posterUrl" to cleanPoster,
                    "bannerUrl" to cleanBanner,
                    "description" to cleanDesc.take(3000),
                    "releaseYear" to releaseYear,
                    "genre" to cleanGenre,
                    "duration" to cleanDuration.take(50),
                    "category" to if (category in ContentCategories.ALL) category else ContentCategories.OTHER_CONTENT,
                    "streamUrl" to cleanStream,
                    "downloadUrl" to cleanDownload,
                    "featured" to featured,
                    "trending" to trending,
                    "popular" to popular,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "title" to cleanTitle,
                    "type" to type,
                    "posterUrl" to cleanPoster,
                    "bannerUrl" to cleanBanner,
                    "description" to cleanDesc.take(3000),
                    "releaseYear" to releaseYear,
                    "genre" to cleanGenre,
                    "duration" to cleanDuration.take(50),
                    "category" to if (category in ContentCategories.ALL) category else ContentCategories.OTHER_CONTENT,
                    "streamUrl" to cleanStream,
                    "downloadUrl" to cleanDownload,
                    "featured" to featured,
                    "trending" to trending,
                    "popular" to popular,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, "content/${existingId ?: "new"}")
            Result.failure(e)
        }
    }

    suspend fun deleteContent(contentId: String): Result<Unit> {
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            // Clean up child seasons & episodes first in batches
            val seasonsSnap = db.collection("seasons").whereEqualTo("contentId", contentId).get().await()
            val episodesSnap = db.collection("episodes").whereEqualTo("contentId", contentId).get().await()
            val batch = db.batch()
            seasonsSnap.documents.forEach { batch.delete(it.reference) }
            episodesSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(db.collection("content").document(contentId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "content/$contentId")
            Result.failure(e)
        }
    }

    // --- Seasons & Episodes ---
    fun observeAllSeasons(): Flow<List<Season>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("seasons")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Season::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.seasonNumber }
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, "seasons")
                    throw error
                }
        )
    }

    fun observeAllEpisodes(): Flow<List<Episode>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("episodes")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Episode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.LIST, "episodes")
                    throw error
                }
        )
    }

    suspend fun addSeason(contentId: String, seasonNumber: Long, seasonTitle: String = ""): Result<String> {
        if (seasonNumber !in 1L..200L) {
            return Result.failure(IllegalArgumentException("Season number must be between 1 and 200."))
        }
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val docRef = db.collection("seasons").document()
            docRef.set(
                mapOf(
                    "contentId" to contentId,
                    "seasonNumber" to seasonNumber,
                    "seasonTitle" to seasonTitle.trim().ifBlank { "Season $seasonNumber" }.take(120),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "seasons")
            Result.failure(e)
        }
    }

    suspend fun deleteSeason(seasonId: String): Result<Unit> {
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val epSnap = db.collection("episodes").whereEqualTo("seasonId", seasonId).get().await()
            val batch = db.batch()
            epSnap.documents.forEach { batch.delete(it.reference) }
            batch.delete(db.collection("seasons").document(seasonId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "seasons/$seasonId")
            Result.failure(e)
        }
    }

    suspend fun saveEpisode(
        existingId: String?,
        contentId: String,
        seasonId: String,
        seasonNumber: Long,
        episodeNumber: Long,
        episodeTitle: String,
        episodePoster: String,
        episodeDescription: String,
        streamUrl: String,
        downloadUrl: String,
        duration: String
    ): Result<String> {
        val cleanTitle = episodeTitle.trim()
        val cleanStream = streamUrl.trim()
        val cleanDownload = downloadUrl.trim()
        val cleanPoster = episodePoster.trim()
        val cleanDesc = episodeDescription.trim()
        val cleanDuration = duration.trim()

        if (cleanTitle.isBlank() || cleanTitle.length > 150) {
            return Result.failure(IllegalArgumentException("Episode title must be 1–150 characters."))
        }
        if (seasonNumber !in 1L..200L) {
            return Result.failure(IllegalArgumentException("Season number must be 1–200."))
        }
        if (episodeNumber !in 1L..5000L) {
            return Result.failure(IllegalArgumentException("Episode number must be 1–5000."))
        }
        if (!isValidHttpUrl(cleanStream) || !isValidHttpUrl(cleanDownload) || !isValidHttpUrl(cleanPoster)) {
            return Result.failure(IllegalArgumentException("URLs must start with https:// or http:// (or be empty)."))
        }

        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }

            // Auto-create season doc if admin typed a season number with no existing seasonId
            var resolvedSeasonId = seasonId
            if (resolvedSeasonId.isBlank()) {
                val existingSeason = db.collection("seasons")
                    .whereEqualTo("contentId", contentId)
                    .get().await()
                    .documents.firstOrNull { (it.getLong("seasonNumber") ?: 0L) == seasonNumber }
                resolvedSeasonId = existingSeason?.id ?: run {
                    val sRef = db.collection("seasons").document()
                    sRef.set(
                        mapOf(
                            "contentId" to contentId,
                            "seasonNumber" to seasonNumber,
                            "seasonTitle" to "Season $seasonNumber",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    sRef.id
                }
            }

            val docRef = if (existingId.isNullOrBlank()) {
                db.collection("episodes").document()
            } else {
                db.collection("episodes").document(existingId)
            }
            if (existingId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "contentId" to contentId,
                        "seasonId" to resolvedSeasonId,
                        "seasonNumber" to seasonNumber,
                        "episodeNumber" to episodeNumber,
                        "episodeTitle" to cleanTitle,
                        "episodePoster" to cleanPoster,
                        "episodeDescription" to cleanDesc.take(2000),
                        "streamUrl" to cleanStream,
                        "downloadUrl" to cleanDownload,
                        "duration" to cleanDuration.take(50),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "seasonId" to resolvedSeasonId,
                        "seasonNumber" to seasonNumber,
                        "episodeNumber" to episodeNumber,
                        "episodeTitle" to cleanTitle,
                        "episodePoster" to cleanPoster,
                        "episodeDescription" to cleanDesc.take(2000),
                        "streamUrl" to cleanStream,
                        "downloadUrl" to cleanDownload,
                        "duration" to cleanDuration.take(50),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, "episodes/${existingId ?: "new"}")
            Result.failure(e)
        }
    }

    suspend fun deleteEpisode(episodeId: String): Result<Unit> {
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            db.collection("episodes").document(episodeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "episodes/$episodeId")
            Result.failure(e)
        }
    }

    // --- Social Settings ---
    fun observeSocialSettings(): Flow<SocialSettings> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("settings").document("social")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(SocialSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: SocialSettings()
                    } else SocialSettings()
                }
                .catch { error ->
                    logStreamErrorIfActive(uid, error, OperationType.GET, "settings/social")
                    throw error
                }
        )
    }

    suspend fun updateSocialSettings(instagramLink: String, telegramLink: String): Result<Unit> {
        val cleanIg = instagramLink.trim()
        val cleanTg = telegramLink.trim()
        if (!isValidHttpUrl(cleanIg) || !isValidHttpUrl(cleanTg)) {
            return Result.failure(IllegalArgumentException("Links must start with https:// or http:// (or be empty)."))
        }
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            db.collection("settings").document("social")
                .set(
                    mapOf(
                        "instagramLink" to cleanIg,
                        "telegramLink" to cleanTg,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "settings/social")
            Result.failure(e)
        }
    }

    // --- Watch Progress (Continue Watching) ---
    fun observeWatchProgress(uid: String): Flow<List<WatchProgress>> =
        db.collection("users").document(uid).collection("watchProgress")
            .snapshots()
            .map { snap ->
                snap.toObjects(WatchProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamErrorIfActive(uid, error, OperationType.LIST, "users/$uid/watchProgress")
                throw error
            }

    suspend fun saveWatchProgress(
        contentId: String,
        title: String,
        posterUrl: String,
        type: String,
        episodeId: String,
        episodeLabel: String,
        positionMs: Long,
        durationMs: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        return try {
            db.collection("users").document(uid).collection("watchProgress").document(contentId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "title" to title.take(150),
                        "posterUrl" to posterUrl.take(1000),
                        "type" to type,
                        "episodeId" to episodeId.take(128),
                        "episodeLabel" to episodeLabel.take(80),
                        "positionMs" to positionMs.coerceAtLeast(0L),
                        "durationMs" to durationMs.coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/watchProgress/$contentId")
            Result.failure(e)
        }
    }
}
