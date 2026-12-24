package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Post
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.ui.components.AuraAvatar
import com.example.ui.components.AuraEmptyState
import com.example.ui.components.AuraMediaImage
import com.example.ui.components.AuraVideoPlayer
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatRelativeTime
import com.example.ui.components.sharePost
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraError
import com.example.ui.theme.AuraGold
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraGreenContainer
import com.example.ui.theme.AuraLikePink
import com.example.ui.theme.AuraOutline
import com.example.ui.theme.AuraOutlineSubtle
import com.example.ui.theme.AuraPink
import com.example.ui.theme.AuraSurface
import com.example.ui.theme.AuraSurfaceElevated
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraTextTertiary
import com.example.ui.theme.AuraWhite

@Composable
fun HomeScreen(
    currentUserId: String,
    isAdmin: Boolean,
    unreadNotificationsCount: Int,
    postsState: UiState<List<Post>>,
    profilesState: UiState<List<PublicProfile>>,
    likedPostIds: Set<String>,
    savedPostIds: Set<String>,
    followingIds: Set<String>,
    onCheckLikes: (List<String>) -> Unit,
    onToggleLike: (Post) -> Unit,
    onToggleSave: (Post) -> Unit,
    onOpenComments: (Post) -> Unit,
    onShare: (Post) -> Unit,
    onToggleFollow: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenReels: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenCreate: () -> Unit,
    onReportPost: (Post) -> Unit,
    onDeletePost: (Post) -> Unit,
    onBlockUser: (PublicProfile) -> Unit,
    onHashtagClick: (String) -> Unit,
    onOpenReel: (String) -> Unit,
) {
    val context = LocalContext.current

    val feedPosts = (postsState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(feedPosts.map { it.id }) {
        if (feedPosts.isNotEmpty()) onCheckLikes(feedPosts.map { it.id })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Top branding header: prominent glowing crown A-symbol AuraFlow image logo (no plain text logo)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AuraGreen.copy(alpha = 0.24f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.36f, size.height * 0.52f),
                                radius = size.minDimension * 0.60f,
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    AuraPink.copy(alpha = 0.22f),
                                    Color.Transparent,
                                ),
                                center = Offset(size.width * 0.66f, size.height * 0.48f),
                                radius = size.minDimension * 0.58f,
                            )
                        )
                    }
                    .testTag("home_brand_logo"),
            ) {
                AsyncImage(
                    model = R.drawable.img_auraflow_crown_logo_1797688098323,
                    contentDescription = "AuraFlow logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp)),
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(
                onClick = onOpenExplore,
                modifier = Modifier.testTag("home_search_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search creators and posts",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(25.dp),
                )
            }
            if (isAdmin) {
                IconButton(
                    onClick = onOpenAdmin,
                    modifier = Modifier.testTag("home_admin_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = "Admin console",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(23.dp),
                    )
                }
            }
            IconButton(
                onClick = onOpenNotifications,
                modifier = Modifier.testTag("home_notifications_button"),
            ) {
                Box {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = "Notifications",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp),
                    )
                    if (unreadNotificationsCount > 0) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .align(Alignment.TopEnd)
                                .background(MaterialTheme.colorScheme.secondary, CircleShape),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp),
                contentPadding = PaddingValues(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Real creators strip
                val creators = (profilesState as? UiState.Success)?.data.orEmpty()
                if (creators.isNotEmpty()) {
                    item(key = "creators_strip") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            items(creators, key = { it.userId }) { creator ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(68.dp)
                                        .clickable { onOpenProfile(creator.userId) },
                                ) {
                                    AuraAvatar(
                                        avatarData = creator.avatarData,
                                        displayName = creator.displayName,
                                        size = 58.dp,
                                        showGlowRing = true,
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        text = if (creator.userId == currentUserId) "You" else creator.username,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                when (postsState) {
                    UiState.Loading -> item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 72.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = AuraGreen, strokeWidth = 2.5.dp)
                        }
                    }
                    is UiState.Error -> item(key = "error") {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.padding(16.dp),
                        ) {
                            Text(
                                text = postsState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (postsState.data.isEmpty()) {
                            item(key = "empty") {
                                AuraEmptyState(
                                    title = "Your world awaits",
                                    message = "Be the first to share a photo or vertical reel on AuraFlow.",
                                    actionLabel = "Create first post",
                                    onAction = onOpenCreate,
                                )
                            }
                        } else {
                            items(postsState.data, key = { it.id }) { post ->
                                FeedPostCard(
                                    post = post,
                                    currentUserId = currentUserId,
                                    isAdmin = isAdmin,
                                    isLiked = post.id in likedPostIds,
                                    isSaved = post.id in savedPostIds,
                                    isFollowing = post.authorId in followingIds,
                                    onToggleLike = { onToggleLike(post) },
                                    onToggleSave = { onToggleSave(post) },
                                    onOpenComments = { onOpenComments(post) },
                                    onShare = {
                                        onShare(post)
                                        sharePost(context, post)
                                    },
                                    onToggleFollow = { onToggleFollow(post.authorId) },
                                    onOpenProfile = { onOpenProfile(post.authorId) },
                                    onReport = { onReportPost(post) },
                                    onDelete = { onDeletePost(post) },
                                    onBlockUser = {
                                        val target = PublicProfile(
                                            userId = post.authorId,
                                            username = post.authorUsername,
                                            displayName = post.authorDisplayName,
                                            avatarData = post.authorAvatarData,
                                        )
                                        onBlockUser(target)
                                    },
                                    onHashtagClick = onHashtagClick,
                                    onOpenReel = { onOpenReel(post.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FeedPostCard(
    post: Post,
    currentUserId: String,
    isAdmin: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    onToggleLike: () -> Unit,
    onToggleSave: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenProfile: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit,
    onBlockUser: () -> Unit,
    onHashtagClick: (String) -> Unit,
    onOpenReel: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val likeScale by animateFloatAsState(
        targetValue = if (isLiked) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
        label = "likeScale",
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("feed_post_card_${post.id}"),
    ) {
        Column {
            // Post header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenProfile() },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AuraAvatar(
                        avatarData = post.authorAvatarData,
                        displayName = post.authorDisplayName,
                        size = 40.dp,
                        showGlowRing = post.contentKind == "reel",
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = post.authorDisplayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "@${post.authorUsername} · ${formatRelativeTime(post.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (post.authorId != currentUserId) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isFollowing) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(
                            1.dp,
                            if (isFollowing) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier
                            .clickable { onToggleFollow() }
                            .testTag("follow_button_${post.authorId}"),
                    ) {
                        Text(
                            text = if (isFollowing) "Following" else "Follow",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isFollowing) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Post options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        if (post.authorId != currentUserId) {
                            DropdownMenuItem(
                                text = { Text("Report post", color = MaterialTheme.colorScheme.onSurface) },
                                onClick = {
                                    menuExpanded = false
                                    onReport()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Block @${post.authorUsername}", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    onBlockUser()
                                },
                            )
                        }
                        if (post.authorId == currentUserId || isAdmin) {
                            DropdownMenuItem(
                                text = { Text("Delete post", color = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                },
                            )
                        }
                    }
                }
            }

            // Media viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(if (post.contentKind == "reel") 4f / 5f else 1f)
                    .background(AuraBlack),
            ) {
                if (post.mediaType == "video") {
                    AuraVideoPlayer(
                        videoUrl = post.mediaUrl,
                        thumbnailData = post.thumbnailData,
                        autoPlay = false,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (post.contentKind == "reel") {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AuraBlack.copy(alpha = 0.68f),
                            border = BorderStroke(1.dp, AuraGreen.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(10.dp)
                                .clickable { onOpenReel() },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = AuraGreen,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Watch Reel", style = MaterialTheme.typography.labelSmall, color = AuraWhite)
                            }
                        }
                    }
                } else {
                    AuraMediaImage(
                        mediaUrl = post.mediaUrl,
                        contentDescription = post.caption.ifBlank { "Photo by ${post.authorUsername}" },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                // Category chip subtle corner overlay
                Surface(
                    shape = RoundedCornerShape(50),
                    color = AuraBlack.copy(alpha = 0.56f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Text(
                        text = post.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = AuraGreen,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            // Action bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("like_button_${post.id}"),
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike" else "Like",
                        tint = if (isLiked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .size(24.dp)
                            .scale(likeScale),
                    )
                }
                Text(
                    text = formatCompactCount(post.likesCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = onOpenComments,
                    modifier = Modifier.testTag("comment_button_${post.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comments",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = formatCompactCount(post.commentsCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(6.dp))
                IconButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share post",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
                }
                if (post.sharesCount > 0) {
                    Text(
                        text = formatCompactCount(post.sharesCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier.testTag("save_button_${post.id}"),
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isSaved) "Remove bookmark" else "Save post",
                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(23.dp),
                    )
                }
            }

            // Caption + hashtags
            if (post.caption.isNotBlank() || post.hashtags.isNotEmpty()) {
                Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
                    if (post.caption.isNotBlank()) {
                        Text(
                            text = post.caption,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (post.hashtags.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            post.hashtags.forEach { tag ->
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.clickable { onHashtagClick(tag) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
