package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val BOOTSTRAPPED_ADMIN_EMAIL = "faisaljaved.43210@gmail.com"

val AURA_CATEGORIES = listOf(
    "For You",
    "Art",
    "Travel",
    "Tech",
    "Lifestyle",
    "Music",
    "Fitness",
    "Food",
)

val REPORT_REASONS = listOf(
    "Spam or misleading content",
    "Harassment or hate speech",
    "Inappropriate or unsafe media",
    "Impersonation or stolen content",
    "Other violation",
)

val BUSINESS_CATEGORIES = listOf(
    "Creator & Artist",
    "Photography",
    "Fashion & Style",
    "Tech & Software",
    "Food & Beverage",
    "Fitness & Wellness",
    "Travel & Hospitality",
    "Music & Media",
    "E-Commerce & Retail",
    "Education",
)

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val bio: String = "",
    val avatarData: String? = null,
    val coverData: String? = null,
    val accountPrivacy: String = "public", // "public" | "private"
    val accountType: String = "personal", // "personal" | "creator" | "business"
    val businessCategory: String = "",
    val contactInfo: String = "",
    val visibility: String = "public",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val postsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PrivateUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val username: String = "",
    val notificationsEnabled: Boolean = true,
    val accountStatus: String = "active",
    val dateOfBirth: String = "",
    val accountPrivacy: String = "public",
    val pauseAllNotifications: Boolean = false,
    val notifyLikes: Boolean = true,
    val notifyComments: Boolean = true,
    val notifyFollowers: Boolean = true,
    val notifyDirectMessages: Boolean = true,
    val notifyStoryReplies: Boolean = true,
    val notifyLiveVideos: Boolean = false,
    val twoFactorEnabled: Boolean = false,
    val savedLoginEnabled: Boolean = true,
    val messageRequestsPolicy: String = "everyone", // "everyone" | "following" | "none"
    val tagsPolicy: String = "everyone",
    val mentionsPolicy: String = "everyone",
    val uploadHighestQuality: Boolean = false,
    val dataSaver: Boolean = false,
    val themeMode: String = "dark", // "dark" | "light"
    val accountType: String = "personal", // "personal" | "creator" | "business"
    val businessCategory: String = "",
    val contactInfo: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val blockedUserId: String = "",
    val blockedUsername: String = "",
    val blockedDisplayName: String = "",
    val blockedAvatarData: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DeviceSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceName: String = "",
    val platform: String = "Android",
    val revoked: Boolean = false,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorDisplayName: String = "",
    val authorAvatarData: String? = null,
    val mediaType: String = "photo",
    val contentKind: String = "post",
    val mediaUrl: String = "",
    val thumbnailData: String? = null,
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val category: String = "For You",
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val savesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CommentItem(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorUsername: String = "",
    val authorAvatarData: String? = null,
    val text: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followingId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedPostRef(
    @DocumentId val id: String = "",
    val userId: String = "",
    val postId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorUsername: String = "",
    val actorAvatarData: String? = null,
    val type: String = "like",
    val postId: String? = null,
    val message: String = "",
    val seen: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "post",
    val targetId: String = "",
    val targetLabel: String = "",
    val reason: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastSenderId: String = "",
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val participantIds: List<String> = emptyList(),
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class MediaDraft(
    val mediaType: String, // "photo" | "video"
    val previewUri: String,
    val encodedMediaData: String,
    val thumbnailData: String? = null,
    val fileSizeBytes: Long = 0L,
    val mimeType: String = "",
    val isLocalOnlyVideo: Boolean = false,
)
