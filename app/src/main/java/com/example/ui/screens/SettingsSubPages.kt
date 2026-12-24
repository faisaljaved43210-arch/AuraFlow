package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AuraValidators
import com.example.data.DeviceSession
import com.example.data.PrivateUser
import com.example.data.PublicProfile
import com.example.ui.components.AuraAvatar
import com.example.ui.theme.AuraThemeExtras
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
internal fun SettingsSubTopBar(
    title: String,
    onBack: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("settings_sub_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
internal fun SettingsInfoBanner(
    icon: ImageVector,
    text: String,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    Surface(
        color = tint.copy(alpha = 0.10f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
internal fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
internal fun SettingsSimpleNavRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = "Open $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun AccountCenterPage(
    myProfile: PublicProfile?,
    myPrivateUser: PrivateUser?,
    onBack: () -> Unit,
    onNavigate: (SettingsPage) -> Unit,
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Account Center", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AuraAvatar(
                            avatarData = myProfile?.avatarData,
                            displayName = myProfile?.displayName ?: "A",
                            size = 68.dp,
                            showGlowRing = true,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = myProfile?.displayName?.ifBlank { "AuraFlow User" } ?: "AuraFlow User",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "@${myProfile?.username.orEmpty()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        if (!myPrivateUser?.email.isNullOrBlank()) {
                            Text(
                                text = myPrivateUser?.email.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        SettingsSimpleNavRow(
                            icon = Icons.Rounded.Person,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = "Personal Details",
                            subtitle = "Full name, username, email, date of birth & bio",
                            onClick = { onNavigate(SettingsPage.PERSONAL_DETAILS) },
                            testTag = "account_center_personal_details",
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                        )
                        SettingsSimpleNavRow(
                            icon = Icons.Rounded.Key,
                            iconTint = AuraThemeExtras.colors.accentBlue,
                            title = "Password and Security",
                            subtitle = "Google sign-in protection & recovery info",
                            onClick = { onNavigate(SettingsPage.PASSWORD_SECURITY) },
                            testTag = "account_center_password_security",
                        )
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                        )
                        SettingsSimpleNavRow(
                            icon = Icons.Rounded.Info,
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            title = "Account Information",
                            subtitle = "Creation date, account status & overview",
                            onClick = { onNavigate(SettingsPage.ACCOUNT_INFO) },
                            testTag = "account_center_account_info",
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PersonalDetailsPage(
    myProfile: PublicProfile?,
    myPrivateUser: PrivateUser?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSave: (String, String, String, () -> Unit) -> Unit,
) {
    var displayName by rememberSaveable(myProfile?.displayName) { mutableStateOf(myProfile?.displayName.orEmpty()) }
    var bio by rememberSaveable(myProfile?.bio) { mutableStateOf(myProfile?.bio.orEmpty()) }
    var dateOfBirth by rememberSaveable(myPrivateUser?.dateOfBirth) { mutableStateOf(myPrivateUser?.dateOfBirth.orEmpty()) }
    var nameTouched by remember { mutableStateOf(false) }
    var dobTouched by remember { mutableStateOf(false) }

    val nameValidation = AuraValidators.validateDisplayName(displayName)
    val dobValidation = AuraValidators.validateDateOfBirth(dateOfBirth)
    val bioValidation = AuraValidators.validateBio(bio)
    val showNameError = nameTouched && !nameValidation.isValid
    val showDobError = dobTouched && !dobValidation.isValid
    val canSave = !isBusy && nameValidation.isValid && dobValidation.isValid && bioValidation.isValid

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Personal Details", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        displayName = it.take(AuraValidators.MAX_FULL_NAME_LENGTH + 1)
                        nameTouched = true
                    },
                    label = { Text("Full / Display Name") },
                    isError = showNameError,
                    supportingText = if (showNameError) {
                        {
                            Text(
                                nameValidation.errorMessage.orEmpty(),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else null,
                    enabled = !isBusy,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("personal_display_name_input"),
                )
            }
            item {
                OutlinedTextField(
                    value = "@${myProfile?.username.orEmpty()}",
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null) },
                    label = { Text("Username (reserved)") },
                    supportingText = { Text("Unique usernames are locked to your profile claim.") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                OutlinedTextField(
                    value = myPrivateUser?.email.orEmpty().ifBlank { "Signed in with Google" },
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null) },
                    label = { Text("Email Address (private)") },
                    supportingText = { Text("Visible only to you and verified by Google Sign-In.") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                OutlinedTextField(
                    value = dateOfBirth,
                    onValueChange = {
                        dateOfBirth = it.take(AuraValidators.MAX_DOB_LENGTH + 1)
                        dobTouched = true
                    },
                    label = { Text("Date of Birth (private)") },
                    placeholder = { Text("e.g. 1998-05-14") },
                    isError = showDobError,
                    supportingText = if (showDobError) {
                        {
                            Text(
                                dobValidation.errorMessage.orEmpty(),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    } else {
                        { Text("Optional. Format: YYYY-MM-DD") }
                    },
                    enabled = !isBusy,
                    leadingIcon = { Icon(Icons.Rounded.Cake, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("personal_dob_input"),
                )
            }
            item {
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(AuraValidators.MAX_BIO_LENGTH + 1) },
                    label = { Text("Bio / Profile Information") },
                    isError = !bioValidation.isValid,
                    supportingText = {
                        Text(
                            text = bioValidation.errorMessage ?: "${bio.length} / ${AuraValidators.MAX_BIO_LENGTH} characters",
                            color = if (!bioValidation.isValid) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    enabled = !isBusy,
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("personal_bio_input"),
                )
            }
            item {
                Button(
                    onClick = {
                        nameTouched = true
                        dobTouched = true
                        if (canSave) {
                            onSave(displayName.trim(), bio.trim(), dateOfBirth.trim(), onBack)
                        }
                    },
                    enabled = canSave,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("personal_details_save_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text("Save Changes", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun PasswordSecurityPage(
    myPrivateUser: PrivateUser?,
    onBack: () -> Unit,
    onOpenLoginActivity: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Password and Security", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SettingsInfoBanner(
                    icon = Icons.Rounded.Shield,
                    tint = MaterialTheme.colorScheme.primary,
                    text = "Your account signs in with Google (${myPrivateUser?.email.orEmpty().ifBlank { "verified Google account" }}). Passwords are never stored inside AuraFlow.",
                )
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Change Password & Recovery",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Because this app uses Google Sign-In instead of Email/Password authentication, password changes and account recovery are managed directly inside your Google Account security settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Status: Managed by Google (this preview build uses Google Sign-In only).",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingsSimpleNavRow(
                        icon = Icons.Rounded.Devices,
                        iconTint = AuraThemeExtras.colors.accentBlue,
                        title = "Review Login Activity & Saved Login",
                        subtitle = "Manage active devices and auto sign-in",
                        onClick = onOpenLoginActivity,
                        testTag = "password_security_open_login_activity",
                    )
                }
            }
        }
    }
}

@Composable
fun AccountInformationPage(
    myProfile: PublicProfile?,
    myPrivateUser: PrivateUser?,
    onBack: () -> Unit,
) {
    val formatter = remember { SimpleDateFormat("MMM d, yyyy", Locale.US) }
    val createdText = myPrivateUser?.createdAt?.toDate()?.let { formatter.format(it) }
        ?: myProfile?.createdAt?.toDate()?.let { formatter.format(it) }
        ?: "Just created"

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Account Information", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        InfoKeyValueRow("Date Joined", createdText)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        InfoKeyValueRow(
                            "Account Status",
                            (myPrivateUser?.accountStatus ?: "active").replaceFirstChar { it.uppercase() },
                            valueColor = if (myPrivateUser?.accountStatus == "suspended") {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        InfoKeyValueRow(
                            "Account Privacy",
                            if (myProfile?.accountPrivacy == "private") "Private" else "Public",
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        InfoKeyValueRow(
                            "Account Type",
                            (myProfile?.accountType ?: "personal").replaceFirstChar { it.uppercase() },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        InfoKeyValueRow(
                            "Account ID",
                            myProfile?.userId?.let { if (it.length > 10) "${it.take(6)}••••${it.takeLast(4)}" else it } ?: "—",
                        )
                    }
                }
            }
            item {
                SettingsInfoBanner(
                    icon = Icons.Rounded.Lock,
                    text = "Only you (and verified workspace moderators for account status) are authorized to access your private account record.",
                )
            }
        }
    }
}

@Composable
private fun InfoKeyValueRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun NotificationsSettingsPage(
    myPrivateUser: PrivateUser?,
    onBack: () -> Unit,
    onUpdatePrefs: (Map<String, Any>, String?) -> Unit,
) {
    val paused = myPrivateUser?.pauseAllNotifications ?: false
    val notifyLikes = myPrivateUser?.notifyLikes ?: true
    val notifyComments = myPrivateUser?.notifyComments ?: true
    val notifyFollowers = myPrivateUser?.notifyFollowers ?: true
    val notifyDMs = myPrivateUser?.notifyDirectMessages ?: true
    val notifyStories = myPrivateUser?.notifyStoryReplies ?: true
    val notifyLive = myPrivateUser?.notifyLiveVideos ?: false

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Notifications", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingsToggleRow(
                        title = "Pause All Notifications",
                        subtitle = if (paused) {
                            "All alerts are paused. Turn off to restore your previous selections."
                        } else {
                            "Temporarily mute all notification categories"
                        },
                        checked = paused,
                        onCheckedChange = { next ->
                            onUpdatePrefs(
                                mapOf(
                                    "pauseAllNotifications" to next,
                                    "notificationsEnabled" to !next,
                                ),
                                if (next) "All notifications paused" else "Notifications restored",
                            )
                        },
                        testTag = "notif_toggle_pause_all",
                    )
                }
            }
            if (paused) {
                item {
                    SettingsInfoBanner(
                        icon = Icons.Rounded.NotificationsOff,
                        tint = MaterialTheme.colorScheme.secondary,
                        text = "Your individual notification preferences are saved and will automatically restore when you turn Pause All off.",
                    )
                }
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        SettingsToggleRow(
                            title = "Likes",
                            subtitle = "When someone likes your photo or reel",
                            checked = if (paused) false else notifyLikes,
                            enabled = !paused,
                            onCheckedChange = { onUpdatePrefs(mapOf("notifyLikes" to it), null) },
                            testTag = "notif_toggle_likes",
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsToggleRow(
                            title = "Comments",
                            subtitle = "When someone comments on your post",
                            checked = if (paused) false else notifyComments,
                            enabled = !paused,
                            onCheckedChange = { onUpdatePrefs(mapOf("notifyComments" to it), null) },
                            testTag = "notif_toggle_comments",
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsToggleRow(
                            title = "New Followers",
                            subtitle = "When a creator starts following you",
                            checked = if (paused) false else notifyFollowers,
                            enabled = !paused,
                            onCheckedChange = { onUpdatePrefs(mapOf("notifyFollowers" to it), null) },
                            testTag = "notif_toggle_followers",
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsToggleRow(
                            title = "Direct Messages",
                            subtitle = "New chat messages in your inbox",
                            checked = if (paused) false else notifyDMs,
                            enabled = !paused,
                            onCheckedChange = { onUpdatePrefs(mapOf("notifyDirectMessages" to it), null) },
                            testTag = "notif_toggle_dms",
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsToggleRow(
                            title = "Story Replies",
                            subtitle = "Replies and reactions to your stories",
                            checked = if (paused) false else notifyStories,
                            enabled = !paused,
                            onCheckedChange = { onUpdatePrefs(mapOf("notifyStoryReplies" to it), null) },
                            testTag = "notif_toggle_stories",
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsToggleRow(
                            title = "Live Videos",
                            subtitle = "When accounts you follow go live",
                            checked = if (paused) false else notifyLive,
                            enabled = !paused,
                            onCheckedChange = { onUpdatePrefs(mapOf("notifyLiveVideos" to it), null) },
                            testTag = "notif_toggle_live",
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AccountPrivacyPage(
    myProfile: PublicProfile?,
    myPrivateUser: PrivateUser?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onUpdatePrivacy: (Boolean, () -> Unit) -> Unit,
) {
    val isPrivate = (myProfile?.accountPrivacy ?: myPrivateUser?.accountPrivacy) == "private"
    var showConfirmPrivate by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Account Privacy", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingsToggleRow(
                        title = "Private Account",
                        subtitle = if (isPrivate) {
                            "Only approved followers can view your posts and reels."
                        } else {
                            "Anyone signed into AuraFlow can view your posts and reels."
                        },
                        checked = isPrivate,
                        enabled = !isBusy,
                        onCheckedChange = { next ->
                            if (next) {
                                showConfirmPrivate = true
                            } else {
                                onUpdatePrivacy(false) {}
                            }
                        },
                        testTag = "privacy_toggle_private",
                    )
                }
            }
            item {
                SettingsInfoBanner(
                    icon = Icons.Rounded.Lock,
                    tint = if (isPrivate) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    text = if (isPrivate) {
                        "Your posts are enforced as private on the server. Non-followers cannot access your post documents."
                    } else {
                        "Switching to Private immediately updates your existing non-removed posts so only followers can access them."
                    },
                )
            }
        }
    }

    if (showConfirmPrivate) {
        AlertDialog(
            onDismissRequest = { showConfirmPrivate = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Switch to Private Account?",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "Only approved followers will be able to see your photos and videos.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmPrivate = false },
                    modifier = Modifier.testTag("privacy_confirm_cancel"),
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmPrivate = false
                        onUpdatePrivacy(true) {}
                    },
                    modifier = Modifier.testTag("privacy_confirm_make_private"),
                ) {
                    Text("Make Private")
                }
            },
        )
    }
}

@Composable
fun SecurityLoginPage(
    myPrivateUser: PrivateUser?,
    sessions: List<DeviceSession>,
    currentSessionId: String,
    onBack: () -> Unit,
    onToggleSavedLogin: (Boolean) -> Unit,
    onRevokeSession: (String, Boolean) -> Unit,
    onRevokeAllSessions: () -> Unit,
) {
    val savedLogin = myPrivateUser?.savedLoginEnabled ?: true
    val activeSessions = sessions.filter { !it.revoked }
    val timeFormatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.US) }
    var showRevokeAllConfirm by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Security & Login", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Honest Two-Factor Authentication status
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                            Text(
                                text = "Two-Factor Authentication (2FA)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "Status: Not configured in AuraFlow (protected by your Google Account 2-Step Verification).",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                        Text(
                            text = "In-app SMS or TOTP MFA requires enabling Firebase Multi-Factor Authentication in the Firebase Console. Manage 2-Step Verification directly in your Google Account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Saved Login Information
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingsToggleRow(
                        title = "Saved Login Information",
                        subtitle = "Allow automatic Google Sign-In on this device when launching AuraFlow. Zero passwords are stored.",
                        checked = savedLogin,
                        onCheckedChange = onToggleSavedLogin,
                        testTag = "security_toggle_saved_login",
                    )
                }
            }

            // Active Login Activity Sessions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Login Activity (${activeSessions.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (activeSessions.isNotEmpty()) {
                        TextButton(
                            onClick = { showRevokeAllConfirm = true },
                            modifier = Modifier.testTag("security_logout_all_button"),
                        ) {
                            Text("Log Out All Devices", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            if (activeSessions.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No active device sessions recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            activeSessions.forEachIndexed { index, session ->
                                val isThisDevice = session.id == currentSessionId
                                val lastActive = session.lastActiveAt?.toDate()?.let { timeFormatter.format(it) } ?: "Active now"
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Icons.Rounded.PhoneAndroid,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = session.deviceName.ifBlank { "Android Device" },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            if (isThisDevice) {
                                                Text(
                                                    text = "This device",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${session.platform} • $lastActive",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(
                                        onClick = { onRevokeSession(session.id, isThisDevice) },
                                        modifier = Modifier.testTag("session_logout_${session.id}"),
                                    ) {
                                        Text("Log Out", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                if (index < activeSessions.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRevokeAllConfirm) {
        AlertDialog(
            onDismissRequest = { showRevokeAllConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Log out all devices?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This marks every active session as signed out and signs you out of this device.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            dismissButton = {
                TextButton(onClick = { showRevokeAllConfirm = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRevokeAllConfirm = false
                        onRevokeAllSessions()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                ) {
                    Text("Log Out All")
                }
            },
        )
    }
}
