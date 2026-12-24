package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.OnboardingScreen
import com.example.auth.onGoogleSignInClicked
import com.example.auth.performSignOut
import com.example.data.AuraLocalPrefs
import com.example.data.AuraRepository
import com.example.data.Post
import com.example.data.UiState
import com.example.ui.components.CommentsBottomSheet
import com.example.ui.components.LocalDataSaver
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.auraPaperPlaneIcon
import com.example.ui.components.auraReelsIcon
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.SettingsHostScreen
import com.example.ui.theme.AuraFlowTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

// Exact icons-only bottom navigation order:
// 1. HOME  2. REELS  3. CREATE (+)  4. MESSAGES (paper-plane)  5. PROFILE
sealed interface MainTab {
    data object Home : MainTab
    data object Reels : MainTab
    data object Create : MainTab
    data object Messages : MainTab
    data object Profile : MainTab
}

sealed interface OverlayRoute {
    data object None : OverlayRoute
    data object Settings : OverlayRoute
    data object Search : OverlayRoute
    data object Notifications : OverlayRoute
    data object Admin : OverlayRoute
    data class CreatorProfile(val userId: String) : OverlayRoute
}

@Composable
fun AuraAppRoot(initialThemeMode: String? = null) {
    val context = LocalContext.current
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var themeMode by remember { mutableStateOf(initialThemeMode ?: AuraLocalPrefs.getThemeMode(context)) }
    var dataSaver by remember { mutableStateOf(AuraLocalPrefs.isDataSaverEnabled(context)) }
    var pendingFullName by remember { mutableStateOf("") }
    var pendingUsername by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val isDark = themeMode != "light"
    AuraFlowTheme(darkTheme = isDark) {
        CompositionLocalProvider(LocalDataSaver provides dataSaver) {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    onPendingProfileDraft = { name, handle ->
                        pendingFullName = name
                        pendingUsername = handle
                    },
                )
            } else {
                key(user.uid) {
                    AuraAuthenticatedShell(
                        currentUserId = user.uid,
                        currentThemeMode = themeMode,
                        initialFullName = pendingFullName,
                        initialUsername = pendingUsername,
                        onClearPendingDraft = {
                            pendingFullName = ""
                            pendingUsername = ""
                        },
                        onThemeChanged = { next ->
                            AuraLocalPrefs.setThemeMode(context, next)
                            themeMode = next
                        },
                        onDataSaverChanged = { enabled ->
                            AuraLocalPrefs.setDataSaverEnabled(context, enabled)
                            dataSaver = enabled
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun AuraAuthenticatedShell(
    currentUserId: String,
    currentThemeMode: String,
    initialFullName: String,
    initialUsername: String,
    onClearPendingDraft: () -> Unit,
    onThemeChanged: (String) -> Unit,
    onDataSaverChanged: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManagerProvider = remember(context) {
        lazy { CredentialManager.create(context) }
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val currentSessionId = remember(context) { AuraLocalPrefs.getOrCreateSessionId(context) }

    val vm: AuraViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                AuraViewModel(AuraRepository(db), currentUserId)
            }
        },
    )

    LaunchedEffect(vm) {
        vm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val myProfileState by vm.myProfileState.collectAsStateWithLifecycle()
    val myPrivateUserState by vm.myPrivateUserState.collectAsStateWithLifecycle()
    val postsState by vm.postsState.collectAsStateWithLifecycle()
    val myOwnPosts by vm.myOwnPostsState.collectAsStateWithLifecycle()
    val profilesState by vm.profilesState.collectAsStateWithLifecycle()
    val blockedUsers by vm.blockedUsersState.collectAsStateWithLifecycle()
    val sessions by vm.sessionsState.collectAsStateWithLifecycle()
    val likedIds by vm.likedPostIds.collectAsStateWithLifecycle()
    val savedIds by vm.savedIdsState.collectAsStateWithLifecycle()
    val followingIds by vm.followingIdsState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val conversationsState by vm.conversationsState.collectAsStateWithLifecycle()
    val activeChatPeer by vm.activeChatPeer.collectAsStateWithLifecycle()
    val messagesState by vm.messagesState.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val activeCommentsPost by vm.activeCommentsPost.collectAsStateWithLifecycle()
    val commentsState by vm.commentsState.collectAsStateWithLifecycle()
    val adminReports by vm.adminReports.collectAsStateWithLifecycle()
    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val adminPosts by vm.adminPosts.collectAsStateWithLifecycle()

    val myPrivateUser = (myPrivateUserState as? UiState.Success)?.data
    val myProfile = (myProfileState as? UiState.Success)?.data

    // Register current device session once per sign-in/session ID
    LaunchedEffect(currentUserId, currentSessionId, myPrivateUser != null) {
        if (myPrivateUser != null) {
            vm.registerCurrentSession(currentSessionId, AuraLocalPrefs.currentDeviceLabel())
        }
    }

    // Sync Firestore preferences to local prefs cache
    LaunchedEffect(myPrivateUser?.themeMode, myPrivateUser?.savedLoginEnabled, myPrivateUser?.dataSaver) {
        if (myPrivateUser != null) {
            if (myPrivateUser.themeMode != currentThemeMode) {
                onThemeChanged(myPrivateUser.themeMode)
            }
            AuraLocalPrefs.setSavedLoginEnabled(context, myPrivateUser.savedLoginEnabled)
            onDataSaverChanged(myPrivateUser.dataSaver)
        }
    }

    val doSignOut: () -> Unit = {
        onClearPendingDraft()
        performSignOut(credentialManager = credentialManagerProvider.value, scope = scope)
    }

    val doAddAccount: () -> Unit = {
        onClearPendingDraft()
        performSignOut(
            credentialManager = credentialManagerProvider.value,
            scope = scope,
            onComplete = {
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManagerProvider.value,
                    onAuthSuccess = {},
                    onAuthError = { msg -> vm.emitMessage(msg) },
                    scope = scope,
                )
            },
        )
    }

    when (val profileRes = myProfileState) {
        UiState.Loading -> {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
            return
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(24.dp), Alignment.Center) {
                Text(profileRes.message, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodyMedium)
            }
            return
        }
        is UiState.Success -> {
            if (profileRes.data == null) {
                OnboardingScreen(
                    isBusy = isBusy,
                    initialFullName = initialFullName,
                    initialUsername = initialUsername,
                    onCheckUsername = { vm.checkUsernameAvailable(it) },
                    onSubmitProfile = { handle, displayName, bio, avatarData ->
                        vm.completeOnboarding(handle, displayName, bio, avatarData) {
                            onClearPendingDraft()
                        }
                    },
                    onSignOut = {
                        onClearPendingDraft()
                        doSignOut()
                    },
                )
                return
            }
        }
    }

    val unreadCount = (notificationsState as? UiState.Success)?.data?.count { !it.seen } ?: 0

    var currentTab by remember { mutableStateOf<MainTab>(MainTab.Home) }
    var overlay by remember { mutableStateOf<OverlayRoute>(OverlayRoute.None) }
    var exploreQuery by remember { mutableStateOf("") }
    var initialReelId by remember { mutableStateOf<String?>(null) }
    var initialCreateKind by remember { mutableStateOf("post") }
    var reportTarget by remember { mutableStateOf<Post?>(null) }

    val openProfileRoute: (String) -> Unit = { uid ->
        if (uid == currentUserId) {
            overlay = OverlayRoute.None
            currentTab = MainTab.Profile
        } else {
            overlay = OverlayRoute.CreatorProfile(uid)
        }
    }

    val inChatThread = currentTab == MainTab.Messages && overlay is OverlayRoute.None && activeChatPeer != null

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val useRail = maxWidth >= 640.dp
        // Keep bottom nav visible consistently across Home, Reels, Create, Messages inbox, Profile, Settings, Search & Notifications
        val showBottomNav = !useRail &&
            (overlay is OverlayRoute.None ||
                overlay is OverlayRoute.Settings ||
                overlay is OverlayRoute.Search ||
                overlay is OverlayRoute.Notifications) &&
            !inChatThread

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.statusBars,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        actionColor = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.padding(bottom = if (showBottomNav) 66.dp else 8.dp),
                    )
                }
            },
            bottomBar = {
                if (showBottomNav) {
                    AuraIconOnlyBottomBar(
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            overlay = OverlayRoute.None
                            if (tab == MainTab.Create) initialCreateKind = "post"
                            if (tab == MainTab.Reels) initialReelId = null
                            vm.closeChat()
                            currentTab = tab
                        },
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    AuraIconOnlyNavRail(
                        currentTab = currentTab,
                        onSelectTab = { tab ->
                            overlay = OverlayRoute.None
                            if (tab == MainTab.Create) initialCreateKind = "post"
                            if (tab == MainTab.Reels) initialReelId = null
                            vm.closeChat()
                            currentTab = tab
                        },
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = overlay to currentTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "auraScreen",
                    ) { (activeOverlay, activeTab) ->
                        when (activeOverlay) {
                            OverlayRoute.Settings -> SettingsHostScreen(
                                myProfile = myProfile,
                                myPrivateUser = myPrivateUser,
                                myPosts = myOwnPosts,
                                blockedUsers = blockedUsers,
                                sessions = sessions,
                                currentSessionId = currentSessionId,
                                isBusy = isBusy,
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = if (showBottomNav) 8.dp else 0.dp),
                                onExitSettings = { overlay = OverlayRoute.None },
                                onUpdatePrefs = { fields, msg -> vm.updateUserPreferences(fields, msg) },
                                onUpdatePersonalDetails = { name, bio, dob, done -> vm.updatePersonalDetails(name, bio, dob, done) },
                                onUpdateAccountPrivacy = { priv, done -> vm.updateAccountPrivacy(priv, done) },
                                onUpdateAccountType = { type, cat, contact, done -> vm.updateAccountType(type, cat, contact, done) },
                                onUnblockUser = { uid, handle -> vm.unblockUser(uid, handle) },
                                onRevokeSession = { sid, isCurrent ->
                                    vm.revokeSession(sid, isCurrent, onCurrentRevoked = doSignOut)
                                },
                                onRevokeAllSessions = { vm.revokeAllSessions(onComplete = doSignOut) },
                                onSubmitProblemReport = { type, targetId, label, reason ->
                                    vm.submitReport(type, targetId, label, reason)
                                },
                                onThemeChanged = onThemeChanged,
                                onSavedLoginChanged = { AuraLocalPrefs.setSavedLoginEnabled(context, it) },
                                onDataSaverChanged = onDataSaverChanged,
                                onAddAccount = doAddAccount,
                                onLogOut = doSignOut,
                            )
                            OverlayRoute.Search -> ExploreScreen(
                                initialSearchQuery = exploreQuery,
                                currentUserId = currentUserId,
                                postsState = postsState,
                                profilesState = profilesState,
                                followingIds = followingIds,
                                onToggleFollow = { vm.toggleFollow(it) },
                                onOpenProfile = openProfileRoute,
                                onOpenPost = { post ->
                                    initialReelId = post.id
                                    overlay = OverlayRoute.None
                                    currentTab = MainTab.Reels
                                },
                                onClearInitialQuery = { exploreQuery = "" },
                                onBack = { overlay = OverlayRoute.None },
                            )
                            OverlayRoute.Notifications -> NotificationsScreen(
                                notificationsState = notificationsState,
                                onBack = { overlay = OverlayRoute.None },
                                onMarkAllRead = { vm.markNotificationsSeen() },
                                onOpenProfile = openProfileRoute,
                            )
                            OverlayRoute.Admin -> AdminDashboardScreen(
                                isAdmin = isAdmin,
                                reportsState = adminReports,
                                usersState = adminUsers,
                                postsState = adminPosts,
                                onBack = { overlay = OverlayRoute.None },
                                onResolveReport = { id, status -> vm.adminResolveReport(id, status) },
                                onTogglePostVisibility = { vm.adminTogglePostVisibility(it) },
                                onToggleUserStatus = { vm.adminToggleUserStatus(it) },
                            )
                            is OverlayRoute.CreatorProfile -> {
                                val creator = (profilesState as? UiState.Success)?.data
                                    ?.firstOrNull { it.userId == activeOverlay.userId }
                                ProfileScreen(
                                    profile = creator,
                                    privateUser = null,
                                    isOwnProfile = false,
                                    isAdmin = isAdmin,
                                    isFollowing = activeOverlay.userId in followingIds,
                                    postsState = postsState,
                                    savedPostIds = emptySet(),
                                    onBack = { overlay = OverlayRoute.None },
                                    onToggleFollow = { vm.toggleFollow(activeOverlay.userId) },
                                    onEditProfile = { _, _, _, _ -> },
                                    onToggleNotifications = {},
                                    onBlockUser = { target ->
                                        vm.blockUser(target) { overlay = OverlayRoute.None }
                                    },
                                    onOpenAdmin = {},
                                    onSignOut = {},
                                    onOpenPost = { post ->
                                        initialReelId = post.id
                                        overlay = OverlayRoute.None
                                        currentTab = MainTab.Reels
                                    },
                                    onDeletePost = { vm.deletePost(it) },
                                    onOpenCreate = {},
                                )
                            }
                            OverlayRoute.None -> when (activeTab) {
                                MainTab.Home -> HomeScreen(
                                    currentUserId = currentUserId,
                                    isAdmin = isAdmin,
                                    unreadNotificationsCount = unreadCount,
                                    postsState = postsState,
                                    profilesState = profilesState,
                                    likedPostIds = likedIds,
                                    savedPostIds = savedIds,
                                    followingIds = followingIds,
                                    onCheckLikes = { vm.checkLikeStatusFor(it) },
                                    onToggleLike = { vm.toggleLike(it) },
                                    onToggleSave = { vm.toggleSave(it) },
                                    onOpenComments = { vm.openComments(it) },
                                    onShare = { vm.recordShare(it) },
                                    onToggleFollow = { vm.toggleFollow(it) },
                                    onOpenProfile = openProfileRoute,
                                    onOpenNotifications = { overlay = OverlayRoute.Notifications },
                                    onOpenExplore = { overlay = OverlayRoute.Search },
                                    onOpenMessages = { currentTab = MainTab.Messages },
                                    onOpenReels = {
                                        initialReelId = null
                                        currentTab = MainTab.Reels
                                    },
                                    onOpenAdmin = { overlay = OverlayRoute.Admin },
                                    onOpenCreate = {
                                        initialCreateKind = "post"
                                        currentTab = MainTab.Create
                                    },
                                    onReportPost = { reportTarget = it },
                                    onDeletePost = { vm.deletePost(it) },
                                    onBlockUser = { target -> vm.blockUser(target) },
                                    onHashtagClick = { tag ->
                                        exploreQuery = "#$tag"
                                        overlay = OverlayRoute.Search
                                    },
                                    onOpenReel = { postId ->
                                        initialReelId = postId
                                        currentTab = MainTab.Reels
                                    },
                                )
                                MainTab.Reels -> ReelsScreen(
                                    initialPostId = initialReelId,
                                    currentUserId = currentUserId,
                                    postsState = postsState,
                                    likedPostIds = likedIds,
                                    savedPostIds = savedIds,
                                    followingIds = followingIds,
                                    onCheckLikes = { vm.checkLikeStatusFor(it) },
                                    onToggleLike = { vm.toggleLike(it) },
                                    onToggleSave = { vm.toggleSave(it) },
                                    onOpenComments = { vm.openComments(it) },
                                    onShare = { vm.recordShare(it) },
                                    onToggleFollow = { vm.toggleFollow(it) },
                                    onOpenProfile = openProfileRoute,
                                    onReport = { reportTarget = it },
                                    onOpenCreateReel = {
                                        initialCreateKind = "reel"
                                        currentTab = MainTab.Create
                                    },
                                )
                                MainTab.Create -> CreatePostScreen(
                                    isBusy = isBusy,
                                    initialKind = initialCreateKind,
                                    uploadHighestQuality = myPrivateUser?.uploadHighestQuality ?: false,
                                    onPublish = { draft, kind, caption, tags, category, onSuccess ->
                                        vm.publishPost(draft, kind, caption, tags, category) {
                                            onSuccess()
                                            if (kind == "reel") {
                                                initialReelId = null
                                                currentTab = MainTab.Reels
                                            } else {
                                                currentTab = MainTab.Home
                                            }
                                        }
                                    },
                                )
                                MainTab.Messages -> {
                                    if (activeChatPeer != null) {
                                        BackHandler { vm.closeChat() }
                                    }
                                    MessagesScreen(
                                        currentUserId = currentUserId,
                                        conversationsState = conversationsState,
                                        profilesState = profilesState,
                                        activeChatPeer = activeChatPeer,
                                        messagesState = messagesState,
                                        onOpenChat = { peer -> vm.openChat(peer) },
                                        onCloseChat = { vm.closeChat() },
                                        onSendMessage = { peerId, text -> vm.sendDirectMessage(peerId, text) },
                                        onOpenProfile = openProfileRoute,
                                        onBack = null,
                                    )
                                }
                                MainTab.Profile -> ProfileScreen(
                                    profile = myProfile,
                                    privateUser = myPrivateUser,
                                    isOwnProfile = true,
                                    isAdmin = isAdmin,
                                    isFollowing = false,
                                    postsState = postsState,
                                    savedPostIds = savedIds,
                                    onToggleFollow = {},
                                    onEditProfile = { name, bio, avatar, cover ->
                                        vm.updateProfile(name, bio, avatar, cover)
                                    },
                                    onToggleNotifications = { vm.setNotificationsEnabled(it) },
                                    onOpenSettings = { overlay = OverlayRoute.Settings },
                                    onOpenAdmin = { overlay = OverlayRoute.Admin },
                                    onSignOut = doSignOut,
                                    onOpenPost = { post ->
                                        initialReelId = post.id
                                        currentTab = MainTab.Reels
                                    },
                                    onDeletePost = { vm.deletePost(it) },
                                    onOpenCreate = {
                                        initialCreateKind = "post"
                                        currentTab = MainTab.Create
                                    },
                                    isBusy = isBusy,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    activeCommentsPost?.let { post ->
        CommentsBottomSheet(
            post = post,
            commentsState = commentsState,
            currentUserId = currentUserId,
            isAdmin = isAdmin,
            onDismiss = { vm.closeComments() },
            onSendComment = { vm.sendComment(it) },
            onDeleteComment = { commentId -> vm.deleteComment(post.id, commentId) },
        )
    }

    reportTarget?.let { post ->
        ReportContentDialog(
            targetLabel = post.caption.ifBlank { "Post by @${post.authorUsername}" }.take(80),
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                vm.submitReport(
                    targetType = "post",
                    targetId = post.id,
                    targetLabel = post.caption.ifBlank { "Post by @${post.authorUsername}" },
                    reason = reason,
                )
                reportTarget = null
            },
        )
    }
}

// Icons-only bottom navigation bar (zero text labels):
// 1. HOME  2. REELS  3. CREATE (centered, larger + with green & pink glow)  4. MESSAGES (paper-plane)  5. PROFILE
@Composable
private fun AuraIconOnlyBottomBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
) {
    val forceDarkBar = currentTab == MainTab.Reels
    val primaryGlow = MaterialTheme.colorScheme.primary
    val secondaryGlow = MaterialTheme.colorScheme.secondary
    val barBg = if (forceDarkBar) Color(0xFF080A0B) else MaterialTheme.colorScheme.background.copy(alpha = 0.98f)
    val dividerColor = if (forceDarkBar) Color.White.copy(alpha = 0.10f) else MaterialTheme.colorScheme.outlineVariant
    val iconTint = if (forceDarkBar) Color.White else MaterialTheme.colorScheme.onBackground
    val reelsOutlined = remember { auraReelsIcon(filled = false) }
    val reelsFilled = remember { auraReelsIcon(filled = true) }
    val planeOutlined = remember { auraPaperPlaneIcon(filled = false) }
    val planeFilled = remember { auraPaperPlaneIcon(filled = true) }

    Surface(
        color = barBg,
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .align(Alignment.TopCenter)
                    .background(dividerColor),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(68.dp)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlowIconNavItem(
                    icon = if (currentTab == MainTab.Home) Icons.Rounded.Home else Icons.Outlined.Home,
                    contentDescription = "Home",
                    selected = currentTab == MainTab.Home,
                    iconTint = iconTint,
                    primaryGlow = primaryGlow,
                    secondaryGlow = secondaryGlow,
                    tag = "nav_home",
                    onClick = { onSelectTab(MainTab.Home) },
                )
                GlowIconNavItem(
                    icon = if (currentTab == MainTab.Reels) reelsFilled else reelsOutlined,
                    contentDescription = "Reels",
                    selected = currentTab == MainTab.Reels,
                    iconTint = iconTint,
                    primaryGlow = secondaryGlow,
                    secondaryGlow = primaryGlow,
                    tag = "nav_reels",
                    onClick = { onSelectTab(MainTab.Reels) },
                )
                CenterCreateNavItem(
                    selected = currentTab == MainTab.Create,
                    iconTint = iconTint,
                    forceDarkBar = forceDarkBar,
                    onClick = { onSelectTab(MainTab.Create) },
                )
                GlowIconNavItem(
                    icon = if (currentTab == MainTab.Messages) planeFilled else planeOutlined,
                    contentDescription = "Messages",
                    selected = currentTab == MainTab.Messages,
                    iconTint = iconTint,
                    primaryGlow = secondaryGlow,
                    secondaryGlow = primaryGlow,
                    tag = "nav_messages",
                    onClick = { onSelectTab(MainTab.Messages) },
                )
                GlowIconNavItem(
                    icon = if (currentTab == MainTab.Profile) Icons.Rounded.Person else Icons.Outlined.Person,
                    contentDescription = "Profile",
                    selected = currentTab == MainTab.Profile,
                    iconTint = iconTint,
                    primaryGlow = primaryGlow,
                    secondaryGlow = secondaryGlow,
                    tag = "nav_profile",
                    onClick = { onSelectTab(MainTab.Profile) },
                )
            }
        }
    }
}

@Composable
private fun CenterCreateNavItem(
    selected: Boolean,
    iconTint: Color,
    forceDarkBar: Boolean,
    onClick: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium),
        label = "centerCreateScale",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (selected) 0.56f else 0.34f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "centerCreateGlow",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val containerColor = when {
        forceDarkBar -> if (selected) Color(0xFF1F2426) else Color(0xFF14181A)
        else -> if (selected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(62.dp)
            .drawBehind {
                val r = size.minDimension * 0.56f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primary.copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(size.width * 0.36f, size.height * 0.50f),
                        radius = r,
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondary.copy(alpha = glowAlpha), Color.Transparent),
                        center = Offset(size.width * 0.64f, size.height * 0.50f),
                        radius = r,
                    ),
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .testTag("nav_create"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .scale(scale)
                .clip(RoundedCornerShape(16.dp))
                .background(containerColor)
                .border(
                    width = if (selected) 2.dp else 1.6.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(primary, secondary),
                        start = Offset.Zero,
                        end = Offset(100f, 100f),
                    ),
                    shape = RoundedCornerShape(16.dp),
                ),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = "Create post or reel",
                tint = iconTint,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
private fun GlowIconNavItem(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    iconTint: Color,
    primaryGlow: Color,
    secondaryGlow: Color,
    tag: String,
    onClick: () -> Unit,
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "navIconScale",
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (selected) 0.32f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "navIconGlow",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .drawBehind {
                if (glowAlpha > 0.01f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryGlow.copy(alpha = glowAlpha),
                                secondaryGlow.copy(alpha = glowAlpha * 0.5f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = size.minDimension * 0.56f,
                        )
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .testTag(tag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) iconTint else iconTint.copy(alpha = 0.64f),
            modifier = Modifier
                .size(26.dp)
                .scale(scale),
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 5.dp)
                    .size(width = 16.dp, height = 2.5.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(primaryGlow, secondaryGlow))),
            )
        }
    }
}

@Composable
private fun AuraIconOnlyNavRail(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val reelsOutlined = remember { auraReelsIcon(filled = false) }
    val reelsFilled = remember { auraReelsIcon(filled = true) }
    val planeOutlined = remember { auraPaperPlaneIcon(filled = false) }
    val planeFilled = remember { auraPaperPlaneIcon(filled = true) }

    NavigationRail(
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        listOf(
            Triple(MainTab.Home, "Home", if (currentTab == MainTab.Home) Icons.Rounded.Home else Icons.Outlined.Home),
            Triple(MainTab.Reels, "Reels", if (currentTab == MainTab.Reels) reelsFilled else reelsOutlined),
            Triple(MainTab.Create, "Create", Icons.Rounded.Add),
            Triple(MainTab.Messages, "Messages", if (currentTab == MainTab.Messages) planeFilled else planeOutlined),
            Triple(MainTab.Profile, "Profile", if (currentTab == MainTab.Profile) Icons.Rounded.Person else Icons.Outlined.Person),
        ).forEach { (tab, desc, icon) ->
            val isCreate = tab == MainTab.Create
            NavigationRailItem(
                selected = currentTab == tab,
                onClick = { onSelectTab(tab) },
                icon = {
                    if (isCreate) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .border(
                                    width = 1.6.dp,
                                    brush = Brush.linearGradient(listOf(primary, secondary)),
                                    shape = RoundedCornerShape(12.dp),
                                ),
                        ) {
                            Icon(icon, contentDescription = desc, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(24.dp))
                        }
                    } else {
                        Icon(icon, contentDescription = desc, modifier = Modifier.size(26.dp))
                    }
                },
                label = null,
                alwaysShowLabel = false,
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onBackground,
                    indicatorColor = if (isCreate) Color.Transparent else primary.copy(alpha = 0.22f),
                    unselectedIconColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.64f),
                ),
            )
        }
    }
}
