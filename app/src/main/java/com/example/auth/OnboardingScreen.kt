package com.example.auth

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AuraValidators
import com.example.data.MediaUtils
import com.example.ui.components.AuraAvatar
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraError
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraOutline
import com.example.ui.theme.AuraSurface
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraTextTertiary
import com.example.ui.theme.AuraWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun OnboardingScreen(
    isBusy: Boolean,
    initialFullName: String = "",
    initialUsername: String = "",
    onCheckUsername: suspend (String) -> Result<Boolean>,
    onSubmitProfile: (handle: String, displayName: String, bio: String, avatarData: String?) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = remember { Firebase.auth.currentUser }

    val suggestedHandle = remember(currentUser, initialUsername) {
        initialUsername
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_.]"), "")
            .take(24)
            .takeIf { it.length >= 3 }
            ?: currentUser?.email
                ?.substringBefore('@')
                ?.lowercase(Locale.ROOT)
                ?.replace(Regex("[^a-z0-9_.]"), "")
                ?.take(20)
                ?.takeIf { it.length >= 3 }
                .orEmpty()
    }

    var handle by remember { mutableStateOf(suggestedHandle) }
    var displayName by remember {
        mutableStateOf(
            initialFullName.trim().take(AuraValidators.MAX_FULL_NAME_LENGTH)
                .ifBlank { currentUser?.displayName.orEmpty().trim().take(AuraValidators.MAX_FULL_NAME_LENGTH) }
        )
    }
    var bio by remember { mutableStateOf("") }
    var avatarData by remember { mutableStateOf<String?>(null) }
    var availabilityMsg by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var checkingHandle by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var handleTouched by remember { mutableStateOf(false) }
    var displayNameTouched by remember { mutableStateOf(false) }
    var submitted by remember { mutableStateOf(false) }

    val handleValidation = AuraValidators.validateUsername(handle)
    val displayNameValidation = AuraValidators.validateDisplayName(displayName)
    val bioValidation = AuraValidators.validateBio(bio)
    val showHandleError = (handleTouched || submitted) && !handleValidation.isValid
    val showDisplayNameError = (displayNameTouched || submitted) && !displayNameValidation.isValid
    val isHandleTaken = availabilityMsg?.first == false
    val canSubmit = !isBusy && !checkingHandle && handleValidation.isValid && displayNameValidation.isValid && bioValidation.isValid && !isHandleTaken

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                MediaUtils.prepareAvatarDataUri(context, uri)
                    .onSuccess {
                        avatarData = it
                        errorMsg = null
                    }
                    .onFailure { errorMsg = it.localizedMessage }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AuraBlack),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Claim your Aura",
                style = MaterialTheme.typography.displaySmall,
                color = AuraWhite,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Pick a unique handle and introduce yourself to the community.",
                style = MaterialTheme.typography.bodyMedium,
                color = AuraTextSecondary,
                textAlign = TextAlign.Center,
            )
            currentUser?.email?.takeIf { it.isNotBlank() }?.let { googleEmail ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Signed in as $googleEmail",
                    style = MaterialTheme.typography.labelMedium,
                    color = AuraGreen,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(24.dp))

            // Avatar picker
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .clip(CircleShape)
                    .background(AuraSurface)
                    .border(2.dp, AuraGreen.copy(alpha = 0.65f), CircleShape)
                    .clickable {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .testTag("onboarding_avatar_picker"),
                contentAlignment = Alignment.Center,
            ) {
                if (avatarData != null) {
                    AuraAvatar(
                        avatarData = avatarData,
                        displayName = displayName.ifBlank { "A" },
                        size = 98.dp,
                        showGlowRing = false,
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.AddAPhoto,
                            contentDescription = "Choose profile photo",
                            tint = AuraGreen,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("Photo", style = MaterialTheme.typography.labelSmall, color = AuraTextSecondary)
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AuraGreen,
                unfocusedBorderColor = AuraOutline,
                errorBorderColor = AuraError,
                focusedContainerColor = AuraSurface,
                unfocusedContainerColor = AuraSurface,
                errorContainerColor = AuraSurface,
                focusedTextColor = AuraWhite,
                unfocusedTextColor = AuraWhite,
                errorTextColor = AuraWhite,
                focusedLabelColor = AuraGreen,
                unfocusedLabelColor = AuraTextSecondary,
                errorLabelColor = AuraError,
                cursorColor = AuraGreen,
                errorCursorColor = AuraError,
            )

            OutlinedTextField(
                value = handle,
                onValueChange = { raw ->
                    handle = raw.lowercase(Locale.ROOT).take(AuraValidators.MAX_USERNAME_LENGTH + 1)
                    handleTouched = true
                    availabilityMsg = null
                    errorMsg = null
                },
                label = { Text("Unique username") },
                isError = showHandleError || isHandleTaken,
                supportingText = if (showHandleError) {
                    {
                        Text(
                            handleValidation.errorMessage.orEmpty(),
                            color = AuraError,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                } else null,
                leadingIcon = {
                    Icon(
                        Icons.Rounded.AlternateEmail,
                        contentDescription = null,
                        tint = if (showHandleError || isHandleTaken) AuraError else AuraGreen,
                    )
                },
                trailingIcon = {
                    if (checkingHandle) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = AuraGreen, strokeWidth = 2.dp)
                    } else {
                        TextButton(
                            onClick = {
                                handleTouched = true
                                val clean = handle.trim().lowercase(Locale.ROOT)
                                if (!AuraValidators.validateUsername(clean).isValid) return@TextButton
                                checkingHandle = true
                                scope.launch {
                                    onCheckUsername(clean)
                                        .onSuccess { available ->
                                            val result = AuraValidators.checkUsernameAvailability(clean, available)
                                            availabilityMsg = if (result.isValid) {
                                                true to "@$clean is available"
                                            } else {
                                                false to result.errorMessage.orEmpty()
                                            }
                                        }
                                        .onFailure { err ->
                                            availabilityMsg = false to (err.message ?: "Invalid username")
                                        }
                                    checkingHandle = false
                                }
                            },
                            enabled = handleValidation.isValid && !checkingHandle && !isBusy,
                        ) {
                            Text("Check", color = if (handleValidation.isValid && !isBusy) AuraGreen else AuraTextTertiary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_username_input"),
            )

            availabilityMsg?.let { (ok, msg) ->
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (ok) AuraGreen else AuraError,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (ok) AuraGreen else AuraError,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = displayName,
                onValueChange = {
                    displayName = it.take(AuraValidators.MAX_FULL_NAME_LENGTH + 1)
                    displayNameTouched = true
                    errorMsg = null
                },
                label = { Text("Display name") },
                isError = showDisplayNameError,
                supportingText = if (showDisplayNameError) {
                    {
                        Text(
                            displayNameValidation.errorMessage.orEmpty(),
                            color = AuraError,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_display_name_input"),
            )

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = bio,
                onValueChange = {
                    bio = it.take(AuraValidators.MAX_BIO_LENGTH + 1)
                    errorMsg = null
                },
                label = { Text("Bio (optional)") },
                minLines = 2,
                maxLines = 4,
                isError = !bioValidation.isValid,
                supportingText = {
                    val text = bioValidation.errorMessage ?: "${bio.length}/${AuraValidators.MAX_BIO_LENGTH}"
                    Text(
                        text = text,
                        color = if (!bioValidation.isValid) AuraError else AuraTextTertiary,
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_bio_input"),
            )

            errorMsg?.let { msg ->
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = msg,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = {
                    submitted = true
                    if (canSubmit) {
                        errorMsg = null
                        onSubmitProfile(handle.trim().lowercase(Locale.ROOT), displayName.trim(), bio.trim(), avatarData)
                    }
                },
                enabled = canSubmit,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AuraGreen,
                    contentColor = AuraBlack,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_complete_button"),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = AuraBlack, strokeWidth = 2.dp)
                } else {
                    Text("Enter AuraFlow", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(Modifier.height(12.dp))
            TextButton(
                onClick = onSignOut,
                border = BorderStroke(0.dp, AuraBlack),
            ) {
                Text("Use a different Google account", color = AuraTextTertiary)
            }
        }
    }
}
