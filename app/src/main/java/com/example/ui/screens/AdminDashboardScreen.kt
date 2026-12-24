package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ModerationReport
import com.example.data.Post
import com.example.data.PrivateUser
import com.example.data.UiState
import com.example.ui.components.AuraMediaImage
import com.example.ui.components.formatCompactCount
import com.example.ui.components.formatRelativeTime
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraError
import com.example.ui.theme.AuraGold
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraGreenGlow
import com.example.ui.theme.AuraOutline
import com.example.ui.theme.AuraOutlineSubtle
import com.example.ui.theme.AuraSurface
import com.example.ui.theme.AuraSurfaceElevated
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraTextTertiary
import com.example.ui.theme.AuraWhite

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    reportsState: UiState<List<ModerationReport>>,
    usersState: UiState<List<PrivateUser>>,
    postsState: UiState<List<Post>>,
    onBack: () -> Unit,
    onResolveReport: (reportId: String, status: String) -> Unit,
    onTogglePostVisibility: (Post) -> Unit,
    onToggleUserStatus: (PrivateUser) -> Unit,
) {
    BackHandler { onBack() }

    if (!isAdmin) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AuraBlack)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.Block, contentDescription = null, tint = AuraError, modifier = Modifier.size(44.dp))
                Spacer(Modifier.height(12.dp))
                Text("Restricted Area", style = MaterialTheme.typography.headlineSmall, color = AuraWhite)
                Spacer(Modifier.height(6.dp))
                Text("Admin privileges are required to view this console.", color = AuraTextSecondary)
                Spacer(Modifier.height(16.dp))
                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = AuraGreen, contentColor = AuraBlack)) {
                    Text("Go Back")
                }
            }
        }
        return
    }

    var tab by remember { mutableIntStateOf(0) }
    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val posts = (postsState as? UiState.Success)?.data.orEmpty()
    val reports = (reportsState as? UiState.Success)?.data.orEmpty()
    val openReportsCount = reports.count { it.status == "open" }
    val reelsCount = posts.count { it.contentKind == "reel" }
    val totalEngagement = posts.sumOf { it.likesCount + it.commentsCount + it.sharesCount }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text("Admin Console", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.weight(1f))
            Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f), border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f))) {
                Text("OWNER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
            }
            Spacer(Modifier.width(10.dp))
        }

        // Analytics summary cards
        Column(modifier = Modifier.padding(horizontal = 14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Users", formatCompactCount(users.size.toLong()), AuraGreen, Modifier.weight(1f))
                StatCard("Posts", formatCompactCount(posts.size.toLong()), AuraWhite, Modifier.weight(1f))
                StatCard("Reels", formatCompactCount(reelsCount.toLong()), AuraGreen, Modifier.weight(1f))
                StatCard("Reports", openReportsCount.toString(), if (openReportsCount > 0) AuraError else AuraGold, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            // Platform Engagement & Category Chart
            val categoryCounts = remember(posts) {
                posts.groupingBy { it.category }.eachCount().entries.sortedByDescending { it.value }.take(5)
            }
            if (categoryCounts.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = AuraSurface,
                    border = BorderStroke(1.dp, AuraOutlineSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Content by Category", style = MaterialTheme.typography.titleSmall, color = AuraWhite)
                            Text("${formatCompactCount(totalEngagement)} engagements", style = MaterialTheme.typography.labelSmall, color = AuraGreen)
                        }
                        Spacer(Modifier.height(10.dp))
                        val maxCount = (categoryCounts.maxOfOrNull { it.value } ?: 1).coerceAtLeast(1)
                        categoryCounts.forEach { (cat, count) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(cat, style = MaterialTheme.typography.labelSmall, color = AuraTextSecondary, modifier = Modifier.width(68.dp))
                                Canvas(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(10.dp),
                                ) {
                                    val fraction = count.toFloat() / maxCount.toFloat()
                                    drawRoundRect(
                                        color = AuraSurfaceElevated,
                                        size = Size(size.width, size.height),
                                        cornerRadius = CornerRadius(6f, 6f),
                                    )
                                    drawRoundRect(
                                        brush = Brush.horizontalGradient(listOf(AuraGreenGlow, AuraGreen)),
                                        topLeft = Offset.Zero,
                                        size = Size(size.width * fraction, size.height),
                                        cornerRadius = CornerRadius(6f, 6f),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("$count", style = MaterialTheme.typography.labelSmall, color = AuraWhite)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }

        TabRow(
            selectedTabIndex = tab,
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = { positions ->
                if (tab < positions.size) {
                    TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(positions[tab]), color = MaterialTheme.colorScheme.primary)
                }
            },
        ) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Reports ($openReportsCount)") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Posts (${posts.size})") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Users (${users.size})") })
        }

        when (tab) {
            0 -> when (reportsState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator(color = AuraGreen) }
                is UiState.Error -> Box(Modifier.padding(20.dp)) { Text(reportsState.message, color = AuraError) }
                is UiState.Success -> {
                    if (reportsState.data.isEmpty()) {
                        Box(Modifier.fillMaxSize(), Alignment.Center) {
                            Text("No moderation reports submitted.", color = AuraTextSecondary)
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(reportsState.data, key = { it.id }) { report ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = AuraSurface,
                                    border = BorderStroke(1.dp, if (report.status == "open") AuraError.copy(alpha = 0.45f) else AuraOutlineSubtle),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(report.targetType.uppercase(), style = MaterialTheme.typography.labelSmall, color = AuraGold)
                                            Text(report.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (report.status == "open") AuraError else AuraGreen)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(report.targetLabel, style = MaterialTheme.typography.titleSmall, color = AuraWhite)
                                        Text(report.reason, style = MaterialTheme.typography.bodySmall, color = AuraTextSecondary)
                                        Text(formatRelativeTime(report.createdAt), style = MaterialTheme.typography.labelSmall, color = AuraTextTertiary)
                                        if (report.status == "open") {
                                            Spacer(Modifier.height(10.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onResolveReport(report.id, "resolved") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = AuraGreen, contentColor = AuraBlack),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Resolve")
                                                }
                                                OutlinedButton(
                                                    onClick = { onResolveReport(report.id, "dismissed") },
                                                    border = BorderStroke(1.dp, AuraOutline),
                                                    modifier = Modifier.weight(1f),
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = AuraTextSecondary, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Dismiss", color = AuraTextSecondary)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(posts, key = { it.id }) { post ->
                    val removed = post.visibility == "removed"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AuraSurface,
                        border = BorderStroke(1.dp, if (removed) AuraError.copy(alpha = 0.4f) else AuraOutlineSubtle),
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            AuraMediaImage(
                                mediaUrl = if (post.mediaType == "video") post.thumbnailData ?: post.mediaUrl else post.mediaUrl,
                                contentDescription = post.caption,
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("@${post.authorUsername} · ${post.contentKind}", style = MaterialTheme.typography.titleSmall, color = AuraWhite)
                                Text(post.caption.ifBlank { "(No caption)" }, style = MaterialTheme.typography.bodySmall, color = AuraTextSecondary, maxLines = 1)
                                Text(if (removed) "REMOVED" else "PUBLIC · ${post.likesCount} likes", style = MaterialTheme.typography.labelSmall, color = if (removed) AuraError else AuraGreen)
                            }
                            IconButton(onClick = { onTogglePostVisibility(post) }) {
                                Icon(
                                    imageVector = if (removed) Icons.Rounded.Restore else Icons.Rounded.Block,
                                    contentDescription = if (removed) "Restore post" else "Remove post",
                                    tint = if (removed) AuraGreen else AuraError,
                                )
                            }
                        }
                    }
                }
            }
            2 -> LazyColumn(
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(users, key = { it.userId }) { u ->
                    val suspended = u.accountStatus == "suspended"
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AuraSurface,
                        border = BorderStroke(1.dp, if (suspended) AuraError.copy(alpha = 0.4f) else AuraOutlineSubtle),
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("@${u.username}", style = MaterialTheme.typography.titleSmall, color = AuraWhite)
                                Text(u.email, style = MaterialTheme.typography.bodySmall, color = AuraTextSecondary)
                                Text(u.accountStatus.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (suspended) AuraError else AuraGreen)
                            }
                            OutlinedButton(
                                onClick = { onToggleUserStatus(u) },
                                border = BorderStroke(1.dp, if (suspended) AuraGreen else AuraError),
                            ) {
                                Text(if (suspended) "Restore" else "Suspend", color = if (suspended) AuraGreen else AuraError)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = valueColor, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
