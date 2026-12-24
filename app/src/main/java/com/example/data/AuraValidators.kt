package com.example.data

import java.util.Locale

data class ValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null,
) {
    companion object {
        val VALID = ValidationResult(isValid = true, errorMessage = null)
        fun error(message: String) = ValidationResult(isValid = false, errorMessage = message)
    }
}

data class SignUpValidationErrors(
    val fullNameError: String? = null,
    val usernameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
) {
    val isValid: Boolean
        get() = fullNameError == null &&
            usernameError == null &&
            emailError == null &&
            passwordError == null &&
            confirmPasswordError == null
}

data class LoginValidationErrors(
    val emailError: String? = null,
    val passwordError: String? = null,
) {
    val isValid: Boolean
        get() = emailError == null && passwordError == null
}

object AuraValidators {
    const val MIN_FULL_NAME_LENGTH = 2
    const val MAX_FULL_NAME_LENGTH = 50
    const val MIN_USERNAME_LENGTH = 3
    const val MAX_USERNAME_LENGTH = 24
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_BIO_LENGTH = 180
    const val MAX_CAPTION_LENGTH = 500
    const val MAX_COMMENT_LENGTH = 300
    const val MAX_MESSAGE_LENGTH = 600
    const val MAX_SEARCH_LENGTH = 60
    const val MAX_HASHTAGS = 15
    const val MAX_HASHTAG_LENGTH = 30
    const val MAX_CONTACT_INFO_LENGTH = 100
    const val MIN_REPORT_REASON_LENGTH = 3
    const val MAX_REPORT_REASON_LENGTH = 200
    const val MAX_DOB_LENGTH = 20

    private val USERNAME_REGEX = Regex("^[a-z0-9_.]+$")
    private val GMAIL_LOCAL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+$")
    private val GENERAL_EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")
    private val DOB_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")
    private val UPPERCASE_REGEX = Regex("[A-Z]")
    private val LOWERCASE_REGEX = Regex("[a-z]")
    private val DIGIT_REGEX = Regex("[0-9]")

    fun validateFullName(raw: String, minLength: Int = MIN_FULL_NAME_LENGTH): ValidationResult {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult.error("Full name is required.")
            trimmed.length < minLength -> ValidationResult.error("Full name must be at least $minLength characters.")
            trimmed.length > MAX_FULL_NAME_LENGTH -> ValidationResult.error("Full name must be $MAX_FULL_NAME_LENGTH characters or fewer.")
            else -> ValidationResult.VALID
        }
    }

    fun validateDisplayName(raw: String): ValidationResult =
        validateFullName(raw, minLength = 1).let { res ->
            if (!res.isValid && raw.trim().isEmpty()) {
                ValidationResult.error("Display name is required.")
            } else if (!res.isValid && raw.trim().length > MAX_FULL_NAME_LENGTH) {
                ValidationResult.error("Display name must be $MAX_FULL_NAME_LENGTH characters or fewer.")
            } else {
                res
            }
        }

    fun validateUsername(raw: String): ValidationResult {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult.error("Username is required.")
            trimmed.any { it.isWhitespace() } -> ValidationResult.error("Username cannot contain spaces.")
            !USERNAME_REGEX.matches(trimmed.lowercase(Locale.ROOT)) ->
                ValidationResult.error("Use only letters, numbers, underscores (_), or dots (.).")
            trimmed.length < MIN_USERNAME_LENGTH ->
                ValidationResult.error("Username must be at least $MIN_USERNAME_LENGTH characters.")
            trimmed.length > MAX_USERNAME_LENGTH ->
                ValidationResult.error("Username must be $MAX_USERNAME_LENGTH characters or fewer.")
            else -> ValidationResult.VALID
        }
    }

    fun checkUsernameAvailability(raw: String, isAvailable: Boolean): ValidationResult {
        val formatCheck = validateUsername(raw)
        if (!formatCheck.isValid) return formatCheck
        val clean = raw.trim().lowercase(Locale.ROOT)
        return if (isAvailable) {
            ValidationResult.VALID
        } else {
            ValidationResult.error("@$clean is already taken. Try another.")
        }
    }

    fun validateGmail(raw: String): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult.error("Email address is required.")
        }
        if (trimmed.any { it.isWhitespace() }) {
            return ValidationResult.error("Email address cannot contain spaces.")
        }
        val atIndex = trimmed.indexOf('@')
        if (atIndex <= 0 || trimmed.indexOf('@', atIndex + 1) != -1) {
            return ValidationResult.error("Enter a valid Gmail address (e.g. name@gmail.com).")
        }
        val localPart = trimmed.substring(0, atIndex)
        val domain = trimmed.substring(atIndex + 1).lowercase(Locale.ROOT)
        if (domain != "gmail.com") {
            return ValidationResult.error("Please enter a valid Gmail address ending in @gmail.com.")
        }
        if (localPart.startsWith('.') || localPart.endsWith('.') || localPart.contains("..")) {
            return ValidationResult.error("Enter a valid Gmail address (e.g. name@gmail.com).")
        }
        if (!GMAIL_LOCAL_REGEX.matches(localPart)) {
            return ValidationResult.error("Enter a valid Gmail address (e.g. name@gmail.com).")
        }
        return ValidationResult.VALID
    }

    fun validatePassword(raw: String): ValidationResult = when {
        raw.isEmpty() -> ValidationResult.error("Password is required.")
        raw.length < MIN_PASSWORD_LENGTH ->
            ValidationResult.error("Password must be at least $MIN_PASSWORD_LENGTH characters.")
        !UPPERCASE_REGEX.containsMatchIn(raw) ->
            ValidationResult.error("Password must include at least one uppercase letter.")
        !LOWERCASE_REGEX.containsMatchIn(raw) ->
            ValidationResult.error("Password must include at least one lowercase letter.")
        !DIGIT_REGEX.containsMatchIn(raw) ->
            ValidationResult.error("Password must include at least one number.")
        else -> ValidationResult.VALID
    }

    fun validateConfirmPassword(password: String, confirmPassword: String): ValidationResult = when {
        confirmPassword.isEmpty() -> ValidationResult.error("Please confirm your password.")
        password != confirmPassword -> ValidationResult.error("Passwords do not match.")
        else -> ValidationResult.VALID
    }

    fun validateSignUpForm(
        fullName: String,
        username: String,
        email: String,
        password: String,
        confirmPassword: String,
    ): SignUpValidationErrors = SignUpValidationErrors(
        fullNameError = validateFullName(fullName).errorMessage,
        usernameError = validateUsername(username).errorMessage,
        emailError = validateGmail(email).errorMessage,
        passwordError = validatePassword(password).errorMessage,
        confirmPasswordError = validateConfirmPassword(password, confirmPassword).errorMessage,
    )

    fun validateLoginForm(email: String, password: String): LoginValidationErrors = LoginValidationErrors(
        emailError = validateGmail(email).errorMessage,
        passwordError = if (password.isEmpty()) "Password is required." else null,
    )

    fun validateBio(raw: String): ValidationResult = when {
        raw.length > MAX_BIO_LENGTH -> ValidationResult.error("Bio must be $MAX_BIO_LENGTH characters or fewer.")
        else -> ValidationResult.VALID
    }

    fun validateDateOfBirth(raw: String, maxYear: Int = 2026): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ValidationResult.VALID
        if (trimmed.length > MAX_DOB_LENGTH) {
            return ValidationResult.error("Date of birth must be $MAX_DOB_LENGTH characters or fewer.")
        }
        val match = DOB_REGEX.matchEntire(trimmed)
            ?: return ValidationResult.error("Use YYYY-MM-DD format (e.g. 1998-05-14).")
        val year = match.groupValues[1].toIntOrNull() ?: return ValidationResult.error("Enter a valid year.")
        val month = match.groupValues[2].toIntOrNull() ?: return ValidationResult.error("Enter a valid month.")
        val day = match.groupValues[3].toIntOrNull() ?: return ValidationResult.error("Enter a valid day.")
        if (year !in 1900..maxYear) {
            return ValidationResult.error("Enter a valid birth year (1900–$maxYear).")
        }
        if (month !in 1..12) {
            return ValidationResult.error("Month must be between 01 and 12.")
        }
        val maxDay = when (month) {
            2 -> if ((year % 4 == 0 && year % 100 != 0) || year % 400 == 0) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        if (day !in 1..maxDay) {
            return ValidationResult.error("Enter a valid calendar day for that month.")
        }
        return ValidationResult.VALID
    }

    fun validateCaption(raw: String): ValidationResult = when {
        raw.length > MAX_CAPTION_LENGTH -> ValidationResult.error("Caption must be $MAX_CAPTION_LENGTH characters or fewer.")
        else -> ValidationResult.VALID
    }

    fun validateExtraHashtags(raw: String): ValidationResult {
        if (raw.isBlank()) return ValidationResult.VALID
        val tokens = raw.split(Regex("[,\\s]+"))
            .map { it.trim().removePrefix("#") }
            .filter { it.isNotEmpty() }
        if (tokens.any { it.length > MAX_HASHTAG_LENGTH }) {
            return ValidationResult.error("Each hashtag must be $MAX_HASHTAG_LENGTH characters or fewer.")
        }
        if (tokens.distinctBy { it.lowercase(Locale.ROOT) }.size > MAX_HASHTAGS) {
            return ValidationResult.error("Use up to $MAX_HASHTAGS hashtags per post.")
        }
        return ValidationResult.VALID
    }

    fun validateComment(raw: String): ValidationResult {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult.error("Comment cannot be empty.")
            raw.length > MAX_COMMENT_LENGTH -> ValidationResult.error("Comment must be $MAX_COMMENT_LENGTH characters or fewer.")
            else -> ValidationResult.VALID
        }
    }

    fun validateMessage(raw: String): ValidationResult {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult.error("Message cannot be empty.")
            raw.length > MAX_MESSAGE_LENGTH -> ValidationResult.error("Message must be $MAX_MESSAGE_LENGTH characters or fewer.")
            else -> ValidationResult.VALID
        }
    }

    fun validateSearchQuery(raw: String): ValidationResult = when {
        raw.length > MAX_SEARCH_LENGTH -> ValidationResult.error("Search query must be $MAX_SEARCH_LENGTH characters or fewer.")
        else -> ValidationResult.VALID
    }

    fun validateContactInfo(raw: String): ValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ValidationResult.VALID
        if (trimmed.length > MAX_CONTACT_INFO_LENGTH) {
            return ValidationResult.error("Contact info must be $MAX_CONTACT_INFO_LENGTH characters or fewer.")
        }
        val isHttpsUrl = trimmed.startsWith("https://", ignoreCase = true) && trimmed.length > 10 && !trimmed.contains(' ')
        val isEmail = GENERAL_EMAIL_REGEX.matches(trimmed)
        return if (isHttpsUrl || isEmail) {
            ValidationResult.VALID
        } else {
            ValidationResult.error("Enter a valid email address or https:// link.")
        }
    }

    fun validateReportReason(raw: String): ValidationResult {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> ValidationResult.error("Please describe the issue.")
            trimmed.length < MIN_REPORT_REASON_LENGTH ->
                ValidationResult.error("Please enter at least $MIN_REPORT_REASON_LENGTH characters.")
            trimmed.length > MAX_REPORT_REASON_LENGTH ->
                ValidationResult.error("Description must be $MAX_REPORT_REASON_LENGTH characters or fewer.")
            else -> ValidationResult.VALID
        }
    }
}
