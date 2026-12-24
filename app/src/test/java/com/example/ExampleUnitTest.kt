package com.example

import com.example.auth.AuthMode
import com.example.auth.SignUpFormState
import com.example.auth.applyAuthModeChange
import com.example.data.AuraLocalPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun formatDeviceLabel_combinesManufacturerAndModel() {
        assertEquals("Samsung SM-S928B", AuraLocalPrefs.formatDeviceLabel("samsung", "SM-S928B"))
    }

    @Test
    fun formatDeviceLabel_avoidsDuplicateManufacturerPrefixAndTrims() {
        assertEquals("Google Pixel 9 Pro", AuraLocalPrefs.formatDeviceLabel("  google ", "  Google Pixel 9 Pro  "))
    }

    @Test
    fun formatDeviceLabel_returnsFallbackWhenBlank() {
        assertEquals("Android Device", AuraLocalPrefs.formatDeviceLabel("   ", ""))
        assertEquals("Android Device", AuraLocalPrefs.formatDeviceLabel(null, null))
    }

    @Test
    fun formatDeviceLabel_handlesMissingPart() {
        assertEquals("Pixel 8", AuraLocalPrefs.formatDeviceLabel("", "Pixel 8"))
        assertEquals("Oneplus", AuraLocalPrefs.formatDeviceLabel("oneplus", "   "))
    }

    @Test
    fun formatDeviceLabel_truncatesModelOver80Chars() {
        val longModel = "Google " + "X".repeat(120)
        val result = AuraLocalPrefs.formatDeviceLabel("google", longModel)
        assertEquals(80, result.length)
    }

    @Test
    fun leavingSignUpToLogin_clearsAllSignUpFields() {
        val filled = SignUpFormState(
            fullName = "Alice Rivera",
            username = "alice_r",
            email = "alice@example.com",
            password = "secretPassword1",
            confirmPassword = "secretPassword1",
        )
        val afterSwitch = applyAuthModeChange(AuthMode.SignUp, AuthMode.Login, filled)
        assertEquals(SignUpFormState(), afterSwitch)
        val afterReturn = applyAuthModeChange(AuthMode.Login, AuthMode.SignUp, afterSwitch)
        assertEquals(SignUpFormState(), afterReturn)
    }

    @Test
    fun leavingSignUpToForgotPassword_clearsAllSignUpFields() {
        val filled = SignUpFormState(
            fullName = "Bob Kim",
            username = "bob_k",
            email = "bob@example.com",
            password = "password123",
            confirmPassword = "password123",
        )
        assertEquals(SignUpFormState(), applyAuthModeChange(AuthMode.SignUp, AuthMode.ForgotPassword, filled))
    }

    @Test
    fun stayingOnSignUp_preservesAllSignUpFields() {
        val filled = SignUpFormState(
            fullName = "Alice Rivera",
            username = "alice_r",
            email = "alice@example.com",
            password = "secretPassword1",
            confirmPassword = "secretPassword1",
        )
        assertEquals(filled, applyAuthModeChange(AuthMode.SignUp, AuthMode.SignUp, filled))
    }
}

