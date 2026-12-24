package com.example.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.AuraValidators
import com.example.ui.theme.AuraBlack
import com.example.ui.theme.AuraError
import com.example.ui.theme.AuraGreen
import com.example.ui.theme.AuraOutline
import com.example.ui.theme.AuraPink
import com.example.ui.theme.AuraPurple
import com.example.ui.theme.AuraSurface
import com.example.ui.theme.AuraTextSecondary
import com.example.ui.theme.AuraTextTertiary
import com.example.ui.theme.AuraWhite
import kotlinx.coroutines.delay
import java.util.Locale

internal enum class AuthMode {
    Login,
    SignUp,
    ForgotPassword,
}

internal data class SignUpFormState(
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
)

internal fun applyAuthModeChange(
    from: AuthMode,
    to: AuthMode,
    currentSignUp: SignUpFormState,
): SignUpFormState = if (from == AuthMode.SignUp && to != AuthMode.SignUp) {
    SignUpFormState()
} else {
    currentSignUp
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onPendingProfileDraft: (fullName: String, username: String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val credentialManagerProvider = remember(context) {
        lazy { CredentialManager.create(context) }
    }

    var authMode by remember { mutableStateOf(AuthMode.Login) }
    var isGoogleLoading by remember { mutableStateOf(false) }
    var isCheckingSession by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    // Form fields & touched tracking (inline errors show once edited or attempted)
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginEmailTouched by remember { mutableStateOf(false) }
    var loginPasswordTouched by remember { mutableStateOf(false) }
    var loginSubmitted by remember { mutableStateOf(false) }

    var signUpState by remember { mutableStateOf(SignUpFormState()) }
    var signUpFullNameTouched by remember { mutableStateOf(false) }
    var signUpUsernameTouched by remember { mutableStateOf(false) }
    var signUpEmailTouched by remember { mutableStateOf(false) }
    var signUpPasswordTouched by remember { mutableStateOf(false) }
    var signUpConfirmTouched by remember { mutableStateOf(false) }
    var signUpSubmitted by remember { mutableStateOf(false) }

    var resetEmail by remember { mutableStateOf("") }
    var resetEmailTouched by remember { mutableStateOf(false) }
    var resetSubmitted by remember { mutableStateOf(false) }

    // Wait until Activity is resumed and past the 1000ms SurfaceSyncGroup sync window before invoking CredentialManager
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (!isCheckingSession) return@repeatOnLifecycle
            repeat(2) { withFrameNanos { } }
            delay(1500L)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManagerProvider.value,
                onAuthSuccess = {
                    isCheckingSession = false
                    onAuthSuccess()
                },
                onUnauthenticated = { isCheckingSession = false },
                scope = scope,
            )
        }
    }

    val switchMode: (AuthMode) -> Unit = { target ->
        focusManager.clearFocus()
        errorMessage = null
        infoMessage = null
        if (authMode == AuthMode.SignUp && target != AuthMode.SignUp) {
            signUpState = applyAuthModeChange(authMode, target, signUpState)
            signUpFullNameTouched = false
            signUpUsernameTouched = false
            signUpEmailTouched = false
            signUpPasswordTouched = false
            signUpConfirmTouched = false
            signUpSubmitted = false
            onPendingProfileDraft("", "")
        }
        if (target == AuthMode.ForgotPassword) {
            resetEmailTouched = false
            resetSubmitted = false
        }
        if (target == AuthMode.Login) {
            loginSubmitted = false
        }
        authMode = target
    }

    val triggerGoogleSignIn: () -> Unit = {
        if (!isGoogleLoading && !isCheckingSession) {
            focusManager.clearFocus()
            errorMessage = null
            infoMessage = null
            isGoogleLoading = true
            if (authMode == AuthMode.SignUp && (signUpState.fullName.isNotBlank() || signUpState.username.isNotBlank())) {
                val safeName = signUpState.fullName.trim().take(AuraValidators.MAX_FULL_NAME_LENGTH)
                val safeHandle = signUpState.username
                    .trim()
                    .lowercase(Locale.ROOT)
                    .takeIf { AuraValidators.validateUsername(it).isValid }
                    .orEmpty()
                onPendingProfileDraft(safeName, safeHandle)
            } else {
                onPendingProfileDraft("", "")
            }
            onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManagerProvider.value,
                onAuthSuccess = {
                    isGoogleLoading = false
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    isGoogleLoading = false
                    errorMessage = msg
                },
                scope = scope,
                onAuthCancelled = {
                    isGoogleLoading = false
                },
            )
        }
    }

    if (authMode != AuthMode.Login) {
        BackHandler { switchMode(AuthMode.Login) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen animated multi-color aurora waves + glowing particles
        AuraAnimatedBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // One-shot animated handwritten AuraFlow signature logo
                AuraFlowSignatureLogo()

                Spacer(Modifier.height(22.dp))

                // Dark translucent frosted glass card wrapping Login / Sign-Up / Forgot Password
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = AuraBlack.copy(alpha = 0.44f),
                    border = BorderStroke(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                AuraPink.copy(alpha = 0.45f),
                                AuraPurple.copy(alpha = 0.35f),
                                AuraGreen.copy(alpha = 0.40f),
                            ),
                        ),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        AnimatedContent(
                            targetState = authMode,
                            transitionSpec = {
                                val forward = targetState.ordinal > initialState.ordinal
                                (slideInHorizontally(tween(260)) { w -> if (forward) w / 4 else -w / 4 } +
                                    fadeIn(tween(240))) togetherWith
                                    (slideOutHorizontally(tween(220)) { w -> if (forward) -w / 4 else w / 4 } +
                                        fadeOut(tween(180)))
                            },
                            label = "authModeTransition",
                        ) { mode ->
                            when (mode) {
                                AuthMode.Login -> {
                                    val loginValidation = AuraValidators.validateLoginForm(loginIdentifier, loginPassword)
                                    LoginFormSection(
                                        identifier = loginIdentifier,
                                        onIdentifierChange = {
                                            loginIdentifier = it.trim()
                                            loginEmailTouched = true
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        emailError = if (loginEmailTouched || loginSubmitted) loginValidation.emailError else null,
                                        password = loginPassword,
                                        onPasswordChange = {
                                            loginPassword = it
                                            loginPasswordTouched = true
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        passwordError = if (loginPasswordTouched || loginSubmitted) loginValidation.passwordError else null,
                                        canSubmit = loginValidation.isValid,
                                        isLoading = isGoogleLoading,
                                        isCheckingSession = isCheckingSession,
                                        errorMessage = errorMessage,
                                        infoMessage = infoMessage,
                                        onForgotPassword = { switchMode(AuthMode.ForgotPassword) },
                                        onLoginClick = {
                                            focusManager.clearFocus()
                                            loginSubmitted = true
                                            if (loginValidation.isValid) {
                                                errorMessage = null
                                                infoMessage = "Email/Password sign-in is blocked in this AI Studio environment (Google Sign-In only). Tap Continue with Google below to sign in securely."
                                            }
                                        },
                                        onGoogleSignIn = triggerGoogleSignIn,
                                        onGoToSignUp = { switchMode(AuthMode.SignUp) },
                                    )
                                }

                                AuthMode.SignUp -> {
                                    val signUpValidation = AuraValidators.validateSignUpForm(
                                        fullName = signUpState.fullName,
                                        username = signUpState.username,
                                        email = signUpState.email,
                                        password = signUpState.password,
                                        confirmPassword = signUpState.confirmPassword,
                                    )
                                    SignUpFormSection(
                                        fullName = signUpState.fullName,
                                        onFullNameChange = {
                                            signUpState = signUpState.copy(fullName = it.take(AuraValidators.MAX_FULL_NAME_LENGTH + 1))
                                            signUpFullNameTouched = true
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        fullNameError = if (signUpFullNameTouched || signUpSubmitted) signUpValidation.fullNameError else null,
                                        username = signUpState.username,
                                        onUsernameChange = { raw ->
                                            signUpState = signUpState.copy(
                                                username = raw.lowercase(Locale.ROOT).take(AuraValidators.MAX_USERNAME_LENGTH + 1),
                                            )
                                            signUpUsernameTouched = true
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        usernameError = if (signUpUsernameTouched || signUpSubmitted) signUpValidation.usernameError else null,
                                        email = signUpState.email,
                                        onEmailChange = {
                                            signUpState = signUpState.copy(email = it.trim())
                                            signUpEmailTouched = true
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        emailError = if (signUpEmailTouched || signUpSubmitted) signUpValidation.emailError else null,
                                        password = signUpState.password,
                                        onPasswordChange = {
                                            signUpState = signUpState.copy(password = it)
                                            signUpPasswordTouched = true
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        passwordError = if (signUpPasswordTouched || signUpSubmitted) signUpValidation.passwordError else null,
                                        confirmPassword = signUpState.confirmPassword,
                                        onConfirmPasswordChange = {
                                            signUpState = signUpState.copy(confirmPassword = it)
                                            signUpConfirmTouched = true
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        confirmPasswordError = if (signUpConfirmTouched || signUpSubmitted) signUpValidation.confirmPasswordError else null,
                                        canSubmit = signUpValidation.isValid,
                                        isLoading = isGoogleLoading,
                                        isCheckingSession = isCheckingSession,
                                        errorMessage = errorMessage,
                                        infoMessage = infoMessage,
                                        onCreateAccountClick = {
                                            focusManager.clearFocus()
                                            signUpSubmitted = true
                                            if (signUpValidation.isValid) {
                                                errorMessage = null
                                                val cleanHandle = signUpState.username.trim().lowercase(Locale.ROOT)
                                                infoMessage = "Email/Password registration is blocked in this AI Studio environment (Google Sign-In only). Tap Sign up with Google below to continue and reserve @$cleanHandle during onboarding."
                                            }
                                        },
                                        onGoogleSignIn = triggerGoogleSignIn,
                                        onBackToLogin = { switchMode(AuthMode.Login) },
                                    )
                                }

                                AuthMode.ForgotPassword -> {
                                    val resetEmailValidation = AuraValidators.validateGmail(resetEmail)
                                    ForgotPasswordSection(
                                        email = resetEmail,
                                        onEmailChange = {
                                            resetEmail = it.trim()
                                            resetEmailTouched = true
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        emailError = if (resetEmailTouched || resetSubmitted) resetEmailValidation.errorMessage else null,
                                        canSubmit = resetEmailValidation.isValid && !isGoogleLoading && !isCheckingSession,
                                        errorMessage = errorMessage,
                                        infoMessage = infoMessage,
                                        onSubmitReset = {
                                            focusManager.clearFocus()
                                            resetSubmitted = true
                                            if (resetEmailValidation.isValid) {
                                                errorMessage = null
                                                infoMessage = "Password reset emails are unavailable in this AI Studio environment because Firebase Email/Password auth is blocked here. No reset email was sent. For Google accounts, manage your password in Google Account settings."
                                            }
                                        },
                                        onBackToLogin = { switchMode(AuthMode.Login) },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Quiet security note
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = AuraGreen,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.auth_security_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = AuraTextTertiary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoginFormSection(
    identifier: String,
    onIdentifierChange: (String) -> Unit,
    emailError: String?,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordError: String?,
    canSubmit: Boolean,
    isLoading: Boolean,
    isCheckingSession: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onForgotPassword: () -> Unit,
    onLoginClick: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onGoToSignUp: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Welcome back",
            style = MaterialTheme.typography.headlineMedium,
            color = AuraWhite,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Sign in to continue to your world",
            style = MaterialTheme.typography.bodySmall,
            color = AuraTextSecondary,
        )

        Spacer(Modifier.height(18.dp))

        AuraGlassTextField(
            value = identifier,
            onValueChange = onIdentifierChange,
            placeholder = "Gmail Address (name@gmail.com)",
            leadingIcon = Icons.Rounded.Email,
            errorText = emailError,
            enabled = !isLoading && !isCheckingSession,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.testTag("login_identifier_input"),
        )
        Spacer(Modifier.height(12.dp))
        AuraGlassTextField(
            value = password,
            onValueChange = onPasswordChange,
            placeholder = "Password",
            leadingIcon = Icons.Rounded.Lock,
            isPassword = true,
            errorText = passwordError,
            enabled = !isLoading && !isCheckingSession,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            modifier = Modifier.testTag("login_password_input"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = onForgotPassword,
                enabled = !isLoading && !isCheckingSession,
                modifier = Modifier.testTag("forgot_password_link"),
            ) {
                Text(
                    text = "Forgot Password?",
                    style = MaterialTheme.typography.labelMedium,
                    color = AuraGreen,
                )
            }
        }

        AuthFeedbackBanners(errorMessage = errorMessage, infoMessage = infoMessage)

        Spacer(Modifier.height(6.dp))

        AuraAnimatedGradientButton(
            text = "Log In",
            isLoading = false,
            enabled = canSubmit && !isLoading && !isCheckingSession,
            onClick = onLoginClick,
            modifier = Modifier.testTag("login_submit_button"),
        )

        AuthOrDivider()

        GoogleAuthGlassButton(
            isLoading = isLoading || isCheckingSession,
            label = when {
                isCheckingSession -> "Restoring session..."
                isLoading -> "Signing in..."
                else -> stringResource(R.string.continue_with_google)
            },
            onClick = onGoogleSignIn,
        )

        Spacer(Modifier.height(14.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onGoToSignUp)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .testTag("switch_to_signup_button"),
        ) {
            Text(
                text = "New to AuraFlow? ",
                style = MaterialTheme.typography.bodySmall,
                color = AuraTextSecondary,
            )
            Text(
                text = "Sign Up",
                style = MaterialTheme.typography.labelLarge,
                color = AuraPink,
            )
        }
    }
}

@Composable
private fun SignUpFormSection(
    fullName: String,
    onFullNameChange: (String) -> Unit,
    fullNameError: String?,
    username: String,
    onUsernameChange: (String) -> Unit,
    usernameError: String?,
    email: String,
    onEmailChange: (String) -> Unit,
    emailError: String?,
    password: String,
    onPasswordChange: (String) -> Unit,
    passwordError: String?,
    confirmPassword: String,
    onConfirmPasswordChange: (String) -> Unit,
    confirmPasswordError: String?,
    canSubmit: Boolean,
    isLoading: Boolean,
    isCheckingSession: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onCreateAccountClick: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onBackToLogin: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Create your account",
            style = MaterialTheme.typography.headlineMedium,
            color = AuraWhite,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Join creators around the globe",
            style = MaterialTheme.typography.bodySmall,
            color = AuraTextSecondary,
        )

        Spacer(Modifier.height(16.dp))

        AuraGlassTextField(
            value = fullName,
            onValueChange = onFullNameChange,
            placeholder = "Full Name",
            leadingIcon = Icons.Rounded.Person,
            errorText = fullNameError,
            enabled = !isLoading && !isCheckingSession,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.testTag("signup_fullname_input"),
        )
        Spacer(Modifier.height(10.dp))
        AuraGlassTextField(
            value = username,
            onValueChange = onUsernameChange,
            placeholder = "Username (3–24 chars)",
            leadingIcon = Icons.Rounded.AlternateEmail,
            errorText = usernameError,
            enabled = !isLoading && !isCheckingSession,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier.testTag("signup_username_input"),
        )
        Spacer(Modifier.height(10.dp))
        AuraGlassTextField(
            value = email,
            onValueChange = onEmailChange,
            placeholder = "Gmail Address (name@gmail.com)",
            leadingIcon = Icons.Rounded.Email,
            errorText = emailError,
            enabled = !isLoading && !isCheckingSession,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.testTag("signup_email_input"),
        )
        Spacer(Modifier.height(10.dp))
        AuraGlassTextField(
            value = password,
            onValueChange = onPasswordChange,
            placeholder = "Password (8+ chars, A-z, 0-9)",
            leadingIcon = Icons.Rounded.Lock,
            isPassword = true,
            errorText = passwordError,
            enabled = !isLoading && !isCheckingSession,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
            modifier = Modifier.testTag("signup_password_input"),
        )
        Spacer(Modifier.height(10.dp))
        AuraGlassTextField(
            value = confirmPassword,
            onValueChange = onConfirmPasswordChange,
            placeholder = "Confirm Password",
            leadingIcon = Icons.Rounded.Lock,
            isPassword = true,
            errorText = confirmPasswordError,
            enabled = !isLoading && !isCheckingSession,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            modifier = Modifier.testTag("signup_confirm_password_input"),
        )

        Spacer(Modifier.height(10.dp))
        AuthFeedbackBanners(errorMessage = errorMessage, infoMessage = infoMessage)
        Spacer(Modifier.height(10.dp))

        AuraAnimatedGradientButton(
            text = "Create Account",
            isLoading = false,
            enabled = canSubmit && !isLoading && !isCheckingSession,
            onClick = onCreateAccountClick,
            modifier = Modifier.testTag("signup_submit_button"),
        )

        AuthOrDivider()

        GoogleAuthGlassButton(
            isLoading = isLoading || isCheckingSession,
            label = if (isLoading) "Creating account..." else "Sign up with Google",
            onClick = onGoogleSignIn,
        )

        Spacer(Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onBackToLogin)
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .testTag("switch_to_login_button"),
        ) {
            Text(
                text = "Already have an account? ",
                style = MaterialTheme.typography.bodySmall,
                color = AuraTextSecondary,
            )
            Text(
                text = "Log In",
                style = MaterialTheme.typography.labelLarge,
                color = AuraGreen,
            )
        }
    }
}

@Composable
private fun ForgotPasswordSection(
    email: String,
    onEmailChange: (String) -> Unit,
    emailError: String?,
    canSubmit: Boolean,
    errorMessage: String?,
    infoMessage: String?,
    onSubmitReset: () -> Unit,
    onBackToLogin: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBackToLogin,
                modifier = Modifier.testTag("forgot_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back to Login",
                    tint = AuraWhite,
                )
            }
            Text(
                text = "Reset Password",
                style = MaterialTheme.typography.headlineSmall,
                color = AuraWhite,
            )
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Enter your Gmail address and we'll guide you on recovering access.",
            style = MaterialTheme.typography.bodySmall,
            color = AuraTextSecondary,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(18.dp))

        AuraGlassTextField(
            value = email,
            onValueChange = onEmailChange,
            placeholder = "Gmail Address (name@gmail.com)",
            leadingIcon = Icons.Rounded.Email,
            errorText = emailError,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
            modifier = Modifier.testTag("forgot_email_input"),
        )

        Spacer(Modifier.height(12.dp))
        AuthFeedbackBanners(errorMessage = errorMessage, infoMessage = infoMessage)
        Spacer(Modifier.height(12.dp))

        AuraAnimatedGradientButton(
            text = "Send Reset Link",
            isLoading = false,
            enabled = canSubmit,
            onClick = onSubmitReset,
            modifier = Modifier.testTag("forgot_submit_button"),
        )

        Spacer(Modifier.height(10.dp))
        TextButton(onClick = onBackToLogin) {
            Text(
                text = "Back to Log In",
                style = MaterialTheme.typography.labelLarge,
                color = AuraGreen,
            )
        }
    }
}

@Composable
private fun AuthOrDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 0.8.dp,
            color = AuraOutline.copy(alpha = 0.85f),
        )
        Text(
            text = "OR",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
            color = AuraTextTertiary,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 0.8.dp,
            color = AuraOutline.copy(alpha = 0.85f),
        )
    }
}

@Composable
private fun GoogleAuthGlassButton(
    isLoading: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AuraSurface.copy(alpha = 0.78f),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                listOf(AuraGreen.copy(alpha = 0.58f), Color.White.copy(alpha = 0.25f), AuraPink.copy(alpha = 0.42f))
            ),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = !isLoading, onClick = onClick)
            .testTag("google_sign_in_button"),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = AuraGreen,
                    strokeWidth = 2.dp,
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                color = AuraWhite,
            )
        }
    }
}

@Composable
private fun AuthFeedbackBanners(
    errorMessage: String?,
    infoMessage: String?,
) {
    errorMessage?.let { msg ->
        Surface(
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.90f),
            border = BorderStroke(0.8.dp, AuraError.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = AuraError,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = msg,
                    color = AuraWhite,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
    infoMessage?.let { msg ->
        Surface(
            color = AuraBlack.copy(alpha = 0.65f),
            border = BorderStroke(0.8.dp, AuraGreen.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = AuraGreen,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(17.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = msg,
                    color = AuraWhite.copy(alpha = 0.92f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
