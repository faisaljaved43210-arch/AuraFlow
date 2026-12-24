package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Post
import com.example.data.UiState
import com.example.ui.components.AuraAvatar
import com.example.ui.components.AuraEmptyState
import com.example.ui.components.AuraMediaImage
import com.example.ui.components.AuraVideoPlayer
import com.example.ui.components.formatCompactCount
import com.example.ui.components.sharePost
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraLikePink
import com.example.ui.theme.AuraWhite

@Composable
fun ReelsScreen(
    initialPostId: String?,
    currentUserId: String,
    postsState: UiState<List<Post>>,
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
    onReport: (Post) -> Unit,
    onOpenCreateReel: () -> Unit,
) {
    val context = LocalContext.current

    val reels = remember(postsState) {
        val all = (postsState as? UiState.Success)?.data.orEmpty()
        all.filter { it.contentKind == "reel" || it.mediaType == "video" }
            .ifEmpty { all }
    }

    LaunchedEffect(reels.map { it.id }) {
        if (reels.isNotEmpty()) onCheckLikes(reels.map { it.id })
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuraBlack),
    ) {
        when (postsState) {
            UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = AuraGreen)
            }
            is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
                Text(postsState.message, color = AuraWhite, style = MaterialTheme.typography.bodyMedium)
            }
            is UiState.Success -> {
                if (reels.isEmpty()) {
                    AuraEmptyState(
                        title = "No reels yet",
                        message = "Share a vertical short video and bring AuraFlow Reels to life.",
                        actionLabel = "Create a Reel",
                        onAction = onOpenCreateReel,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    val startIndex = remember(initialPostId, reels) {
                        if (initialPostId == null) 0
                        else reels.indexOfFirst { it.id == initialPostId }.coerceAtLeast(0)
                    }
                    val pagerState = rememberPagerState(initialPage = startIndex, pageCount = { reels.size })

                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("reels_vertical_pager"),
                    ) { page ->
                        val post = reels[page]
                        val isCurrent = pagerState.currentPage == page
                        val isLiked = post.id in likedPostIds
                        val isSaved = post.id in savedPostIds
                        val isFollowing = post.authorId in followingIds
                        val likeScale by animateFloatAsState(
                            targetValue = if (isLiked) 1.2f else 1f,
                            animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
                            label = "reelLike",
                        )

                        Box(modifier = Modifier.fillMaxSize().background(AuraBlack)) {
                            if (post.mediaType == "video") {
                                AuraVideoPlayer(
                                    videoUrl = post.mediaUrl,
                                    thumbnailData = post.thumbnailData,
                                    autoPlay = isCurrent,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                AuraMediaImage(
                                    mediaUrl = post.mediaUrl,
                                    contentDescription = post.caption,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            // Bottom readability scrim
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, AuraBlack.copy(alpha = 0.85f))
                                        )
                                    ),
                            )

                            // Top label
                            Text(
                                text = "Reels",
                                style = MaterialTheme.typography.headlineSmall,
                                color = AuraWhite,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(horizontal = 18.dp, vertical = 14.dp),
                            )

                            // Right-side floating controls
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 10.dp, bottom = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(onClick = { onToggleLike(post) }) {
                                        Icon(
                                            imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = "Like reel",
                                            tint = if (isLiked) AuraLikePink else AuraWhite,
                                            modifier = Modifier.size(30.dp).scale(likeScale),
                                        )
                                    }
                                    Text(formatCompactCount(post.likesCount), style = MaterialTheme.typography.labelSmall, color = AuraWhite)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(onClick = { onOpenComments(post) }) {
                                        Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = "Comments", tint = AuraWhite, modifier = Modifier.size(28.dp))
                                    }
                                    Text(formatCompactCount(post.commentsCount), style = MaterialTheme.typography.labelSmall, color = AuraWhite)
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(onClick = { onShare(post); sharePost(context, post) }) {
                                        Icon(Icons.Outlined.Share, contentDescription = "Share reel", tint = AuraWhite, modifier = Modifier.size(27.dp))
                                    }
                                    Text(formatCompactCount(post.sharesCount), style = MaterialTheme.typography.labelSmall, color = AuraWhite)
                                }
                                IconButton(onClick = { onToggleSave(post) }) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                        contentDescription = "Save reel",
                                        tint = if (isSaved) AuraGreen else AuraWhite,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                                if (post.authorId != currentUserId) {
                                    IconButton(onClick = { onReport(post) }) {
                                        Icon(Icons.Outlined.Flag, contentDescription = "Report reel", tint = AuraWhite.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                                    }
                                }
                            }

                            // Creator info + caption bottom left
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 16.dp, end = 86.dp, bottom = 22.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Row(
                                        modifier = Modifier.clickable { onOpenProfile(post.authorId) },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AuraAvatar(
                                            avatarData = post.authorAvatarData,
                                            displayName = post.authorDisplayName,
                                            size = 38.dp,
                                            showGlowRing = true,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "@${post.authorUsername}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = AuraWhite,
                                        )
                                    }
                                    if (post.authorId != currentUserId) {
                                        Spacer(Modifier.width(10.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isFollowing) Color.Transparent else AuraGreen,
                                            border = BorderStroke(1.dp, if (isFollowing) AuraWhite.copy(alpha = 0.7f) else AuraGreen),
                                            modifier = Modifier.clickable { onToggleFollow(post.authorId) },
                                        ) {
                                            Text(
                                                text = if (isFollowing) "Following" else "Follow",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isFollowing) AuraWhite else AuraBlack,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                }
                                if (post.caption.isNotBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = post.caption,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = AuraWhite,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (post.hashtags.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = post.hashtags.joinToString(" ") { "#$it" },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AuraGreen,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
