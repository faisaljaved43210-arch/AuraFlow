package com.example

import com.example.auth.mapGoogleSignInError
import com.example.data.AuraValidators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuraValidatorsTest {

    // --- Empty fields ---

    @Test
    fun signUpForm_rejectsAllEmptyFields() {
        val errors = AuraValidators.validateSignUpForm(
            fullName = "",
            username = "",
            email = "",
            password = "",
            confirmPassword = "",
        )
        assertFalse(errors.isValid)
        assertNotNull(errors.fullNameError)
        assertNotNull(errors.usernameError)
        assertNotNull(errors.emailError)
        assertNotNull(errors.passwordError)
        assertNotNull(errors.confirmPasswordError)
    }

    @Test
    fun fullName_rejectsBlankSpacesAndTooShortOrLong() {
        assertFalse(AuraValidators.validateFullName("   ").isValid)
        assertFalse(AuraValidators.validateFullName("A").isValid)
        assertFalse(AuraValidators.validateFullName("A".repeat(51)).isValid)
        assertTrue(AuraValidators.validateFullName("Alice Rivera").isValid)
    }

    @Test
    fun loginForm_rejectsEmptyEmailAndPassword() {
        val errors = AuraValidators.validateLoginForm("", "")
        assertFalse(errors.isValid)
        assertNotNull(errors.emailError)
        assertEquals("Password is required.", errors.passwordError)
    }

    // --- Gmail validation ---

    @Test
    fun gmail_rejectsInvalidFormatsAndNonGmailDomains() {
        assertFalse(AuraValidators.validateGmail("").isValid)
        assertFalse(AuraValidators.validateGmail("   ").isValid)
        assertFalse(AuraValidators.validateGmail("notanemail").isValid)
        assertFalse(AuraValidators.validateGmail("alice@yahoo.com").isValid)
        assertFalse(AuraValidators.validateGmail("alice@outlook.com").isValid)
        assertFalse(AuraValidators.validateGmail("alice@gmail.co").isValid)
        assertFalse(AuraValidators.validateGmail("alice gmail@gmail.com").isValid)
        assertFalse(AuraValidators.validateGmail(".alice@gmail.com").isValid)
        assertFalse(AuraValidators.validateGmail("alice.@gmail.com").isValid)
        assertFalse(AuraValidators.validateGmail("alice..smith@gmail.com").isValid)
        assertFalse(AuraValidators.validateGmail("a@b@gmail.com").isValid)
    }

    @Test
    fun gmail_acceptsValidGmailAddresses() {
        assertTrue(AuraValidators.validateGmail("alice@gmail.com").isValid)
        assertTrue(AuraValidators.validateGmail("alice.rivera+dev@gmail.com").isValid)
        assertTrue(AuraValidators.validateGmail("  Alice@GMAIL.COM  ").isValid)
    }

    // --- Password & confirm password ---

    @Test
    fun password_rejectsWeakPasswords() {
        assertFalse(AuraValidators.validatePassword("").isValid)
        assertFalse(AuraValidators.validatePassword("Ab1!").isValid)           // too short (< 8)
        assertFalse(AuraValidators.validatePassword("alllower1").isValid)      // missing uppercase
        assertFalse(AuraValidators.validatePassword("ALLUPPER1").isValid)      // missing lowercase
        assertFalse(AuraValidators.validatePassword("NoDigitsHere").isValid)   // missing number
    }

    @Test
    fun password_acceptsStrongPassword() {
        assertTrue(AuraValidators.validatePassword("AuraFlow1").isValid)
        assertTrue(AuraValidators.validatePassword("Str0ng#Pass99").isValid)
    }

    @Test
    fun confirmPassword_detectsMismatchAndAcceptsExactMatch() {
        assertFalse(AuraValidators.validateConfirmPassword("AuraFlow1", "").isValid)
        val mismatch = AuraValidators.validateConfirmPassword("AuraFlow1", "AuraFlow2")
        assertFalse(mismatch.isValid)
        assertEquals("Passwords do not match.", mismatch.errorMessage)
        assertTrue(AuraValidators.validateConfirmPassword("AuraFlow1", "AuraFlow1").isValid)
    }

    // --- Username & duplicate handling ---

    @Test
    fun username_rejectsInvalidCharactersSpacesAndLengths() {
        assertFalse(AuraValidators.validateUsername("").isValid)
        assertFalse(AuraValidators.validateUsername("ab").isValid)
        assertFalse(AuraValidators.validateUsername("a".repeat(25)).isValid)
        assertFalse(AuraValidators.validateUsername("bad name").isValid)
        assertFalse(AuraValidators.validateUsername("bad-name!").isValid)
        assertFalse(AuraValidators.validateUsername("@alice").isValid)
    }

    @Test
    fun username_acceptsValidHandles() {
        assertTrue(AuraValidators.validateUsername("ali").isValid)
        assertTrue(AuraValidators.validateUsername("alice_rivera.99").isValid)
        assertTrue(AuraValidators.validateUsername("a".repeat(24)).isValid)
    }

    @Test
    fun usernameAvailability_handlesAvailableAndDuplicateUsernames() {
        val available = AuraValidators.checkUsernameAvailability("alice_r", isAvailable = true)
        assertTrue(available.isValid)
        assertNull(available.errorMessage)

        val taken = AuraValidators.checkUsernameAvailability("Alice_R", isAvailable = false)
        assertFalse(taken.isValid)
        assertEquals("@alice_r is already taken. Try another.", taken.errorMessage)

        val badFormat = AuraValidators.checkUsernameAvailability("a!", isAvailable = true)
        assertFalse(badFormat.isValid)
    }

    // --- Valid full form submissions ---

    @Test
    fun signUpForm_acceptsValidSubmission() {
        val errors = AuraValidators.validateSignUpForm(
            fullName = "Alice Rivera",
            username = "alice_r.24",
            email = "alice.rivera@gmail.com",
            password = "AuraFlow2026",
            confirmPassword = "AuraFlow2026",
        )
        assertTrue(errors.isValid)
        assertNull(errors.fullNameError)
        assertNull(errors.usernameError)
        assertNull(errors.emailError)
        assertNull(errors.passwordError)
        assertNull(errors.confirmPasswordError)
    }

    @Test
    fun loginForm_acceptsValidGmailAndPassword() {
        val errors = AuraValidators.validateLoginForm("alice@gmail.com", "anyNonEmptyPass")
        assertTrue(errors.isValid)
    }

    // --- Other app form validators ---

    @Test
    fun otherForms_enforceRequiredFieldsAndLimits() {
        assertTrue(AuraValidators.validateDateOfBirth("").isValid)
        assertTrue(AuraValidators.validateDateOfBirth("1998-05-14").isValid)
        assertTrue(AuraValidators.validateDateOfBirth("2000-02-29").isValid)
        assertFalse(AuraValidators.validateDateOfBirth("2001-02-29").isValid)
        assertFalse(AuraValidators.validateDateOfBirth("14-05-1998").isValid)

        assertTrue(AuraValidators.validateBio("Creator & photographer").isValid)
        assertFalse(AuraValidators.validateBio("x".repeat(181)).isValid)

        assertTrue(AuraValidators.validateCaption("Sunset #aura").isValid)
        assertFalse(AuraValidators.validateCaption("x".repeat(501)).isValid)

        assertTrue(AuraValidators.validateExtraHashtags("neon, aura, reels").isValid)
        assertFalse(AuraValidators.validateExtraHashtags("a".repeat(31)).isValid)
        assertFalse(AuraValidators.validateExtraHashtags((1..16).joinToString(",") { "tag$it" }).isValid)

        assertFalse(AuraValidators.validateComment("   ").isValid)
        assertTrue(AuraValidators.validateComment("Great shot!").isValid)
        assertFalse(AuraValidators.validateComment("x".repeat(301)).isValid)

        assertFalse(AuraValidators.validateMessage("   ").isValid)
        assertTrue(AuraValidators.validateMessage("Hey!").isValid)
        assertFalse(AuraValidators.validateMessage("x".repeat(601)).isValid)

        assertTrue(AuraValidators.validateSearchQuery("auraflow").isValid)
        assertFalse(AuraValidators.validateSearchQuery("x".repeat(61)).isValid)

        assertTrue(AuraValidators.validateContactInfo("").isValid)
        assertTrue(AuraValidators.validateContactInfo("hello@studio.com").isValid)
        assertTrue(AuraValidators.validateContactInfo("https://auraflow.app").isValid)
        assertFalse(AuraValidators.validateContactInfo("http://insecure.example").isValid)
        assertFalse(AuraValidators.validateContactInfo("not-a-contact").isValid)

        assertFalse(AuraValidators.validateReportReason("  ").isValid)
        assertFalse(AuraValidators.validateReportReason("hi").isValid)
        assertTrue(AuraValidators.validateReportReason("Video failed to upload").isValid)
        assertFalse(AuraValidators.validateReportReason("x".repeat(201)).isValid)
    }

    // --- Google Sign-In error mapping ---

    @Test
    fun mapGoogleSignInError_mapsNetworkAndGenericErrors() {
        assertEquals(
            "Network unavailable. Check your internet connection and try again.",
            mapGoogleSignInError(RuntimeException("Network error occurred")),
        )
        assertEquals(
            "Google Sign-In could not be completed. Please try again.",
            mapGoogleSignInError(RuntimeException("Unexpected failure")),
        )
    }
}
