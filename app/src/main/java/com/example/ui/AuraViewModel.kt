package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuraRepository
import com.example.data.BlockedUser
import com.example.data.CommentItem
import com.example.data.Conversation
import com.example.data.DeviceSession
import com.example.data.DirectMessage
import com.example.data.MediaDraft
import com.example.data.ModerationReport
import com.example.data.NotificationItem
import com.example.data.Post
import com.example.data.PrivateUser
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.data.asUiState
import com.example.data.friendlyErrorMessage
import com.google.firebase.Timestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuraViewModel(
    private val repository: AuraRepository,
    val currentUserId: String,
) : ViewModel() {

    private companion object {
        const val TAG = "AuraVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val myProfileState: StateFlow<UiState<PublicProfile?>> =
        repository.observeMyPublicProfile(currentUserId)
            .asUiState(TAG, "Failed to load your profile.")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myPrivateUserState: StateFlow<UiState<PrivateUser?>> =
        repository.observeMyPrivateUser(currentUserId)
            .asUiState(TAG, "Failed to load account settings.")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val blockedUsersState: StateFlow<List<BlockedUser>> =
        repository.observeBlockedUsers(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                Log.w(TAG, "Error observing blocked users", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val sessionsState: StateFlow<List<DeviceSession>> =
        repository.observeSessions(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                Log.w(TAG, "Error observing sessions", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val rawPublicPostsState: StateFlow<UiState<List<Post>>> =
        repository.observePublicPosts(currentUserId)
            .asUiState(TAG, "Failed to load feed.")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val myOwnPostsState: StateFlow<List<Post>> =
        repository.observeMyOwnPosts(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                Log.w(TAG, "Error observing own posts", error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val postsState: StateFlow<UiState<List<Post>>> =
        combine(rawPublicPostsState, myOwnPostsState, blockedUsersState) { pubState, ownPosts, blocked ->
            when (pubState) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> if (ownPosts.isNotEmpty()) UiState.Success(ownPosts) else pubState
                is UiState.Success -> {
                    val blockedIds = blocked.map { it.blockedUserId }.toSet()
                    val merged = (pubState.data + ownPosts)
                        .distinctBy { it.id }
                        .filter { it.authorId !in blockedIds }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                    UiState.Success(merged)
                }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val rawProfilesState: StateFlow<UiState<List<PublicProfile>>> =
        repository.observeAllPublicProfiles(currentUserId)
            .asUiState(TAG, "Failed to load creators.")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val profilesState: StateFlow<UiState<List<PublicProfile>>> =
        combine(rawProfilesState, blockedUsersState) { profState, blocked ->
            when (profState) {
                is UiState.Success -> {
                    val blockedIds = blocked.map { it.blockedUserId }.toSet()
                    UiState.Success(profState.data.filter { it.userId !in blockedIds || it.userId == currentUserId })
                }
                else -> profState
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val savedIdsState: StateFlow<Set<String>> =
        repository.observeSavedPostIds(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                Log.w(TAG, "Error observing saved posts", error)
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val followingIdsState: StateFlow<Set<String>> =
        repository.observeMyFollowingIds(currentUserId)
            .catch { error ->
                if (error is CancellationException && error.cause == null) throw error
                Log.w(TAG, "Error observing following list", error)
                emit(emptySet())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeNotifications(currentUserId)
            .asUiState(TAG, "Failed to load notifications.")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    // Direct messages state
    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId)
            .asUiState(TAG, "Failed to load messages.")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val _activeChatPeer = MutableStateFlow<PublicProfile?>(null)
    val activeChatPeer: StateFlow<PublicProfile?> = _activeChatPeer.asStateFlow()

    private val _messagesState = MutableStateFlow<UiState<List<DirectMessage>>>(UiState.Loading)
    val messagesState: StateFlow<UiState<List<DirectMessage>>> = _messagesState.asStateFlow()
    private var messagesJob: Job? = null

    // Cache of liked post IDs verified on demand against Firestore /likes/{uid}
    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    val likedPostIds: StateFlow<Set<String>> = _likedPostIds.asStateFlow()
    private val checkedLikeIds = mutableSetOf<String>()

    // Admin state (only populated when verified against Firestore rules / owner email)
    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _adminReports = MutableStateFlow<UiState<List<ModerationReport>>>(UiState.Loading)
    val adminReports: StateFlow<UiState<List<ModerationReport>>> = _adminReports.asStateFlow()

    private val _adminUsers = MutableStateFlow<UiState<List<PrivateUser>>>(UiState.Loading)
    val adminUsers: StateFlow<UiState<List<PrivateUser>>> = _adminUsers.asStateFlow()

    private val _adminPosts = MutableStateFlow<UiState<List<Post>>>(UiState.Loading)
    val adminPosts: StateFlow<UiState<List<Post>>> = _adminPosts.asStateFlow()
    private var adminJobs: List<Job> = emptyList()

    // Comments sheet state
    private val _activeCommentsPost = MutableStateFlow<Post?>(null)
    val activeCommentsPost: StateFlow<Post?> = _activeCommentsPost.asStateFlow()

    private val _commentsState = MutableStateFlow<UiState<List<CommentItem>>>(UiState.Loading)
    val commentsState: StateFlow<UiState<List<CommentItem>>> = _commentsState.asStateFlow()
    private var commentsJob: Job? = null

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            val admin = repository.checkIsAdmin(currentUserId)
            _isAdmin.value = admin
            if (admin) startAdminStreams()
        }
    }

    private fun startAdminStreams() {
        adminJobs.forEach { it.cancel() }
        adminJobs = listOf(
            viewModelScope.launch {
                repository.observeAdminReports(currentUserId)
                    .asUiState(TAG, "Failed to load reports.")
                    .collect { _adminReports.value = it }
            },
            viewModelScope.launch {
                repository.observeAdminUsers(currentUserId)
                    .asUiState(TAG, "Failed to load user records.")
                    .collect { _adminUsers.value = it }
            },
            viewModelScope.launch {
                repository.observeAdminAllPosts(currentUserId)
                    .asUiState(TAG, "Failed to load moderation posts.")
                    .collect { _adminPosts.value = it }
            },
        )
    }

    fun emitMessage(message: String) {
        _events.tryEmit(message)
    }

    fun checkLikeStatusFor(postIds: List<String>) {
        postIds.filter { it.isNotBlank() && checkedLikeIds.add(it) }.forEach { postId ->
            viewModelScope.launch {
                val liked = repository.isPostLikedByMe(postId)
                if (liked) {
                    _likedPostIds.update { it + postId }
                }
            }
        }
    }

    suspend fun checkUsernameAvailable(handle: String): Result<Boolean> =
        repository.isUsernameAvailable(handle)

    fun completeOnboarding(
        handle: String,
        displayName: String,
        bio: String,
        avatarData: String?,
        onResult: (Result<Unit>) -> Unit,
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createInitialProfile(handle, displayName, bio, avatarData)
            _isBusy.value = false
            res.onFailure { emitMessage(friendlyErrorMessage(it, "Could not create profile.")) }
            onResult(res)
        }
    }

    fun updateProfile(
        displayName: String,
        bio: String,
        avatarData: String? = null,
        coverData: String? = null,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateProfile(displayName, bio, avatarData, coverData)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Profile updated")
                onDone()
            }.onFailure {
                emitMessage(friendlyErrorMessage(it, "Could not update profile."))
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateNotificationsEnabled(enabled)
                .onSuccess { emitMessage(if (enabled) "Notifications enabled" else "Notifications muted") }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not update preference.")) }
        }
    }

    fun updateUserPreferences(fields: Map<String, Any>, successMessage: String? = null) {
        viewModelScope.launch {
            repository.updateUserPreferences(fields)
                .onSuccess { if (successMessage != null) emitMessage(successMessage) }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not save setting.")) }
        }
    }

    fun updatePersonalDetails(
        displayName: String,
        bio: String,
        dateOfBirth: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updatePersonalDetails(displayName, bio, dateOfBirth)
            _isBusy.value = false
            res.onSuccess {
                emitMessage("Personal details saved")
                onDone()
            }.onFailure {
                emitMessage(friendlyErrorMessage(it, "Could not save personal details."))
            }
        }
    }

    fun updateAccountPrivacy(isPrivate: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateAccountPrivacy(isPrivate)
            _isBusy.value = false
            res.onSuccess {
                emitMessage(if (isPrivate) "Account is now private" else "Account is now public")
                onDone()
            }.onFailure {
                emitMessage(friendlyErrorMessage(it, "Could not update privacy setting."))
            }
        }
    }

    fun updateAccountType(
        accountType: String,
        businessCategory: String,
        contactInfo: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateAccountType(accountType, businessCategory, contactInfo)
            _isBusy.value = false
            res.onSuccess {
                val label = accountType.replaceFirstChar { it.uppercase() }
                emitMessage("Switched to $label account")
                onDone()
            }.onFailure {
                emitMessage(friendlyErrorMessage(it, "Could not update account type."))
            }
        }
    }

    fun blockUser(target: PublicProfile, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.blockUser(target)
                .onSuccess {
                    emitMessage("Blocked @${target.username}")
                    onDone()
                }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not block account.")) }
        }
    }

    fun unblockUser(blockedUserId: String, username: String) {
        viewModelScope.launch {
            repository.unblockUser(blockedUserId)
                .onSuccess { emitMessage("Unblocked @$username") }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not unblock account.")) }
        }
    }

    fun registerCurrentSession(sessionId: String, deviceName: String) {
        viewModelScope.launch {
            repository.registerCurrentSession(sessionId, deviceName)
        }
    }

    fun revokeSession(sessionId: String, isCurrentDevice: Boolean, onCurrentRevoked: () -> Unit) {
        viewModelScope.launch {
            repository.revokeSession(sessionId)
                .onSuccess {
                    if (isCurrentDevice) {
                        onCurrentRevoked()
                    } else {
                        emitMessage("Device session signed out")
                    }
                }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not sign out device.")) }
        }
    }

    fun revokeAllSessions(onComplete: () -> Unit) {
        viewModelScope.launch {
            repository.revokeAllSessions(sessionsState.value)
                .onSuccess { onComplete() }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not sign out all devices.")) }
        }
    }

    fun publishPost(
        draft: MediaDraft,
        contentKind: String,
        caption: String,
        hashtags: List<String>,
        category: String,
        onPublished: () -> Unit,
    ) {
        val profile = (myProfileState.value as? UiState.Success)?.data
        if (profile == null) {
            emitMessage("Please finish setting up your profile first.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.publishPost(profile, draft, contentKind, caption, hashtags, category)
            _isBusy.value = false
            res.onSuccess {
                emitMessage(if (contentKind == "reel") "Reel published to AuraFlow" else "Post published to AuraFlow")
                onPublished()
            }.onFailure {
                emitMessage(friendlyErrorMessage(it, "Could not publish post."))
            }
        }
    }

    fun deletePost(post: Post) {
        viewModelScope.launch {
            repository.deletePost(post)
                .onSuccess { emitMessage("Post deleted") }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not delete post.")) }
        }
    }

    fun toggleLike(post: Post) {
        val profile = (myProfileState.value as? UiState.Success)?.data ?: return
        val wasLiked = post.id in _likedPostIds.value
        _likedPostIds.update { if (wasLiked) it - post.id else it + post.id }
        viewModelScope.launch {
            val res = repository.toggleLike(post, profile, wasLiked)
            res.onFailure {
                // Revert optimistic state
                _likedPostIds.update { if (wasLiked) it + post.id else it - post.id }
                emitMessage(friendlyErrorMessage(it, "Could not update like."))
            }
        }
    }

    fun toggleSave(post: Post) {
        val wasSaved = post.id in savedIdsState.value
        viewModelScope.launch {
            repository.toggleSave(post, wasSaved)
                .onSuccess { nowSaved -> emitMessage(if (nowSaved) "Saved to collection" else "Removed from saved") }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not update bookmark.")) }
        }
    }

    fun recordShare(post: Post) {
        viewModelScope.launch {
            repository.incrementShareCount(post.id)
        }
    }

    fun toggleFollow(targetUserId: String) {
        val profile = (myProfileState.value as? UiState.Success)?.data ?: return
        val wasFollowing = targetUserId in followingIdsState.value
        viewModelScope.launch {
            repository.toggleFollow(profile, targetUserId, wasFollowing)
                .onSuccess { nowFollowing -> emitMessage(if (nowFollowing) "Following creator" else "Unfollowed") }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not update follow.")) }
        }
    }

    fun openComments(post: Post) {
        _activeCommentsPost.value = post
        _commentsState.value = UiState.Loading
        commentsJob?.cancel()
        commentsJob = viewModelScope.launch {
            repository.observeComments(post.id, currentUserId)
                .asUiState(TAG, "Failed to load comments.")
                .collect { _commentsState.value = it }
        }
    }

    fun closeComments() {
        _activeCommentsPost.value = null
        commentsJob?.cancel()
        commentsJob = null
    }

    fun sendComment(text: String) {
        val post = _activeCommentsPost.value ?: return
        val profile = (myProfileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.addComment(post, profile, text)
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not post comment.")) }
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(postId, commentId)
                .onSuccess { emitMessage("Comment deleted") }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not delete comment.")) }
        }
    }

    fun markNotificationsSeen() {
        val items = (notificationsState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            repository.markAllNotificationsSeen(items)
        }
    }

    fun submitReport(targetType: String, targetId: String, targetLabel: String, reason: String) {
        viewModelScope.launch {
            repository.submitReport(targetType, targetId, targetLabel, reason)
                .onSuccess { emitMessage("Report submitted for moderation review") }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not submit report.")) }
        }
    }

    // --- Admin Actions ---
    fun adminResolveReport(reportId: String, status: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            repository.adminSetReportStatus(reportId, status)
                .onSuccess { emitMessage("Report marked $status") }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not update report.")) }
        }
    }

    fun adminTogglePostVisibility(post: Post) {
        if (!_isAdmin.value) return
        val next = if (post.visibility == "public") "removed" else "public"
        viewModelScope.launch {
            repository.adminSetPostVisibility(post.id, next)
                .onSuccess { emitMessage(if (next == "removed") "Post removed from feed" else "Post restored") }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not moderate post.")) }
        }
    }

    fun adminToggleUserStatus(user: PrivateUser) {
        if (!_isAdmin.value) return
        val next = if (user.accountStatus == "active") "suspended" else "active"
        viewModelScope.launch {
            repository.adminSetUserAccountStatus(user.userId, next)
                .onSuccess { emitMessage("Account marked $next") }
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not update account status.")) }
        }
    }

    // --- Direct Messages Actions ---
    fun openChat(peer: PublicProfile) {
        _activeChatPeer.value = peer
        _messagesState.value = UiState.Loading
        messagesJob?.cancel()
        val conversationId = repository.buildConversationId(currentUserId, peer.userId)
        messagesJob = viewModelScope.launch {
            repository.observeMessages(conversationId, currentUserId)
                .asUiState(TAG, "Failed to load conversation.")
                .collect { _messagesState.value = it }
        }
    }

    fun closeChat() {
        _activeChatPeer.value = null
        messagesJob?.cancel()
        messagesJob = null
    }

    fun sendDirectMessage(peerUserId: String, text: String) {
        viewModelScope.launch {
            repository.sendDirectMessage(peerUserId, text)
                .onFailure { emitMessage(friendlyErrorMessage(it, "Could not send message.")) }
        }
    }
}
