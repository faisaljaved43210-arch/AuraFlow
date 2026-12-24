package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class AuraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
    private val usernameRegex = Regex("^[a-z0-9_.]{3,24}$")

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val ex = firestoreError ?: (error as? Exception)
            if (ex != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(ex, op, path)
            }
            throw error
        }

    // --- Admin verification ---
    suspend fun checkIsAdmin(userId: String): Boolean {
        val currentUser = auth.currentUser ?: return false
        if (currentUser.uid == userId &&
            currentUser.isEmailVerified &&
            currentUser.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        ) {
            return true
        }
        return try {
            db.collection("admins").document(userId).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // --- Profile & Username Uniqueness ---
    fun observeMyPublicProfile(userId: String): Flow<PublicProfile?> = flow {
        val path = "public_profiles/$userId"
        emitAll(
            db.collection("public_profiles").document(userId)
                .snapshots()
                .map { snap -> if (snap.exists()) snap.toObject(PublicProfile::class.java, estimate) else null }
                .logAndRethrow(OperationType.GET, path, userId)
        )
    }

    fun observeMyPrivateUser(userId: String): Flow<PrivateUser?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> if (snap.exists()) snap.toObject(PrivateUser::class.java, estimate) else null }
                .logAndRethrow(OperationType.GET, path, userId)
        )
    }

    fun observeAllPublicProfiles(currentUserId: String): Flow<List<PublicProfile>> = flow {
        val path = "public_profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, estimate)
                        .sortedByDescending { it.followersCount }
                }
                .logAndRethrow(OperationType.LIST, path, currentUserId)
        )
    }

    suspend fun isUsernameAvailable(rawHandle: String): Result<Boolean> {
        val handle = rawHandle.trim().lowercase(Locale.ROOT)
        if (!usernameRegex.matches(handle)) {
            return Result.failure(IllegalArgumentException("Use 3–24 lowercase letters, numbers, dots, or underscores."))
        }
        return try {
            requireUserId()
            val exists = db.collection("usernames").document(handle).get().await().exists()
            Result.success(!exists)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "usernames/$handle")
            Result.failure(e)
        }
    }

    suspend fun createInitialProfile(
        rawHandle: String,
        displayName: String,
        bio: String,
        avatarData: String?,
    ): Result<Unit> {
        val handle = rawHandle.trim().lowercase(Locale.ROOT)
        val cleanName = displayName.trim()
        val cleanBio = bio.trim()
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email.orEmpty()
            require(usernameRegex.matches(handle)) {
                "Username must be 3–24 lowercase letters, numbers, dots, or underscores."
            }
            require(cleanName.length in 1..50) { "Display name must be 1–50 characters." }
            require(cleanBio.length <= 180) { "Bio must be 180 characters or fewer." }

            val usernameRef = db.collection("usernames").document(handle)
            if (usernameRef.get().await().exists()) {
                return Result.failure(IllegalArgumentException("@$handle is already taken. Try another."))
            }

            val publicPayload = mapOf(
                "userId" to uid,
                "username" to handle,
                "displayName" to cleanName,
                "bio" to cleanBio,
                "avatarData" to avatarData,
                "visibility" to "public",
                "followersCount" to 0L,
                "followingCount" to 0L,
                "postsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val privatePayload = mapOf(
                "userId" to uid,
                "email" to email,
                "username" to handle,
                "notificationsEnabled" to true,
                "accountStatus" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val claimPayload = mapOf(
                "userId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
            )

            val batch = db.batch()
            batch.set(usernameRef, claimPayload)
            batch.set(db.collection("public_profiles").document(uid), publicPayload)
            batch.set(db.collection("users").document(uid), privatePayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.ALREADY_EXISTS ||
                e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
            ) {
                val taken = try {
                    db.collection("usernames").document(handle).get().await().exists()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                    false
                }
                if (taken) {
                    return Result.failure(IllegalArgumentException("@$handle is already taken. Try another."))
                }
            }
            handleFirestoreError(e, OperationType.CREATE, "public_profiles")
            Result.failure(e)
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "public_profiles")
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        displayName: String,
        bio: String,
        avatarData: String? = null,
        coverData: String? = null,
    ): Result<Unit> {
        var path = "public_profiles"
        return try {
            val uid = requireUserId()
            path = "public_profiles/$uid"
            val cleanName = displayName.trim()
            val cleanBio = bio.trim()
            require(cleanName.length in 1..50) { "Display name must be 1–50 characters." }
            require(cleanBio.length <= 180) { "Bio must be 180 characters or fewer." }
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "bio" to cleanBio,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (avatarData != null) updates["avatarData"] = avatarData
            if (coverData != null) updates["coverData"] = coverData
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateNotificationsEnabled(enabled: Boolean): Result<Unit> =
        updateUserPreferences(mapOf("notificationsEnabled" to enabled))

    suspend fun updateUserPreferences(fields: Map<String, Any>): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val payload = fields.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            db.document(path).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePersonalDetails(
        displayName: String,
        bio: String,
        dateOfBirth: String,
    ): Result<Unit> {
        val cleanName = displayName.trim()
        val cleanBio = bio.trim()
        val cleanDob = dateOfBirth.trim()
        return try {
            val uid = requireUserId()
            require(cleanName.length in 1..50) { "Display name must be 1–50 characters." }
            require(cleanBio.length <= 180) { "Bio must be 180 characters or fewer." }
            require(cleanDob.length <= 20) { "Date of birth must be 20 characters or fewer." }
            val batch = db.batch()
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf(
                    "displayName" to cleanName,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "dateOfBirth" to cleanDob,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "public_profiles")
            Result.failure(e)
        }
    }

    suspend fun updateAccountPrivacy(isPrivate: Boolean): Result<Unit> {
        val target = if (isPrivate) "private" else "public"
        return try {
            val uid = requireUserId()
            val ownPostsSnap = db.collection("posts")
                .whereEqualTo("authorId", uid)
                .get()
                .await()
            val batch = db.batch()
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf(
                    "accountPrivacy" to target,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "accountPrivacy" to target,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            // Update up to 400 non-removed posts in the same batch so server rules enforce visibility immediately
            ownPostsSnap.documents
                .filter { it.getString("visibility") in setOf("public", "private") && it.getString("visibility") != target }
                .take(400)
                .forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "visibility" to target,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users")
            Result.failure(e)
        }
    }

    suspend fun updateAccountType(
        accountType: String,
        businessCategory: String,
        contactInfo: String,
    ): Result<Unit> {
        val cleanType = if (accountType in setOf("personal", "creator", "business")) accountType else "personal"
        val cleanCategory = businessCategory.trim().take(40)
        val cleanContact = contactInfo.trim().take(100)
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf(
                    "accountType" to cleanType,
                    "businessCategory" to cleanCategory,
                    "contactInfo" to cleanContact,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "accountType" to cleanType,
                    "businessCategory" to cleanCategory,
                    "contactInfo" to cleanContact,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "public_profiles")
            Result.failure(e)
        }
    }

    // --- Blocked Accounts ---
    fun observeBlockedUsers(userId: String): Flow<List<BlockedUser>> = flow {
        val path = "users/$userId/blocked_users"
        emitAll(
            db.collection("users").document(userId).collection("blocked_users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlockedUser::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    suspend fun blockUser(target: PublicProfile): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (uid == target.userId || target.userId.isBlank()) {
            return Result.failure(IllegalArgumentException("Cannot block this account."))
        }
        val path = "users/$uid/blocked_users/${target.userId}"
        return try {
            val payload = mapOf(
                "ownerId" to uid,
                "blockedUserId" to target.userId,
                "blockedUsername" to target.username.lowercase(Locale.ROOT).take(24),
                "blockedDisplayName" to target.displayName.ifBlank { target.username }.take(50),
                "blockedAvatarData" to target.avatarData,
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(blockedUserId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val path = "users/$uid/blocked_users/$blockedUserId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Device Login Activity Sessions ---
    fun observeSessions(userId: String): Flow<List<DeviceSession>> = flow {
        val path = "users/$userId/sessions"
        emitAll(
            db.collection("users").document(userId).collection("sessions")
                .snapshots()
                .map { snap ->
                    snap.toObjects(DeviceSession::class.java, estimate)
                        .sortedByDescending { it.lastActiveAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    suspend fun registerCurrentSession(sessionId: String, deviceName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        val cleanId = sessionId.take(64)
        val cleanDevice = deviceName.trim().ifBlank { "Android Device" }.take(80)
        val path = "users/$uid/sessions/$cleanId"
        return try {
            val docRef = db.document(path)
            val snap = docRef.get().await()
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "deviceName" to cleanDevice,
                        "revoked" to false,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "deviceName" to cleanDevice,
                        "platform" to "Android",
                        "revoked" to false,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun revokeSession(sessionId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        val path = "users/$uid/sessions/$sessionId"
        return try {
            db.document(path).update(
                mapOf(
                    "revoked" to true,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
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

    suspend fun revokeAllSessions(sessions: List<DeviceSession>): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        return try {
            val batch = db.batch()
            sessions.filter { !it.revoked && it.id.isNotBlank() }.take(80).forEach { s ->
                batch.update(
                    db.collection("users").document(uid).collection("sessions").document(s.id),
                    mapOf(
                        "revoked" to true,
                        "lastActiveAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid/sessions")
            Result.failure(e)
        }
    }

    // --- Feed, Reels & Posts ---
    fun observePublicPosts(currentUserId: String): Flow<List<Post>> = flow {
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, path, currentUserId)
        )
    }

    fun observeMyOwnPosts(userId: String): Flow<List<Post>> = flow {
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("authorId", userId)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, estimate)
                        .filter { it.visibility != "removed" }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeSavedPostIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/saved_posts"
        emitAll(
            db.collection("users").document(userId).collection("saved_posts")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeMyFollowingIds(userId: String): Flow<Set<String>> = flow {
        val path = "follows"
        emitAll(
            db.collection(path)
                .whereEqualTo("followerId", userId)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { it.getString("followingId") }.toSet()
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    suspend fun isPostLikedByMe(postId: String): Boolean {
        val uid = auth.currentUser?.uid ?: return false
        return try {
            db.collection("posts").document(postId)
                .collection("likes").document(uid)
                .get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun publishPost(
        author: PublicProfile,
        mediaDraft: MediaDraft,
        contentKind: String,
        caption: String,
        hashtags: List<String>,
        category: String,
    ): Result<String> {
        val path = "posts"
        return try {
            val uid = requireUserId()
            require(mediaDraft.encodedMediaData.isNotBlank()) { "Please attach a photo or video first." }
            require(mediaDraft.encodedMediaData.length <= 350_000) { "Media exceeds free-tier document size limit." }
            val cleanCaption = caption.trim()
            require(cleanCaption.length <= 500) { "Caption must be 500 characters or fewer." }
            val cleanCategory = if (category in AURA_CATEGORIES) category else "For You"
            val cleanTags = hashtags.map { it.trim().lowercase(Locale.ROOT).removePrefix("#") }
                .filter { it.isNotBlank() && it.length <= 30 }
                .distinct()
                .take(15)

            val docRef = db.collection(path).document()
            val postVisibility = if (author.accountPrivacy == "private") "private" else "public"
            val payload = mapOf(
                "authorId" to uid,
                "authorUsername" to author.username,
                "authorDisplayName" to author.displayName,
                "authorAvatarData" to author.avatarData,
                "mediaType" to mediaDraft.mediaType,
                "contentKind" to contentKind,
                "mediaUrl" to mediaDraft.encodedMediaData,
                "thumbnailData" to mediaDraft.thumbnailData,
                "caption" to cleanCaption,
                "hashtags" to cleanTags,
                "category" to cleanCategory,
                "visibility" to postVisibility,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "savesCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(docRef, payload)
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf(
                    "postsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(post: Post): Result<Unit> {
        val path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            require(post.id.isNotBlank()) { "Post ID missing." }
            val batch = db.batch()
            batch.delete(db.collection("posts").document(post.id))
            if (post.authorId == uid && post.visibility in setOf("public", "private")) {
                batch.update(
                    db.collection("public_profiles").document(uid),
                    mapOf(
                        "postsCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: Post, actor: PublicProfile, currentlyLiked: Boolean): Result<Boolean> {
        val path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("posts").document(post.id)
            val likeRef = postRef.collection("likes").document(uid)
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.update(
                    postRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                if (post.authorId != uid) {
                    val notifRef = db.collection("users").document(post.authorId)
                        .collection("notifications").document()
                    batch.set(
                        notifRef,
                        mapOf(
                            "recipientId" to post.authorId,
                            "actorId" to uid,
                            "actorUsername" to actor.username,
                            "actorAvatarData" to actor.avatarData,
                            "type" to "like",
                            "postId" to post.id,
                            "message" to "liked your ${if (post.contentKind == "reel") "reel" else "post"}",
                            "seen" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                        ).filterValues { it != null },
                    )
                }
            }
            batch.commit().await()
            Result.success(!currentlyLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSave(post: Post, currentlySaved: Boolean): Result<Boolean> {
        val path = "posts/${post.id}"
        return try {
            val uid = requireUserId()
            val postRef = db.collection("posts").document(post.id)
            val saveRef = db.collection("users").document(uid)
                .collection("saved_posts").document(post.id)
            val batch = db.batch()
            if (currentlySaved) {
                batch.delete(saveRef)
                batch.update(
                    postRef,
                    mapOf(
                        "savesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                batch.set(
                    saveRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to post.id,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.update(
                    postRef,
                    mapOf(
                        "savesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(!currentlySaved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementShareCount(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    // --- Comments ---
    fun observeComments(postId: String, currentUserId: String): Flow<List<CommentItem>> = flow {
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("visibility", "public")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommentItem::class.java, estimate)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, path, currentUserId)
        )
    }

    suspend fun addComment(post: Post, actor: PublicProfile, rawText: String): Result<Unit> {
        val path = "posts/${post.id}/comments"
        return try {
            val uid = requireUserId()
            val text = rawText.trim()
            require(text.length in 1..300) { "Comment must be between 1 and 300 characters." }
            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document()
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to post.id,
                    "authorId" to uid,
                    "authorUsername" to actor.username,
                    "authorAvatarData" to actor.avatarData,
                    "text" to text,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null },
            )
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (post.authorId != uid) {
                val notifRef = db.collection("users").document(post.authorId)
                    .collection("notifications").document()
                val preview = if (text.length > 60) text.take(57) + "..." else text
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientId" to post.authorId,
                        "actorId" to uid,
                        "actorUsername" to actor.username,
                        "actorAvatarData" to actor.avatarData,
                        "type" to "comment",
                        "postId" to post.id,
                        "message" to "commented: \"$preview\"",
                        "seen" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null },
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> {
        val path = "posts/$postId/comments/$commentId"
        return try {
            requireUserId()
            val batch = db.batch()
            val postRef = db.collection("posts").document(postId)
            batch.delete(postRef.collection("comments").document(commentId))
            batch.update(
                postRef,
                mapOf(
                    "commentsCount" to FieldValue.increment(-1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Follow / Unfollow ---
    suspend fun toggleFollow(
        actor: PublicProfile,
        targetUserId: String,
        currentlyFollowing: Boolean,
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (uid == targetUserId) return Result.success(false)
        val followId = "${uid}_${targetUserId}"
        val path = "follows/$followId"
        return try {
            val followRef = db.collection("follows").document(followId)
            val targetProfileRef = db.collection("public_profiles").document(targetUserId)
            val myProfileRef = db.collection("public_profiles").document(uid)
            val batch = db.batch()
            if (currentlyFollowing) {
                batch.delete(followRef)
                batch.update(
                    targetProfileRef,
                    mapOf(
                        "followersCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.update(
                    myProfileRef,
                    mapOf(
                        "followingCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                batch.set(
                    followRef,
                    mapOf(
                        "followerId" to uid,
                        "followingId" to targetUserId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.update(
                    targetProfileRef,
                    mapOf(
                        "followersCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                batch.update(
                    myProfileRef,
                    mapOf(
                        "followingCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                val notifRef = db.collection("users").document(targetUserId)
                    .collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "recipientId" to targetUserId,
                        "actorId" to uid,
                        "actorUsername" to actor.username,
                        "actorAvatarData" to actor.avatarData,
                        "type" to "follow",
                        "message" to "started following you",
                        "seen" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ).filterValues { it != null },
                )
            }
            batch.commit().await()
            Result.success(!currentlyFollowing)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Notifications ---
    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    suspend fun markAllNotificationsSeen(items: List<NotificationItem>): Result<Unit> {
        return try {
            val uid = requireUserId()
            val unseen = items.filter { !it.seen && it.id.isNotBlank() }.take(40)
            if (unseen.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unseen.forEach { n ->
                batch.update(
                    db.collection("users").document(uid).collection("notifications").document(n.id),
                    mapOf("seen" to true),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/notifications")
            Result.failure(e)
        }
    }

    // --- Reports ---
    suspend fun submitReport(
        targetType: String,
        targetId: String,
        targetLabel: String,
        reason: String,
    ): Result<Unit> {
        val path = "reports"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim()
            val cleanLabel = targetLabel.trim().ifBlank { "$targetType $targetId" }.take(120)
            require(cleanReason.length in 3..200) { "Please provide a brief reason (3–200 characters)." }
            val docRef = db.collection(path).document()
            docRef.set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "targetLabel" to cleanLabel,
                    "reason" to cleanReason,
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    // --- Admin Console (protected by Firestore rules isAdmin()) ---
    fun observeAdminReports(adminUid: String): Flow<List<ModerationReport>> = flow {
        val path = "reports"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ModerationReport::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, path, adminUid)
        )
    }

    fun observeAdminUsers(adminUid: String): Flow<List<PrivateUser>> = flow {
        val path = "users"
        emitAll(
            db.collection(path)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PrivateUser::class.java, estimate)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, path, adminUid)
        )
    }

    fun observeAdminAllPosts(adminUid: String): Flow<List<Post>> = flow {
        val path = "posts"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(Post::class.java, estimate) }
                .logAndRethrow(OperationType.LIST, path, adminUid)
        )
    }

    suspend fun adminSetReportStatus(reportId: String, status: String): Result<Unit> {
        val path = "reports/$reportId"
        return try {
            requireUserId()
            require(status in setOf("open", "resolved", "dismissed"))
            db.document(path).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun adminSetPostVisibility(postId: String, visibility: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            require(visibility in setOf("public", "removed"))
            db.document(path).update(
                mapOf(
                    "visibility" to visibility,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun adminSetUserAccountStatus(targetUserId: String, status: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(status in setOf("active", "suspended"))
            db.document(path).update(
                mapOf(
                    "accountStatus" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    // --- Direct Messages / Chat ---
    fun buildConversationId(uidA: String, uidB: String): String =
        listOf(uidA, uidB).sorted().joinToString("_")

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val path = "conversations"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantIds", userId)
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, estimate)
                        .sortedByDescending { it.lastMessageAt ?: it.updatedAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeMessages(conversationId: String, currentUserId: String): Flow<List<DirectMessage>> = flow {
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantIds", currentUserId)
                .limit(120)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectMessage::class.java, estimate)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logAndRethrow(OperationType.LIST, path, currentUserId)
        )
    }

    suspend fun sendDirectMessage(targetUserId: String, rawText: String): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Please sign in to send messages."))
        if (uid == targetUserId) {
            return Result.failure(IllegalArgumentException("You cannot message yourself."))
        }
        val text = rawText.trim()
        if (text.isEmpty() || text.length > 600) {
            return Result.failure(IllegalArgumentException("Message must be 1–600 characters."))
        }
        val participants = listOf(uid, targetUserId).sorted()
        val conversationId = participants.joinToString("_")
        val path = "conversations/$conversationId"
        return try {
            val convRef = db.collection("conversations").document(conversationId)
            val convSnap = convRef.get().await()
            val msgRef = convRef.collection("messages").document()
            val preview = if (text.length > 300) text.take(297) + "..." else text
            val batch = db.batch()
            if (!convSnap.exists()) {
                batch.set(
                    convRef,
                    mapOf(
                        "participantIds" to participants,
                        "lastMessageText" to preview,
                        "lastSenderId" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                batch.update(
                    convRef,
                    mapOf(
                        "lastMessageText" to preview,
                        "lastSenderId" to uid,
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.set(
                msgRef,
                mapOf(
                    "conversationId" to conversationId,
                    "senderId" to uid,
                    "participantIds" to participants,
                    "text" to text,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(conversationId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
