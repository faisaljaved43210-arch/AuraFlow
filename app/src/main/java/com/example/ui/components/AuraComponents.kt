package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MediaUtils
import com.example.data.Post
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraOutlineSubtle
import com.example.ui.theme.AuraPink
import com.example.ui.theme.AuraSurface
import com.example.ui.theme.AuraSurfaceElevated
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraTextTertiary
import com.example.ui.theme.AuraWhite
import com.google.firebase.Timestamp
import java.io.File
import java.util.Locale
import kotlin.math.abs

val LocalDataSaver = compositionLocalOf { false }

@Composable
fun AuraMediaImage(
    mediaUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val dataSaver = LocalDataSaver.current
    val value = mediaUrl.orEmpty()
    when {
        value.startsWith("data:image") -> {
            val cached = remember(value, dataSaver) { MediaUtils.getCachedDataUri(value, dataSaver = dataSaver) }
            val bitmap by produceState<ImageBitmap?>(initialValue = cached, key1 = value, key2 = dataSaver) {
                if (value != null && cached == null) {
                    this.value = MediaUtils.decodeDataUriAsync(value, dataSaver = dataSaver)
                }
            }
            val resolved = cached ?: bitmap
            if (resolved != null) {
                Image(
                    bitmap = resolved,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    modifier = modifier,
                )
            } else {
                MediaPlaceholder(modifier)
            }
        }
        value.isNotBlank() -> {
            AsyncImage(
                model = value,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier,
            )
        }
        else -> MediaPlaceholder(modifier)
    }
}

@Composable
private fun MediaPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.BrokenImage,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
fun AuraAvatar(
    avatarData: String?,
    displayName: String,
    size: Dp = 40.dp,
    showGlowRing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val initials = remember(displayName) {
        displayName.trim().split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "A" }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .then(
                if (showGlowRing) {
                    Modifier.border(
                        width = 1.7.dp,
                        brush = Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)),
                        shape = CircleShape,
                    )
                } else {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                }
            )
            .padding(if (showGlowRing) 2.5.dp else 0.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        if (!avatarData.isNullOrBlank()) {
            AuraMediaImage(
                mediaUrl = avatarData,
                contentDescription = "$displayName avatar",
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
fun AuraVideoPlayer(
    videoUrl: String,
    thumbnailData: String?,
    autoPlay: Boolean,
    modifier: Modifier = Modifier,
) {
    val isPlayable = remember(videoUrl) {
        when {
            videoUrl.startsWith("https://") || videoUrl.startsWith("http://") -> true
            videoUrl.startsWith("file://") -> {
                val path = Uri.parse(videoUrl).path
                !path.isNullOrBlank() && File(path).exists()
            }
            videoUrl.startsWith("content://") -> true
            else -> false
        }
    }

    val dataSaver = LocalDataSaver.current
    val effectiveAutoPlay = autoPlay && !dataSaver
    var isPlaying by remember(videoUrl, effectiveAutoPlay) { mutableStateOf(effectiveAutoPlay && isPlayable) }
    var isMuted by remember { mutableStateOf(true) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var hasPlaybackError by remember(videoUrl) { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            try {
                videoViewRef?.stopPlayback()
            } catch (_: Exception) {
            }
        }
    }

    Box(
        modifier = modifier
            .background(AuraBlack)
            .clickable {
                if (isPlayable && !hasPlaybackError) {
                    val next = !isPlaying
                    isPlaying = next
                    videoViewRef?.let { vv ->
                        if (next) vv.start() else vv.pause()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (isPlayable && !hasPlaybackError) {
            AndroidView(
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setVideoURI(Uri.parse(videoUrl))
                        setOnPreparedListener { mp ->
                            mp.isLooping = true
                            val vol = if (isMuted) 0f else 1f
                            mp.setVolume(vol, vol)
                            if (isPlaying) start() else seekTo(100)
                        }
                        setOnErrorListener { _, _, _ ->
                            hasPlaybackError = true
                            true
                        }
                        videoViewRef = this
                    }
                },
                update = { vv ->
                    if (isPlaying && !vv.isPlaying) {
                        vv.start()
                    } else if (!isPlaying && vv.isPlaying) {
                        vv.pause()
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            if (!isPlaying) {
                Surface(
                    shape = CircleShape,
                    color = AuraBlack.copy(alpha = 0.55f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Play video",
                        tint = AuraWhite,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(34.dp),
                    )
                }
            }
            // Mute / unmute button (48dp touch target)
            IconButton(
                onClick = { isMuted = !isMuted },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = AuraBlack.copy(alpha = 0.55f),
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = if (isMuted) "Unmute video" else "Mute video",
                        tint = AuraWhite,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp),
                    )
                }
            }
        } else {
            if (!thumbnailData.isNullOrBlank()) {
                AuraMediaImage(
                    mediaUrl = thumbnailData,
                    contentDescription = "Video preview thumbnail",
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = AuraBlack.copy(alpha = 0.72f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = AuraGreen,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (videoUrl.startsWith("file://")) "Video stored locally on creator's device" else "Video unavailable",
                        style = MaterialTheme.typography.bodySmall,
                        color = AuraWhite,
                    )
                }
            }
        }
    }
}

@Composable
fun AuraEmptyState(
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        AsyncImage(
            model = R.drawable.img_empty_feed_1797686832619,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(170.dp)
                .clip(RoundedCornerShape(28.dp)),
        )
        Spacer(Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "just now"
    val nowMs = System.currentTimeMillis()
    val diffSec = abs((nowMs - timestamp.toDate().time) / 1000L)
    return when {
        diffSec < 60 -> "just now"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        diffSec < 86400 -> "${diffSec / 3600}h ago"
        diffSec < 604800 -> "${diffSec / 86400}d ago"
        else -> "${diffSec / 604800}w ago"
    }
}

fun formatCompactCount(count: Long): String = when {
    count >= 1_000_000 -> String.format(Locale.US, "%.1fM", count / 1_000_000.0).replace(".0M", "M")
    count >= 1_000 -> String.format(Locale.US, "%.1fK", count / 1_000.0).replace(".0K", "K")
    else -> count.toString()
}

fun extractHashtags(text: String): List<String> =
    Regex("#([a-zA-Z0-9_]{1,30})")
        .findAll(text)
        .map { it.groupValues[1].lowercase(Locale.ROOT) }
        .distinct()
        .take(15)
        .toList()

fun sharePost(context: Context, post: Post) {
    val shareText = buildString {
        append("@${post.authorUsername} on AuraFlow")
        if (post.caption.isNotBlank()) append(": ${post.caption}")
        if (post.hashtags.isNotEmpty()) append("\n${post.hashtags.joinToString(" ") { "#$it" }}")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(intent, "Share via AuraFlow"))
}
