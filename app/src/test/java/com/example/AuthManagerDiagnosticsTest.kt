package com.example

import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.core.EXPECTED_DEBUG_SHA1
import com.example.core.buildAuthDiagnosticSuffix
import com.example.core.formatFingerprintHex
import com.example.core.isPlainUserDismiss
import com.example.core.isWebContextCancelled
import com.example.core.shouldJumpStraightToWebOAuth
import com.example.core.toArabicAuthError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthManagerDiagnosticsTest {

    @Test
    fun formatFingerprintHex_formatsUppercaseColonSeparated() {
        val bytes = byteArrayOf(0xA9.toByte(), 0x64, 0x00, 0x0F, 0xFE.toByte())
        assertEquals("A9:64:00:0F:FE", formatFingerprintHex(bytes))
    }

    @Test
    fun shouldJumpStraightToWebOAuth_matchesNoCredentialAndShaErrors() {
        assertTrue(shouldJumpStraightToWebOAuth(NoCredentialException("No credentials available")))
        assertTrue(
            shouldJumpStraightToWebOAuth(
                IllegalStateException("28444 DEVELOPER_ERROR")
            )
        )
        assertTrue(
            shouldJumpStraightToWebOAuth(
                IllegalStateException("reauth failed for account")
            )
        )
        assertFalse(
            shouldJumpStraightToWebOAuth(
                IllegalStateException("transient glitch")
            )
        )
    }

    @Test
    fun isPlainUserDismiss_distinguishesBackPressFromSystemErrors() {
        assertTrue(isPlainUserDismiss(GetCredentialCancellationException("activity is cancelled by the user")))
        assertFalse(isPlainUserDismiss(GetCredentialCancellationException("reauth error 16: failed")))
        assertFalse(isPlainUserDismiss(GetCredentialCancellationException("DEVELOPER_ERROR 28444")))
    }

    @Test
    fun isWebContextCancelled_detectsCustomTabDismissal() {
        assertTrue(isWebContextCancelled(IllegalStateException("The web operation was canceled by the user.")))
        assertFalse(isWebContextCancelled(IllegalStateException("Network request failed")))
    }

    @Test
    fun toArabicAuthError_noCredentialNeverClaimsDeviceHasNoAccounts() {
        val msg = toArabicAuthError(
            detail = "android.credentials.GetCredentialException.TYPE_NO_CREDENTIAL: No credentials available",
            packageName = "com.aistudio.alqimma.qzmpkr",
            signingSha1 = EXPECTED_DEBUG_SHA1,
        )
        assertFalse("Should not falsely claim no Google account exists on device", msg.contains("لا يوجد حساب Google"))
        assertTrue(msg.contains("الدخول عبر متصفح Google"))
        assertTrue(msg.contains(EXPECTED_DEBUG_SHA1))
        assertTrue(msg.contains("مطابقة"))
    }

    @Test
    fun toArabicAuthError_detectsSha1MismatchExplicitly() {
        val wrongSha = "11:22:33:44:55:66:77:88:99:AA:BB:CC:DD:EE:FF:00:11:22:33:44"
        val msg = toArabicAuthError(
            detail = "TYPE_NO_CREDENTIAL: No credentials available",
            packageName = "com.aistudio.alqimma.qzmpkr",
            signingSha1 = wrongSha,
        )
        assertTrue(msg.contains("مختلفة"))
        assertTrue(msg.contains(wrongSha))
    }

    @Test
    fun buildAuthDiagnosticSuffix_includesPackageAndMatchStatus() {
        val matching = buildAuthDiagnosticSuffix("com.aistudio.alqimma.qzmpkr", EXPECTED_DEBUG_SHA1)
        assertTrue(matching.contains("com.aistudio.alqimma.qzmpkr"))
        assertTrue(matching.contains("مطابقة"))

        val mismatched = buildAuthDiagnosticSuffix("com.aistudio.alqimma.qzmpkr", "AA:BB:CC")
        assertTrue(mismatched.contains("مختلفة"))
    }
}
