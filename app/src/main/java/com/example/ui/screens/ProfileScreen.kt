package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.AuraValidators
import com.example.data.MediaUtils
import com.example.data.Post
import com.example.data.PrivateUser
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.ui.components.AuraAvatar
import com.example.ui.components.AuraEmptyState
import com.example.ui.components.AuraMediaImage
import com.example.ui.components.formatCompactCount
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraError
import com.example.ui.theme.AuraGold
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraObsidian
import com.example.ui.theme.AuraOutline
import com.example.ui.theme.AuraOutlineSubtle
import com.example.ui.theme.AuraPink
import com.example.ui.theme.AuraSurface
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraTextTertiary
import com.example.ui.theme.AuraWhite
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: PublicProfile?,
    privateUser: PrivateUser?,
    isOwnProfile: Boolean,
    isAdmin: Boolean,
    isFollowing: Boolean,
    postsState: UiState<List<Post>>,
    savedPostIds: Set<String>,
    onBack: (() -> Unit)? = null,
    onToggleFollow: () -> Unit,
    onEditProfile: (displayName: String, bio: String, avatarData: String?, coverData: String?) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onOpenSettings: () -> Unit = {},
    onBlockUser: (PublicProfile) -> Unit = {},
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
    onOpenPost: (Post) -> Unit,
    onDeletePost: (Post) -> Unit,
    onOpenCreate: () -> Unit,
    isBusy: Boolean = false,
) {
    if (onBack != null) {
        BackHandler { onBack() }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var postToDelete by remember { mutableStateOf<Post?>(null) }

    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val userPosts = remember(allPosts, profile?.userId) {
        allPosts.filter { it.authorId == profile?.userId }
    }
    val savedPosts = remember(allPosts, savedPostIds) {
        allPosts.filter { it.id in savedPostIds }
    }
    val displayedPosts = if (selectedTab == 0) userPosts else savedPosts

    if (profile == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), Alignment.Center) {
            Text("Profile not found", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 100.dp),
    ) {
        item(key = "header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Cover banner + top controls + overlapping avatar
                Box(modifier = Modifier.fillMaxWidth().height(198.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().height(152.dp)) {
                        if (!profile.coverData.isNullOrBlank()) {
                            AuraMediaImage(
                                mediaUrl = profile.coverData,
                                contentDescription = "Profile cover image",
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            AsyncImage(
                                model = R.drawable.img_profile_cover_1797686833667,
                                contentDescription = "Default AuraFlow cover banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(AuraBlack.copy(alpha = 0.2f), AuraBlack.copy(alpha = 0.72f))
                                    )
                                ),
                        )
                        if (onBack != null) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                                    .background(AuraBlack.copy(alpha = 0.5f), CircleShape),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = AuraWhite)
                            }
                        }
                        if (isOwnProfile) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .background(AuraBlack.copy(alpha = 0.5f), CircleShape)
                                    .testTag("profile_settings_button"),
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = AuraWhite)
                            }
                        }
                    }

                    AuraAvatar(
                        avatarData = profile.avatarData,
                        displayName = profile.displayName,
                        size = 92.dp,
                        showGlowRing = true,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .background(MaterialTheme.colorScheme.background, CircleShape),
                    )
                }

                // Name, handle, bio
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (profile.accountPrivacy == "private") {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Private account",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = profile.displayName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "@${profile.username}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (profile.accountType != "personal") {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = profile.accountType.replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    if (profile.businessCategory.isNotBlank() && profile.accountType != "personal") {
                        Text(
                            text = profile.businessCategory,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (profile.bio.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (profile.contactInfo.isNotBlank() && profile.accountType != "personal") {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = profile.contactInfo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // Stats row
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            ProfileStat("Posts", formatCompactCount(userPosts.size.toLong().coerceAtLeast(profile.postsCount)))
                            ProfileStat("Followers", formatCompactCount(profile.followersCount))
                            ProfileStat("Following", formatCompactCount(profile.followingCount))
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Action buttons
                    if (isOwnProfile) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { showEditSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("edit_profile_button"),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Edit Profile", color = MaterialTheme.colorScheme.onSurface)
                            }
                            if (isAdmin) {
                                Button(
                                    onClick = onOpenAdmin,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary, contentColor = MaterialTheme.colorScheme.onTertiary),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("profile_admin_button"),
                                ) {
                                    Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Admin")
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onToggleFollow,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isFollowing) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.primary,
                                    contentColor = if (isFollowing) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                                ),
                                border = if (isFollowing) BorderStroke(1.dp, MaterialTheme.colorScheme.outline) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Text(if (isFollowing) "Following" else "Follow", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = { onBlockUser(profile) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("profile_block_user_button"),
                            ) {
                                Icon(Icons.Rounded.Block, contentDescription = "Block user", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                }

                // Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        if (selectedTab < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                color = if (selectedTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            )
                        }
                    },
                    divider = { Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant)) },
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Rounded.GridOn, contentDescription = "Posts grid", modifier = Modifier.size(20.dp)) },
                        text = { Text("Posts") },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isOwnProfile) {
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            icon = { Icon(Icons.Rounded.Bookmark, contentDescription = "Saved posts", modifier = Modifier.size(20.dp)) },
                            text = { Text("Saved") },
                            selectedContentColor = MaterialTheme.colorScheme.secondary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (displayedPosts.isEmpty()) {
            item(key = "empty_grid") {
                AuraEmptyState(
                    title = if (selectedTab == 0) "No posts yet" else "Nothing saved yet",
                    message = if (selectedTab == 0 && isOwnProfile) {
                        "Share your first photo or reel to build your gallery."
                    } else if (selectedTab == 0) {
                        "This creator hasn't published yet."
                    } else {
                        "Tap the bookmark icon on any post or reel to keep it here."
                    },
                    actionLabel = if (selectedTab == 0 && isOwnProfile) "Create Post" else null,
                    onAction = if (selectedTab == 0 && isOwnProfile) onOpenCreate else null,
                )
            }
        } else {
            val rows = displayedPosts.chunked(3)
            items(rows.size) { rowIdx ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    rows[rowIdx].forEach { post ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(AuraSurface)
                                .clickable { onOpenPost(post) },
                        ) {
                            AuraMediaImage(
                                mediaUrl = if (post.mediaType == "video") post.thumbnailData ?: post.mediaUrl else post.mediaUrl,
                                contentDescription = post.caption,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (post.mediaType == "video") {
                                Icon(
                                    Icons.Rounded.PlayArrow,
                                    contentDescription = "Reel",
                                    tint = AuraWhite,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(18.dp),
                                )
                            }
                            if (isOwnProfile && selectedTab == 0) {
                                IconButton(
                                    onClick = { postToDelete = post },
                                    modifier = Modifier.align(Alignment.BottomEnd),
                                ) {
                                    Surface(shape = CircleShape, color = AuraBlack.copy(alpha = 0.65f)) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete post",
                                            tint = AuraError,
                                            modifier = Modifier.padding(4.dp).size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(3 - rows[rowIdx].size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showEditSheet) {
        var name by remember { mutableStateOf(profile.displayName) }
        var bio by remember { mutableStateOf(profile.bio) }
        var newAvatar by remember { mutableStateOf<String?>(null) }
        var newCover by remember { mutableStateOf<String?>(null) }
        var editError by remember { mutableStateOf<String?>(null) }
        var nameTouched by remember { mutableStateOf(false) }

        val nameValidation = AuraValidators.validateDisplayName(name)
        val bioValidation = AuraValidators.validateBio(bio)
        val showNameError = nameTouched && !nameValidation.isValid
        val canSave = !isBusy && nameValidation.isValid && bioValidation.isValid

        val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) scope.launch {
                MediaUtils.prepareAvatarDataUri(context, uri)
                    .onSuccess { newAvatar = it; editError = null }
                    .onFailure { editError = it.localizedMessage }
            }
        }
        val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) scope.launch {
                MediaUtils.prepareCoverDataUri(context, uri)
                    .onSuccess { newCover = it; editError = null }
                    .onFailure { editError = it.localizedMessage }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { if (!isBusy) showEditSheet = false },
            containerColor = AuraObsidian,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Edit Profile", style = MaterialTheme.typography.headlineSmall, color = AuraWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, AuraOutline),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = AuraGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (newAvatar != null) "Avatar Ready" else "New Avatar", color = AuraWhite)
                    }
                    OutlinedButton(
                        onClick = { coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, AuraOutline),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = AuraGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (newCover != null) "Cover Ready" else "New Cover", color = AuraWhite)
                    }
                }
                val colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AuraGreen,
                    unfocusedBorderColor = AuraOutline,
                    errorBorderColor = AuraError,
                    focusedContainerColor = AuraSurface,
                    unfocusedContainerColor = AuraSurface,
                    errorContainerColor = AuraSurface,
                    focusedTextColor = AuraWhite,
                    unfocusedTextColor = AuraWhite,
                    errorTextColor = AuraWhite,
                    errorLabelColor = AuraError,
                    errorCursorColor = AuraError,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(AuraValidators.MAX_FULL_NAME_LENGTH + 1)
                        nameTouched = true
                        editError = null
                    },
                    label = { Text("Display name") },
                    isError = showNameError,
                    supportingText = if (showNameError) {
                        {
                            Text(
                                nameValidation.errorMessage.orEmpty(),
                                color = AuraError,
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                    } else null,
                    enabled = !isBusy,
                    singleLine = true,
                    colors = colors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input"),
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = {
                        bio = it.take(AuraValidators.MAX_BIO_LENGTH + 1)
                        editError = null
                    },
                    label = { Text("Bio") },
                    isError = !bioValidation.isValid,
                    supportingText = {
                        Text(
                            text = bioValidation.errorMessage ?: "${bio.length}/${AuraValidators.MAX_BIO_LENGTH}",
                            color = if (!bioValidation.isValid) AuraError else AuraTextTertiary,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    },
                    enabled = !isBusy,
                    minLines = 2,
                    maxLines = 4,
                    colors = colors,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_bio_input"),
                )
                editError?.let { Text(it, color = AuraError, style = MaterialTheme.typography.bodySmall) }
                Button(
                    onClick = {
                        nameTouched = true
                        if (canSave) {
                            onEditProfile(name.trim(), bio.trim(), newAvatar, newCover)
                            showEditSheet = false
                        }
                    },
                    enabled = canSave,
                    colors = ButtonDefaults.buttonColors(containerColor = AuraGreen, contentColor = AuraBlack),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("edit_profile_save_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = AuraBlack, strokeWidth = 2.dp)
                    } else {
                        Text("Save Changes", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSettingsSheet = false },
            containerColor = AuraObsidian,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("Settings", style = MaterialTheme.typography.headlineSmall, color = AuraWhite)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AuraSurface,
                    border = BorderStroke(1.dp, AuraOutlineSubtle),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Activity Notifications", style = MaterialTheme.typography.titleMedium, color = AuraWhite)
                            Text("Likes, comments, and new followers", style = MaterialTheme.typography.bodySmall, color = AuraTextSecondary)
                        }
                        Switch(
                            checked = privateUser?.notificationsEnabled ?: true,
                            onCheckedChange = onToggleNotifications,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AuraBlack,
                                checkedTrackColor = AuraGreen,
                            ),
                        )
                    }
                }
                if (privateUser?.email?.isNotBlank() == true) {
                    Text(
                        text = "Signed in privately as ${privateUser.email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = AuraTextTertiary,
                    )
                }
                if (isAdmin) {
                    Button(
                        onClick = {
                            showSettingsSheet = false
                            onOpenAdmin()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AuraGold, contentColor = AuraBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Open Admin Console")
                    }
                }
                OutlinedButton(
                    onClick = {
                        showSettingsSheet = false
                        onSignOut()
                    },
                    border = BorderStroke(1.dp, AuraError.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = AuraError, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", color = AuraError)
                }
            }
        }
    }

    postToDelete?.let { post ->
        AlertDialog(
            onDismissRequest = { postToDelete = null },
            containerColor = AuraObsidian,
            title = { Text("Delete post?", color = AuraWhite) },
            text = { Text("This will permanently remove your post from AuraFlow.", color = AuraTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePost(post)
                        postToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AuraError, contentColor = AuraBlack),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { postToDelete = null }) { Text("Cancel", color = AuraTextSecondary) }
            },
        )
    }
}

@Composable
private fun ProfileStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
