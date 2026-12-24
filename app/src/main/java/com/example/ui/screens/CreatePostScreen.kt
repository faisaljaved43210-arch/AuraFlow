package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AURA_CATEGORIES
import com.example.data.AuraValidators
import com.example.data.MediaDraft
import com.example.data.MediaUtils
import com.example.ui.components.AuraMediaImage
import com.example.ui.components.AuraVideoPlayer
import com.example.ui.components.extractHashtags
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraError
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraGreenContainer
import com.example.ui.theme.AuraOutline
import com.example.ui.theme.AuraSurface
import com.example.ui.theme.AuraSurfaceElevated
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraTextTertiary
import com.example.ui.theme.AuraWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreatePostScreen(
    isBusy: Boolean,
    initialKind: String = "post",
    uploadHighestQuality: Boolean = false,
    onPublish: (MediaDraft, contentKind: String, caption: String, hashtags: List<String>, category: String, onSuccess: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var contentKind by remember(initialKind) { mutableStateOf(initialKind) }
    var draft by remember { mutableStateOf<MediaDraft?>(null) }
    var caption by remember { mutableStateOf("") }
    var extraTags by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("For You") }
    var urlInput by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }
    var showUrlField by remember { mutableStateOf(false) }
    var isProcessingMedia by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val captionValidation = AuraValidators.validateCaption(caption)
    val tagsValidation = AuraValidators.validateExtraHashtags(extraTags)

    val combinedTags by remember(caption, extraTags) {
        derivedStateOf {
            (extractHashtags(caption) + extraTags.split(Regex("[,\\s]+"))
                .map { it.trim().removePrefix("#").lowercase() }
                .filter { it.isNotBlank() && it.length <= 30 })
                .distinct()
                .take(15)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingMedia = true
            validationError = null
            scope.launch {
                MediaUtils.prepareImageDraft(context, uri, highQuality = uploadHighestQuality)
                    .onSuccess {
                        draft = it
                        contentKind = "post"
                    }
                    .onFailure { validationError = it.localizedMessage }
                isProcessingMedia = false
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingMedia = true
            validationError = null
            scope.launch {
                MediaUtils.prepareVideoDraft(context, uri)
                    .onSuccess {
                        draft = it
                        contentKind = "reel"
                    }
                    .onFailure { validationError = it.localizedMessage }
                isProcessingMedia = false
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 580.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .padding(bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Create",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            // Post vs Reel mode toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf("post" to "Feed Post", "reel" to "Vertical Reel").forEach { (key, label) ->
                    val active = contentKind == key
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { contentKind = key },
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Media selector / preview card
            val currentDraft = draft
            if (currentDraft == null) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (isProcessingMedia) {
                            CircularProgressIndicator(color = AuraGreen)
                            Text("Validating & optimizing media...", color = AuraTextSecondary, style = MaterialTheme.typography.bodySmall)
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AuraGreenContainer, contentColor = AuraGreen),
                                    border = BorderStroke(1.dp, AuraGreen.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("pick_photo_button"),
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Photo", style = MaterialTheme.typography.labelLarge)
                                }
                                Button(
                                    onClick = {
                                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("pick_video_button"),
                                ) {
                                    Icon(Icons.Rounded.Videocam, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Video", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            OutlinedButton(
                                onClick = { showUrlField = !showUrlField },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AuraOutline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = AuraTextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Or paste public HTTPS media URL", color = AuraTextSecondary)
                            }
                            Text(
                                text = "Photos ≤ 12 MB (JPG/PNG/WEBP) · Videos ≤ 50 MB (MP4/WEBM/MOV). Zero-permission Android Photo Picker.",
                                style = MaterialTheme.typography.labelSmall,
                                color = AuraTextTertiary,
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = AuraSurface,
                    border = BorderStroke(1.dp, AuraGreen.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(if (contentKind == "reel") 4f / 5f else 1f)
                                .clip(RoundedCornerShape(22.dp))
                                .background(AuraBlack),
                        ) {
                            if (currentDraft.mediaType == "video") {
                                AuraVideoPlayer(
                                    videoUrl = currentDraft.previewUri,
                                    thumbnailData = currentDraft.thumbnailData,
                                    autoPlay = false,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                AuraMediaImage(
                                    mediaUrl = currentDraft.encodedMediaData,
                                    contentDescription = "Selected post preview",
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                        IconButton(
                            onClick = { draft = null },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .background(AuraBlack.copy(alpha = 0.65f), RoundedCornerShape(50)),
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove media", tint = AuraWhite)
                        }
                        if (currentDraft.isLocalOnlyVideo) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AuraBlack.copy(alpha = 0.78f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp),
                            ) {
                                Text(
                                    text = "Note: Thumbnail syncs to everyone; clip stays local until Cloud Storage is enabled.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AuraGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (showUrlField && currentDraft == null) {
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it; urlError = null; validationError = null },
                        placeholder = { Text("https://.../image.jpg or .mp4", color = AuraTextTertiary) },
                        isError = urlError != null,
                        supportingText = if (urlError != null) {
                            { Text(urlError.orEmpty(), color = AuraError, style = MaterialTheme.typography.labelSmall) }
                        } else null,
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AuraGreen,
                            unfocusedBorderColor = AuraOutline,
                            errorBorderColor = AuraError,
                            focusedContainerColor = AuraSurface,
                            unfocusedContainerColor = AuraSurface,
                            errorContainerColor = AuraSurface,
                            focusedTextColor = AuraWhite,
                            unfocusedTextColor = AuraWhite,
                            errorTextColor = AuraWhite,
                            errorCursorColor = AuraError,
                        ),
                        modifier = Modifier.weight(1f).testTag("create_url_input"),
                    )
                    Button(
                        onClick = {
                            val trimmed = urlInput.trim()
                            val inferredType = if (trimmed.endsWith(".mp4", true) || trimmed.endsWith(".webm", true) || trimmed.endsWith(".mov", true) || contentKind == "reel") "video" else "photo"
                            if (!MediaUtils.isValidMediaUrl(trimmed, inferredType)) {
                                urlError = "Enter a valid https:// media URL."
                            } else {
                                draft = MediaDraft(
                                    mediaType = inferredType,
                                    previewUri = trimmed,
                                    encodedMediaData = trimmed,
                                    isLocalOnlyVideo = false,
                                )
                                urlError = null
                                validationError = null
                            }
                        },
                        enabled = urlInput.isNotBlank() && !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = AuraGreen, contentColor = AuraBlack),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(54.dp),
                    ) {
                        Text("Use")
                    }
                }
            }

            validationError?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(err, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(12.dp))
                }
            }

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                errorBorderColor = AuraError,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                errorContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                errorTextColor = MaterialTheme.colorScheme.onSurface,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
                unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                errorLabelColor = AuraError,
                cursorColor = MaterialTheme.colorScheme.primary,
                errorCursorColor = AuraError,
            )

            OutlinedTextField(
                value = caption,
                onValueChange = { caption = it.take(AuraValidators.MAX_CAPTION_LENGTH + 1) },
                label = { Text("Caption (supports #hashtags)") },
                minLines = 3,
                maxLines = 5,
                isError = !captionValidation.isValid,
                supportingText = {
                    Text(
                        text = captionValidation.errorMessage ?: "${caption.length}/${AuraValidators.MAX_CAPTION_LENGTH}",
                        color = if (!captionValidation.isValid) AuraError else AuraTextTertiary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("create_caption_input"),
            )

            OutlinedTextField(
                value = extraTags,
                onValueChange = { extraTags = it },
                label = { Text("Extra hashtags (comma separated)") },
                isError = !tagsValidation.isValid,
                supportingText = if (!tagsValidation.isValid) {
                    {
                        Text(
                            text = tagsValidation.errorMessage.orEmpty(),
                            color = AuraError,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                } else null,
                enabled = !isBusy,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth().testTag("create_hashtags_input"),
            )

            if (combinedTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    combinedTags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = AuraGreenContainer,
                            border = BorderStroke(1.dp, AuraGreen.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = AuraGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }

            Text("Category", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyRow(
                contentPadding = PaddingValues(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(AURA_CATEGORIES) { cat ->
                    val active = cat == selectedCategory
                    FilterChip(
                        selected = active,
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
                            selected = active,
                            borderColor = MaterialTheme.colorScheme.outlineVariant,
                            selectedBorderColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
            }

            val canPublish = draft != null && !isBusy && !isProcessingMedia && captionValidation.isValid && tagsValidation.isValid
            Button(
                onClick = {
                    val d = draft
                    when {
                        d == null -> validationError = "Choose a photo, video, or HTTPS media URL before publishing."
                        !captionValidation.isValid -> validationError = captionValidation.errorMessage
                        !tagsValidation.isValid -> validationError = tagsValidation.errorMessage
                        else -> {
                            validationError = null
                            onPublish(d, contentKind, caption.trim(), combinedTags, selectedCategory) {
                                draft = null
                                caption = ""
                                extraTags = ""
                                urlInput = ""
                                urlError = null
                                showUrlField = false
                            }
                        }
                    }
                },
                enabled = canPublish,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AuraGreen, contentColor = AuraBlack),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("publish_post_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = AuraBlack, strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text("Publishing...", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text(
                        text = if (contentKind == "reel") "Publish Reel" else "Publish Post",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}
