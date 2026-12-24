package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DataSaverOn
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AuraValidators
import com.example.data.BlockedUser
import com.example.data.DeviceSession
import com.example.data.Post
import com.example.data.PrivateUser
import com.example.data.PublicProfile
import com.example.ui.components.AuraAvatar
import com.example.ui.theme.AuraThemeExtras

enum class SettingsPage {
    MAIN,
    ACCOUNT_CENTER,
    PERSONAL_DETAILS,
    PASSWORD_SECURITY,
    ACCOUNT_INFO,
    NOTIFICATIONS,
    PRIVACY,
    SECURITY_LOGIN,
    INTERACTIONS,
    BLOCKED_ACCOUNTS,
    MEDIA_DATA,
    APPEARANCE,
    ACCOUNT_TYPE,
    HELP_CENTER,
    REPORT_PROBLEM,
    PRIVACY_POLICY,
    TERMS_OF_USE,
    ABOUT,
}

private data class SettingsEntry(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconTint: Color,
    val keywords: String,
    val target: SettingsPage,
    val testTag: String,
)

@Composable
fun SettingsHostScreen(
    myProfile: PublicProfile?,
    myPrivateUser: PrivateUser?,
    myPosts: List<Post>,
    blockedUsers: List<BlockedUser>,
    sessions: List<DeviceSession>,
    currentSessionId: String,
    isBusy: Boolean,
    contentPadding: PaddingValues,
    onExitSettings: () -> Unit,
    onUpdatePrefs: (Map<String, Any>, String?) -> Unit,
    onUpdatePersonalDetails: (String, String, String, () -> Unit) -> Unit,
    onUpdateAccountPrivacy: (Boolean, () -> Unit) -> Unit,
    onUpdateAccountType: (String, String, String, () -> Unit) -> Unit,
    onUnblockUser: (String, String) -> Unit,
    onRevokeSession: (String, Boolean) -> Unit,
    onRevokeAllSessions: () -> Unit,
    onSubmitProblemReport: (String, String, String, String) -> Unit,
    onThemeChanged: (String) -> Unit,
    onSavedLoginChanged: (Boolean) -> Unit,
    onDataSaverChanged: (Boolean) -> Unit,
    onAddAccount: () -> Unit,
    onLogOut: () -> Unit,
) {
    var currentPage by rememberSaveable { mutableStateOf(SettingsPage.MAIN) }

    val navigateBack: () -> Unit = {
        currentPage = when (currentPage) {
            SettingsPage.MAIN -> {
                onExitSettings()
                SettingsPage.MAIN
            }
            SettingsPage.PERSONAL_DETAILS,
            SettingsPage.PASSWORD_SECURITY,
            SettingsPage.ACCOUNT_INFO,
            -> SettingsPage.ACCOUNT_CENTER
            SettingsPage.BLOCKED_ACCOUNTS -> SettingsPage.INTERACTIONS
            else -> SettingsPage.MAIN
        }
    }

    BackHandler {
        navigateBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(contentPadding),
    ) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                if (targetState == SettingsPage.MAIN) {
                    (fadeIn() + slideInHorizontally { -it / 5 }) togetherWith
                        (fadeOut() + slideOutHorizontally { it / 5 })
                } else {
                    (fadeIn() + slideInHorizontally { it / 5 }) togetherWith
                        (fadeOut() + slideOutHorizontally { -it / 5 })
                }
            },
            label = "settings_page_transition",
        ) { page ->
            when (page) {
                SettingsPage.MAIN -> SettingsMainPage(
                    myProfile = myProfile,
                    myPrivateUser = myPrivateUser,
                    blockedCount = blockedUsers.size,
                    onBack = onExitSettings,
                    onNavigate = { currentPage = it },
                    onAddAccount = onAddAccount,
                    onLogOut = onLogOut,
                )
                SettingsPage.ACCOUNT_CENTER -> AccountCenterPage(
                    myProfile = myProfile,
                    myPrivateUser = myPrivateUser,
                    onBack = navigateBack,
                    onNavigate = { currentPage = it },
                )
                SettingsPage.PERSONAL_DETAILS -> PersonalDetailsPage(
                    myProfile = myProfile,
                    myPrivateUser = myPrivateUser,
                    isBusy = isBusy,
                    onBack = navigateBack,
                    onSave = onUpdatePersonalDetails,
                )
                SettingsPage.PASSWORD_SECURITY -> PasswordSecurityPage(
                    myPrivateUser = myPrivateUser,
                    onBack = navigateBack,
                    onOpenLoginActivity = { currentPage = SettingsPage.SECURITY_LOGIN },
                )
                SettingsPage.ACCOUNT_INFO -> AccountInformationPage(
                    myProfile = myProfile,
                    myPrivateUser = myPrivateUser,
                    onBack = navigateBack,
                )
                SettingsPage.NOTIFICATIONS -> NotificationsSettingsPage(
                    myPrivateUser = myPrivateUser,
                    onBack = navigateBack,
                    onUpdatePrefs = onUpdatePrefs,
                )
                SettingsPage.PRIVACY -> AccountPrivacyPage(
                    myProfile = myProfile,
                    myPrivateUser = myPrivateUser,
                    isBusy = isBusy,
                    onBack = navigateBack,
                    onUpdatePrivacy = onUpdateAccountPrivacy,
                )
                SettingsPage.SECURITY_LOGIN -> SecurityLoginPage(
                    myPrivateUser = myPrivateUser,
                    sessions = sessions,
                    currentSessionId = currentSessionId,
                    onBack = navigateBack,
                    onToggleSavedLogin = { enabled ->
                        onSavedLoginChanged(enabled)
                        onUpdatePrefs(
                            mapOf("savedLoginEnabled" to enabled),
                            if (enabled) "Saved login enabled" else "Saved login disabled",
                        )
                    },
                    onRevokeSession = onRevokeSession,
                    onRevokeAllSessions = onRevokeAllSessions,
                )
                SettingsPage.INTERACTIONS -> InteractionsSettingsPage(
                    myPrivateUser = myPrivateUser,
                    blockedCount = blockedUsers.size,
                    onBack = navigateBack,
                    onUpdatePrefs = onUpdatePrefs,
                    onOpenBlocked = { currentPage = SettingsPage.BLOCKED_ACCOUNTS },
                )
                SettingsPage.BLOCKED_ACCOUNTS -> BlockedAccountsPage(
                    blockedUsers = blockedUsers,
                    onBack = navigateBack,
                    onUnblock = onUnblockUser,
                )
                SettingsPage.MEDIA_DATA -> MediaDataSettingsPage(
                    myPrivateUser = myPrivateUser,
                    onBack = navigateBack,
                    onToggleHighQuality = { enabled ->
                        onUpdatePrefs(
                            mapOf("uploadHighestQuality" to enabled),
                            if (enabled) "High-quality uploads enabled" else "Standard uploads enabled",
                        )
                    },
                    onToggleDataSaver = { enabled ->
                        onDataSaverChanged(enabled)
                        onUpdatePrefs(
                            mapOf("dataSaver" to enabled),
                            if (enabled) "Data Saver enabled" else "Data Saver disabled",
                        )
                    },
                )
                SettingsPage.APPEARANCE -> AppearanceSettingsPage(
                    currentThemeMode = myPrivateUser?.themeMode ?: if (AuraThemeExtras.colors.isDark) "dark" else "light",
                    onBack = navigateBack,
                    onSelectTheme = { mode ->
                        onThemeChanged(mode)
                        onUpdatePrefs(
                            mapOf("themeMode" to mode),
                            if (mode == "light") "Switched to Light Mode" else "Switched to Dark Mode",
                        )
                    },
                )
                SettingsPage.ACCOUNT_TYPE -> AccountTypeToolsPage(
                    myProfile = myProfile,
                    myPrivateUser = myPrivateUser,
                    myPosts = myPosts,
                    isBusy = isBusy,
                    onBack = navigateBack,
                    onSaveAccountType = onUpdateAccountType,
                )
                SettingsPage.HELP_CENTER -> HelpCenterPage(
                    onBack = navigateBack,
                    onOpenReportProblem = { currentPage = SettingsPage.REPORT_PROBLEM },
                )
                SettingsPage.REPORT_PROBLEM -> ReportProblemPage(
                    myUserId = myProfile?.userId.orEmpty(),
                    isBusy = isBusy,
                    onBack = navigateBack,
                    onSubmitReport = onSubmitProblemReport,
                )
                SettingsPage.PRIVACY_POLICY -> EditableLegalPage(
                    title = "Privacy Policy",
                    prefKey = "custom_privacy_policy",
                    defaultText = DEFAULT_PRIVACY_POLICY,
                    onBack = navigateBack,
                )
                SettingsPage.TERMS_OF_USE -> EditableLegalPage(
                    title = "Terms of Use",
                    prefKey = "custom_terms_of_use",
                    defaultText = DEFAULT_TERMS_OF_USE,
                    onBack = navigateBack,
                )
                SettingsPage.ABOUT -> AboutAuraFlowPage(onBack = navigateBack)
            }
        }
    }
}

@Composable
private fun SettingsMainPage(
    myProfile: PublicProfile?,
    myPrivateUser: PrivateUser?,
    blockedCount: Int,
    onBack: () -> Unit,
    onNavigate: (SettingsPage) -> Unit,
    onAddAccount: () -> Unit,
    onLogOut: () -> Unit,
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showLogoutDialog by remember { mutableStateOf(false) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val accentBlue = AuraThemeExtras.colors.accentBlue
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant

    val accountPrefsEntries = remember(primary, secondary, accentBlue) {
        listOf(
            SettingsEntry(
                title = "Notifications",
                subtitle = "Pause all, likes, comments, messages & live alerts",
                icon = Icons.Rounded.Notifications,
                iconTint = secondary,
                keywords = "notifications pause likes comments followers messages story live alerts",
                target = SettingsPage.NOTIFICATIONS,
                testTag = "settings_row_notifications",
            ),
            SettingsEntry(
                title = "Account Privacy",
                subtitle = if (myProfile?.accountPrivacy == "private") "Private account" else "Public account",
                icon = Icons.Rounded.Lock,
                iconTint = primary,
                keywords = "privacy private public followers visibility account",
                target = SettingsPage.PRIVACY,
                testTag = "settings_row_privacy",
            ),
            SettingsEntry(
                title = "Security & Login",
                subtitle = "Two-factor status, login activity & saved login",
                icon = Icons.Rounded.Security,
                iconTint = accentBlue,
                keywords = "security login activity devices sessions two factor 2fa saved password",
                target = SettingsPage.SECURITY_LOGIN,
                testTag = "settings_row_security",
            ),
        )
    }

    val interactionEntries = remember(primary, secondary, tertiary, blockedCount) {
        listOf(
            SettingsEntry(
                title = "How Others Can Interact",
                subtitle = "Message requests, tags, mentions & blocked ($blockedCount)",
                icon = Icons.Rounded.Forum,
                iconTint = secondary,
                keywords = "interact message requests tags mentions blocked accounts unblock",
                target = SettingsPage.INTERACTIONS,
                testTag = "settings_row_interactions",
            ),
            SettingsEntry(
                title = "Media & Data Quality",
                subtitle = "Upload quality & data saver",
                icon = Icons.Rounded.DataSaverOn,
                iconTint = primary,
                keywords = "media data quality upload highest compression saver autoplay",
                target = SettingsPage.MEDIA_DATA,
                testTag = "settings_row_media",
            ),
            SettingsEntry(
                title = "Appearance",
                subtitle = if (myPrivateUser?.themeMode == "light") "Light Mode" else "Dark Mode",
                icon = Icons.Rounded.Palette,
                iconTint = tertiary,
                keywords = "appearance theme light dark mode color",
                target = SettingsPage.APPEARANCE,
                testTag = "settings_row_appearance",
            ),
        )
    }

    val toolsAndHelpEntries = remember(primary, secondary, accentBlue, onSurfaceVariant, tertiary) {
        listOf(
            SettingsEntry(
                title = "Account Type & Tools",
                subtitle = "${(myProfile?.accountType ?: "personal").replaceFirstChar { it.uppercase() }} account & insights",
                icon = Icons.Rounded.Badge,
                iconTint = primary,
                keywords = "account type personal creator business category contact insights",
                target = SettingsPage.ACCOUNT_TYPE,
                testTag = "settings_row_account_type",
            ),
            SettingsEntry(
                title = "Help Center",
                subtitle = "Guides, FAQs & account support",
                icon = Icons.AutoMirrored.Rounded.HelpOutline,
                iconTint = accentBlue,
                keywords = "help center support faq guide",
                target = SettingsPage.HELP_CENTER,
                testTag = "settings_row_help",
            ),
            SettingsEntry(
                title = "Report a Problem",
                subtitle = "Send a real issue report to moderation",
                icon = Icons.Rounded.BugReport,
                iconTint = secondary,
                keywords = "report problem bug issue feedback",
                target = SettingsPage.REPORT_PROBLEM,
                testTag = "settings_row_report_problem",
            ),
            SettingsEntry(
                title = "Privacy Policy",
                subtitle = "View or edit in-app privacy policy",
                icon = Icons.Rounded.Policy,
                iconTint = onSurfaceVariant,
                keywords = "privacy policy legal data",
                target = SettingsPage.PRIVACY_POLICY,
                testTag = "settings_row_privacy_policy",
            ),
            SettingsEntry(
                title = "Terms of Use",
                subtitle = "View or edit community terms",
                icon = Icons.Rounded.Description,
                iconTint = onSurfaceVariant,
                keywords = "terms of use conditions legal rules",
                target = SettingsPage.TERMS_OF_USE,
                testTag = "settings_row_terms",
            ),
            SettingsEntry(
                title = "About AuraFlow",
                subtitle = "App version & platform details",
                icon = Icons.Rounded.Info,
                iconTint = tertiary,
                keywords = "about auraflow version info",
                target = SettingsPage.ABOUT,
                testTag = "settings_row_about",
            ),
        )
    }

    val normalized = searchQuery.trim().lowercase()
    val showAccountCenter = normalized.isEmpty() ||
        "account center personal details password security email dob date of birth".contains(normalized) ||
        listOf("account", "center", "profile", "personal", "password", "email", "info").any { it.contains(normalized) }

    val filteredGroup1 = accountPrefsEntries.filter {
        normalized.isEmpty() ||
            it.title.lowercase().contains(normalized) ||
            it.subtitle.lowercase().contains(normalized) ||
            it.keywords.contains(normalized)
    }
    val filteredGroup2 = interactionEntries.filter {
        normalized.isEmpty() ||
            it.title.lowercase().contains(normalized) ||
            it.subtitle.lowercase().contains(normalized) ||
            it.keywords.contains(normalized)
    }
    val filteredGroup3 = toolsAndHelpEntries.filter {
        normalized.isEmpty() ||
            it.title.lowercase().contains(normalized) ||
            it.subtitle.lowercase().contains(normalized) ||
            it.keywords.contains(normalized)
    }

    val nothingFound = !showAccountCenter && filteredGroup1.isEmpty() && filteredGroup2.isEmpty() && filteredGroup3.isEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Sticky Top Header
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
                    modifier = Modifier.testTag("settings_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back from Settings",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Live Search Bar
            item(key = "settings_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it.take(AuraValidators.MAX_SEARCH_LENGTH) },
                    placeholder = {
                        Text(
                            text = "Search settings",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.testTag("settings_search_clear"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(26.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input"),
                )
            }

            if (nothingFound) {
                item(key = "settings_empty") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "No settings found",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Try searching for privacy, theme, notifications, or security.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Account Center Card
            if (showAccountCenter) {
                item(key = "account_center_card") {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onNavigate(SettingsPage.ACCOUNT_CENTER) }
                            .testTag("settings_account_center_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AuraAvatar(
                                avatarData = myProfile?.avatarData,
                                displayName = myProfile?.displayName ?: "A",
                                size = 56.dp,
                                showGlowRing = true,
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = "Account Center",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                Text(
                                    text = myProfile?.displayName?.ifBlank { "AuraFlow User" } ?: "AuraFlow User",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "@${myProfile?.username?.ifBlank { "creator" } ?: "creator"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Manage your connected experiences and account settings",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Open Account Center",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (filteredGroup1.isNotEmpty()) {
                item(key = "group_account") {
                    SettingsSectionCard(
                        title = "Account & Alerts",
                        entries = filteredGroup1,
                        onNavigate = onNavigate,
                    )
                }
            }

            if (filteredGroup2.isNotEmpty()) {
                item(key = "group_interactions") {
                    SettingsSectionCard(
                        title = "Interactions & Experience",
                        entries = filteredGroup2,
                        onNavigate = onNavigate,
                    )
                }
            }

            if (filteredGroup3.isNotEmpty()) {
                item(key = "group_tools_help") {
                    SettingsSectionCard(
                        title = "Tools & Support",
                        entries = filteredGroup3,
                        onNavigate = onNavigate,
                    )
                }
            }

            // Login Footer (Add Account + Log Out)
            if (normalized.isEmpty()) {
                item(key = "settings_login_footer") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onAddAccount,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AuraThemeExtras.colors.accentBlue,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("settings_add_account_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PersonAddAlt1,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Add Account",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Button(
                            onClick = { showLogoutDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("settings_logout_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Log Out",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = {
                Text(
                    text = "Log out of AuraFlow?",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = "You can sign back in anytime with your Google account.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.testTag("settings_logout_cancel"),
                ) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("settings_logout_confirm"),
                ) {
                    Text("Log Out")
                }
            },
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    entries: List<SettingsEntry>,
    onNavigate: (SettingsPage) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp),
        )
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                entries.forEachIndexed { index, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(entry.target) }
                            .padding(horizontal = 14.dp, vertical = 14.dp)
                            .testTag(entry.testTag),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(entry.iconTint.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = entry.icon,
                                contentDescription = null,
                                tint = entry.iconTint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = entry.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open ${entry.title}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (index < entries.lastIndex) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(start = 64.dp, end = 14.dp),
                        )
                    }
                }
            }
        }
    }
}
