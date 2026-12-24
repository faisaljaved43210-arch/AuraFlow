package com.example.ui.screens

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.R
import com.example.data.AuraValidators
import com.example.data.BUSINESS_CATEGORIES
import com.example.data.BlockedUser
import com.example.data.Post
import com.example.data.PrivateUser
import com.example.data.PublicProfile
import com.example.ui.components.AuraAvatar
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraLightBg
import com.example.ui.theme.AuraLightGreen
import com.example.ui.theme.AuraLightInk
import com.example.ui.theme.AuraLightPink
import com.example.ui.theme.AuraLightSurface
import com.example.ui.theme.AuraPink
import com.example.ui.theme.AuraSurface

internal const val DEFAULT_PRIVACY_POLICY =
    "AuraFlow Privacy Policy\n\n" +
        "Your account uses Google Sign-In. We store only the profile details, posts, messages, and settings preferences you explicitly create in Firestore.\n\n" +
        "Private Account settings are enforced on the server so non-followers cannot view private post documents. Your blocked accounts list and login activity sessions are accessible only to you.\n\n" +
        "No passwords are ever stored inside AuraFlow. You can edit this policy copy in Settings to match your deployment requirements."

internal const val DEFAULT_TERMS_OF_USE =
    "AuraFlow Terms of Use\n\n" +
        "1. Share authentic content you own or have permission to post.\n" +
        "2. Treat fellow creators with respect. Harassment, spam, impersonation, and unsafe media may be reported and removed by workspace moderators.\n" +
        "3. Use the Account Privacy and Block controls anytime to manage your experience.\n\n" +
        "You can customize these terms directly inside this screen for your community."

@Composable
fun InteractionsSettingsPage(
    myPrivateUser: PrivateUser?,
    blockedCount: Int,
    onBack: () -> Unit,
    onUpdatePrefs: (Map<String, Any>, String?) -> Unit,
    onOpenBlocked: () -> Unit,
) {
    val msgPolicy = myPrivateUser?.messageRequestsPolicy ?: "everyone"
    val tagsPolicy = myPrivateUser?.tagsPolicy ?: "everyone"
    val mentionsPolicy = myPrivateUser?.mentionsPolicy ?: "everyone"

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("How Others Can Interact", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                PolicySelectorCard(
                    title = "Message Requests",
                    subtitle = "Choose who can send you new message requests",
                    selected = msgPolicy,
                    onSelect = { onUpdatePrefs(mapOf("messageRequestsPolicy" to it), "Message requests updated") },
                    testTagPrefix = "policy_msg",
                )
            }
            item {
                PolicySelectorCard(
                    title = "Tags",
                    subtitle = "Choose who can tag your account in posts and reels",
                    selected = tagsPolicy,
                    onSelect = { onUpdatePrefs(mapOf("tagsPolicy" to it), "Tag preference updated") },
                    testTagPrefix = "policy_tags",
                )
            }
            item {
                PolicySelectorCard(
                    title = "Mentions",
                    subtitle = "Choose who can @mention you in captions and comments",
                    selected = mentionsPolicy,
                    onSelect = { onUpdatePrefs(mapOf("mentionsPolicy" to it), "Mention preference updated") },
                    testTagPrefix = "policy_mentions",
                )
            }
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingsSimpleNavRow(
                        icon = Icons.Rounded.Block,
                        iconTint = MaterialTheme.colorScheme.error,
                        title = "Blocked Accounts",
                        subtitle = if (blockedCount == 0) "No blocked accounts" else "$blockedCount blocked account${if (blockedCount == 1) "" else "s"}",
                        onClick = onOpenBlocked,
                        testTag = "interactions_open_blocked",
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicySelectorCard(
    title: String,
    subtitle: String,
    selected: String,
    onSelect: (String) -> Unit,
    testTagPrefix: String,
) {
    val options = listOf(
        "everyone" to "Everyone",
        "following" to "People You Follow",
        "none" to "No One",
    )
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 12.dp)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(4.dp))
            options.forEach { (value, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(value) }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("${testTagPrefix}_$value"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = selected == value,
                        onClick = { onSelect(value) },
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
fun BlockedAccountsPage(
    blockedUsers: List<BlockedUser>,
    onBack: () -> Unit,
    onUnblock: (String, String) -> Unit,
) {
    var pendingUnblock by remember { mutableStateOf<BlockedUser?>(null) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Blocked Accounts", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (blockedUsers.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Block,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp),
                            )
                            Text("No blocked accounts", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "You can block an account from any post menu or creator profile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(blockedUsers, key = { it.blockedUserId }) { blocked ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AuraAvatar(
                                avatarData = blocked.blockedAvatarData,
                                displayName = blocked.blockedDisplayName.ifBlank { blocked.blockedUsername },
                                size = 44.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = blocked.blockedDisplayName.ifBlank { blocked.blockedUsername },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "@${blocked.blockedUsername}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = { pendingUnblock = blocked },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("unblock_user_${blocked.blockedUserId}"),
                            ) {
                                Text("Unblock")
                            }
                        }
                    }
                }
            }
        }
    }

    pendingUnblock?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingUnblock = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Unblock @${target.blockedUsername}?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Their public posts and profile will be visible to you again.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingUnblock = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingUnblock = null
                        onUnblock(target.blockedUserId, target.blockedUsername)
                    },
                    modifier = Modifier.testTag("unblock_confirm_button"),
                ) {
                    Text("Unblock")
                }
            },
        )
    }
}

@Composable
fun MediaDataSettingsPage(
    myPrivateUser: PrivateUser?,
    onBack: () -> Unit,
    onToggleHighQuality: (Boolean) -> Unit,
    onToggleDataSaver: (Boolean) -> Unit,
) {
    val highQuality = myPrivateUser?.uploadHighestQuality ?: false
    val dataSaver = myPrivateUser?.dataSaver ?: false

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Media & Data Quality", onBack)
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
                        SettingsToggleRow(
                            title = "Upload at Highest Quality",
                            subtitle = "Use sharper 1080px image encoding (up to Firestore free-tier limit) instead of standard 760px compression.",
                            checked = highQuality,
                            onCheckedChange = onToggleHighQuality,
                            testTag = "media_toggle_high_quality",
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        SettingsToggleRow(
                            title = "Data Saver",
                            subtitle = "Load downsampled images and pause automatic video playback until tapped.",
                            checked = dataSaver,
                            onCheckedChange = onToggleDataSaver,
                            testTag = "media_toggle_data_saver",
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AppearanceSettingsPage(
    currentThemeMode: String,
    onBack: () -> Unit,
    onSelectTheme: (String) -> Unit,
) {
    val isDark = currentThemeMode != "light"

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Appearance", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = "Choose how AuraFlow looks across every screen. Dark Mode is the default signature experience.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ThemePreviewCard(
                        title = "Dark Mode",
                        subtitle = "Default matte black",
                        icon = Icons.Rounded.DarkMode,
                        selected = isDark,
                        previewBg = AuraBlack,
                        previewCard = AuraSurface,
                        previewInk = Color.White,
                        accentPrimary = AuraGreen,
                        accentSecondary = AuraPink,
                        onClick = { onSelectTheme("dark") },
                        modifier = Modifier.weight(1f).testTag("theme_card_dark"),
                    )
                    ThemePreviewCard(
                        title = "Light Mode",
                        subtitle = "Crisp daylight",
                        icon = Icons.Rounded.LightMode,
                        selected = !isDark,
                        previewBg = AuraLightBg,
                        previewCard = AuraLightSurface,
                        previewInk = AuraLightInk,
                        accentPrimary = AuraLightGreen,
                        accentSecondary = AuraLightPink,
                        onClick = { onSelectTheme("light") },
                        modifier = Modifier.weight(1f).testTag("theme_card_light"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    previewBg: Color,
    previewCard: Color,
    previewInk: Color,
    accentPrimary: Color,
    accentSecondary: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(22.dp),
        modifier = modifier
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Miniature live UI preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(previewBg)
                    .border(1.dp, previewInk.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
                    .padding(10.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.size(16.dp).clip(CircleShape).background(accentPrimary))
                        Box(
                            Modifier.width(46.dp).height(7.dp).clip(RoundedCornerShape(4.dp)).background(previewInk.copy(alpha = 0.7f)),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(previewCard),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.width(28.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(accentPrimary))
                        Box(Modifier.width(20.dp).height(6.dp).clip(RoundedCornerShape(3.dp)).background(accentSecondary))
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (selected) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun AccountTypeToolsPage(
    myProfile: PublicProfile?,
    myPrivateUser: PrivateUser?,
    myPosts: List<Post>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveAccountType: (String, String, String, () -> Unit) -> Unit,
) {
    val currentType = myProfile?.accountType ?: myPrivateUser?.accountType ?: "personal"
    var pendingType by remember { mutableStateOf<String?>(null) }
    var category by rememberSaveable(myProfile?.businessCategory) { mutableStateOf(myProfile?.businessCategory.orEmpty()) }
    var contactInfo by rememberSaveable(myProfile?.contactInfo) { mutableStateOf(myProfile?.contactInfo.orEmpty()) }
    var contactTouched by remember { mutableStateOf(false) }
    val contactValidation = AuraValidators.validateContactInfo(contactInfo)
    val showContactError = contactTouched && !contactValidation.isValid

    val types = listOf(
        Triple("personal", "Personal", "Everyday sharing, friends & discovery."),
        Triple("creator", "Creator", "Artist and content creator label with insights preview."),
        Triple("business", "Business", "Brand category and public contact information."),
    )

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Account Type & Tools", onBack)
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
                    Column(Modifier.padding(vertical = 8.dp)) {
                        types.forEachIndexed { idx, (key, label, desc) ->
                            val selected = currentType == key
                            val icon = when (key) {
                                "creator" -> Icons.Rounded.Star
                                "business" -> Icons.Rounded.Business
                                else -> Icons.Rounded.Person
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (key != currentType) pendingType = key
                                    }
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("account_type_$key"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (selected) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            if (idx < types.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            if (currentType == "creator" || currentType == "business") {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Category & Contact Information",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(BUSINESS_CATEGORIES) { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(cat) },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = contactInfo,
                                onValueChange = {
                                    contactInfo = it.take(AuraValidators.MAX_CONTACT_INFO_LENGTH + 1)
                                    contactTouched = true
                                },
                                label = { Text("Public Contact Email / Link") },
                                placeholder = { Text("hello@example.com or https://...") },
                                isError = showContactError,
                                supportingText = if (showContactError) {
                                    {
                                        Text(
                                            contactValidation.errorMessage.orEmpty(),
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                } else {
                                    { Text("Optional. Email address or https:// URL.") }
                                },
                                enabled = !isBusy,
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().testTag("business_contact_input"),
                            )
                            Button(
                                onClick = {
                                    contactTouched = true
                                    if (contactValidation.isValid) {
                                        onSaveAccountType(currentType, category, contactInfo.trim()) {}
                                    }
                                },
                                enabled = !isBusy && contactValidation.isValid,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("business_save_button"),
                            ) {
                                if (isBusy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                else Text("Save Business Details")
                            }
                        }
                    }
                }
            }

            // Honest Insights Preview (real Firestore counts + honest 0 / preview labels)
            item {
                val totalLikes = myPosts.sumOf { it.likesCount }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text("Insights Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            InsightStat("Followers", (myProfile?.followersCount ?: 0L).toString())
                            InsightStat("Posts", myPosts.size.toString())
                            InsightStat("Total Likes", totalLikes.toString())
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            InsightStat("Profile Visits", "0")
                            InsightStat("Post Reach", "0")
                            InsightStat("Status", "Preview")
                        }
                        Text(
                            text = "Profile visits and post reach require analytics event tracking and are shown as 0 (Preview) until configured.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    pendingType?.let { target ->
        val label = target.replaceFirstChar { it.uppercase() }
        AlertDialog(
            onDismissRequest = { pendingType = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Switch to $label Account?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Your profile badge and available account tools will update immediately.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingType = null }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingType = null
                        onSaveAccountType(target, category, contactInfo) {}
                    },
                    modifier = Modifier.testTag("account_type_confirm_button"),
                ) {
                    Text("Switch")
                }
            },
        )
    }
}

@Composable
private fun InsightStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun HelpCenterPage(
    onBack: () -> Unit,
    onOpenReportProblem: () -> Unit,
) {
    val faqs = listOf(
        "How does Private Account work?" to "When Private is enabled, AuraFlow sets your posts to private visibility so Firestore security rules only allow you and approved followers to read them.",
        "Where is my Saved Login stored?" to "AuraFlow uses Google Credential Manager for sign-in and never stores passwords. Turning off Saved Login disables automatic sign-in on app launch.",
        "What does Data Saver do?" to "Data Saver loads lower-memory preview bitmaps and pauses automatic video playback until you tap Play.",
        "How do I block someone?" to "Open a post's menu or visit a creator's profile and tap Block user. You can unblock them anytime from How Others Can Interact.",
    )
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Help Center", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(faqs) { (q, a) ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(q, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Button(
                    onClick = onOpenReportProblem,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Report a Problem")
                }
            }
        }
    }
}

@Composable
fun ReportProblemPage(
    myUserId: String,
    isBusy: Boolean = false,
    onBack: () -> Unit,
    onSubmitReport: (String, String, String, String) -> Unit,
) {
    val topics = listOf("App Crash", "Privacy & Safety", "Media Upload", "Messages", "Other")
    var selectedTopic by rememberSaveable { mutableStateOf(topics.first()) }
    var description by rememberSaveable { mutableStateOf("") }
    var touched by remember { mutableStateOf(false) }
    val reasonValidation = AuraValidators.validateReportReason(description)
    val showError = touched && !reasonValidation.isValid
    val canSubmit = !isBusy && reasonValidation.isValid

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("Report a Problem", onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text("Select a topic", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(topics) { topic ->
                        FilterChip(
                            selected = selectedTopic == topic,
                            onClick = { if (!isBusy) selectedTopic = topic },
                            label = { Text(topic) },
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        description = it.take(AuraValidators.MAX_REPORT_REASON_LENGTH + 1)
                        touched = true
                    },
                    label = { Text("Describe the issue") },
                    isError = showError,
                    supportingText = {
                        Text(
                            text = if (showError) {
                                reasonValidation.errorMessage.orEmpty()
                            } else {
                                "${description.length} / ${AuraValidators.MAX_REPORT_REASON_LENGTH} characters"
                            },
                            color = if (showError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    enabled = !isBusy,
                    minLines = 4,
                    maxLines = 6,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().testTag("report_problem_input"),
                )
            }
            item {
                Button(
                    onClick = {
                        touched = true
                        if (canSubmit) {
                            onSubmitReport("user", myUserId.ifBlank { "app_issue" }, "App issue: $selectedTopic", description.trim())
                            description = ""
                            touched = false
                            onBack()
                        }
                    },
                    enabled = canSubmit,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("report_problem_submit"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text("Submit Report", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun EditableLegalPage(
    title: String,
    prefKey: String,
    defaultText: String,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.applicationContext.getSharedPreferences("auraflow_legal_copy", Context.MODE_PRIVATE)
    }
    var savedText by remember(prefKey) { mutableStateOf(prefs.getString(prefKey, defaultText) ?: defaultText) }
    var isEditing by remember { mutableStateOf(false) }
    var draft by remember(savedText) { mutableStateOf(savedText) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar(title, onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp).align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                if (isEditing) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        minLines = 10,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                draft = savedText
                                isEditing = false
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("Cancel") }
                        Button(
                            onClick = {
                                savedText = draft.trim().ifBlank { defaultText }
                                prefs.edit().putString(prefKey, savedText).apply()
                                isEditing = false
                            },
                            modifier = Modifier.weight(1f),
                        ) { Text("Save Copy") }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = savedText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(18.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { isEditing = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Edit $title")
                    }
                }
            }
        }
    }
}

@Composable
fun AboutAuraFlowPage(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        SettingsSubTopBar("About AuraFlow", onBack)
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
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AsyncImage(
                            model = R.drawable.img_auraflow_crown_logo_1797688098323,
                            contentDescription = "AuraFlow Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(18.dp)),
                        )
                        Text("AuraFlow", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text("Share Your World.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    Text(
                        text = "AuraFlow is a modern social platform built with Jetpack Compose, Material 3, Firebase Firestore, and Google Credential Manager.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
    }
}
