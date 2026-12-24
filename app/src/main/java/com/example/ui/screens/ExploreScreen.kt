package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AURA_CATEGORIES
import com.example.data.AuraValidators
import com.example.data.Post
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.ui.components.AuraAvatar
import com.example.ui.components.AuraEmptyState
import com.example.ui.components.AuraMediaImage
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraGreenContainer
import com.example.ui.theme.AuraOutline
import com.example.ui.theme.AuraOutlineSubtle
import com.example.ui.theme.AuraSurface
import com.example.ui.theme.AuraSurfaceElevated
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraTextTertiary
import com.example.ui.theme.AuraWhite
import java.util.Locale

@Composable
fun ExploreScreen(
    initialSearchQuery: String = "",
    currentUserId: String,
    postsState: UiState<List<Post>>,
    profilesState: UiState<List<PublicProfile>>,
    followingIds: Set<String>,
    onToggleFollow: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenPost: (Post) -> Unit,
    onClearInitialQuery: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }
    var query by remember(initialSearchQuery) { mutableStateOf(initialSearchQuery) }
    var selectedCategory by remember { mutableStateOf("For You") }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val allProfiles = (profilesState as? UiState.Success)?.data.orEmpty()

    val trendingHashtags by remember(allPosts) {
        derivedStateOf {
            allPosts.flatMap { it.hashtags }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(10)
        }
    }

    val filteredPosts by remember(allPosts, query, selectedCategory) {
        derivedStateOf {
            val q = query.trim().lowercase(Locale.ROOT).removePrefix("#").removePrefix("@")
            allPosts
                .filter { selectedCategory == "For You" || it.category == selectedCategory }
                .filter {
                    q.isBlank() ||
                        it.caption.lowercase(Locale.ROOT).contains(q) ||
                        it.authorUsername.lowercase(Locale.ROOT).contains(q) ||
                        it.hashtags.any { tag -> tag.contains(q) }
                }
                .sortedByDescending { it.likesCount + it.commentsCount * 2 + it.sharesCount * 2 }
        }
    }

    val suggestedCreators by remember(allProfiles, query, currentUserId) {
        derivedStateOf {
            val q = query.trim().lowercase(Locale.ROOT).removePrefix("@")
            allProfiles
                .filter { it.userId != currentUserId }
                .filter {
                    q.isBlank() ||
                        it.username.lowercase(Locale.ROOT).contains(q) ||
                        it.displayName.lowercase(Locale.ROOT).contains(q)
                }
                .take(12)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header + search bar
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("search_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                Text(
                    text = "Search",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(AuraValidators.MAX_SEARCH_LENGTH) },
                placeholder = { Text("Search creators, captions, or #tags", color = MaterialTheme.colorScheme.onSurfaceVariant) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                query = ""
                                onClearInitialQuery()
                            }
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("explore_search_input"),
            )
        }

        // Category pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(AURA_CATEGORIES) { cat ->
                val selected = cat == selectedCategory
                FilterChip(
                    selected = selected,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Trending Hashtags (computed live from real posts)
            if (trendingHashtags.isNotEmpty()) {
                item(key = "trending_tags") {
                    Column {
                        Text(
                            text = "Trending Hashtags",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(trendingHashtags, key = { it.key }) { (tag, count) ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.clickable { query = "#$tag" },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            Icons.Rounded.Tag,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(tag, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelLarge)
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "$count",
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Suggested Creators
            if (suggestedCreators.isNotEmpty()) {
                item(key = "suggested_creators") {
                    Column {
                        Text(
                            text = "Suggested Creators",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(suggestedCreators, key = { it.userId }) { creator ->
                                val isFollowing = creator.userId in followingIds
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .width(142.dp)
                                        .clickable { onOpenProfile(creator.userId) },
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        AuraAvatar(
                                            avatarData = creator.avatarData,
                                            displayName = creator.displayName,
                                            size = 54.dp,
                                            showGlowRing = true,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = creator.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "@${creator.username}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isFollowing) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.primaryContainer,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isFollowing) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onToggleFollow(creator.userId) },
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 6.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(
                                                    text = if (isFollowing) "Following" else "Follow",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (isFollowing) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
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

            // Popular Discovery Grid (3 columns)
            item(key = "grid_title") {
                Text(
                    text = if (query.isNotBlank()) "Results" else "Popular Discovery",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            if (filteredPosts.isEmpty()) {
                item(key = "explore_empty") {
                    AuraEmptyState(
                        title = "No matching posts yet",
                        message = if (query.isNotBlank()) "Try another keyword or clear your search filter." else "New community posts will appear here as creators publish.",
                    )
                }
            } else {
                val rows = filteredPosts.chunked(3)
                items(rows.size) { rowIndex ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rows[rowIndex].forEach { post ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.85f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AuraSurface)
                                    .clickable { onOpenPost(post) },
                            ) {
                                AuraMediaImage(
                                    mediaUrl = if (post.mediaType == "video") post.thumbnailData ?: post.mediaUrl else post.mediaUrl,
                                    contentDescription = post.caption.ifBlank { "Explore media" },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                if (post.mediaType == "video") {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Video",
                                        tint = AuraWhite,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(20.dp),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Rounded.Favorite,
                                        contentDescription = null,
                                        tint = AuraGreen,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = formatCompactCount(post.likesCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AuraWhite,
                                    )
                                }
                            }
                        }
                        repeat(3 - rows[rowIndex].size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
