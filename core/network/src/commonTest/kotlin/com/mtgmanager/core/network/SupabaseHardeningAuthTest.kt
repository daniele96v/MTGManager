package com.mtgmanager.core.network

import com.mtgmanager.core.network.supabase.SupabaseInviteSignUpRequest
import com.mtgmanager.core.network.supabase.SupabaseInviteSignUpResponseDto
import com.mtgmanager.core.network.supabase.SupabaseRecoverRequest
import com.mtgmanager.core.network.supabase.SupabaseUpdatePasswordRequest
import com.mtgmanager.core.network.supabase.SupabaseVerifyOtpRequest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SupabaseHardeningAuthTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun inviteSignUpRequestAndResponseRoundTrip() {
        val req = SupabaseInviteSignUpRequest(
            email = "player@example.com",
            password = "StrongPassword123",
            inviteCode = "POD-AMICI-2026",
        )
        val encoded = json.encodeToString(req)
        assertTrue(encoded.contains("\"inviteCode\":\"POD-AMICI-2026\""))

        val rawResponse = """
            {
              "ok": true,
              "userId": "00000000-0000-0000-0000-000000000001",
              "email": "player@example.com",
              "emailConfirmationRequired": false,
              "message": "Account creato con successo!"
            }
        """.trimIndent()
        val parsed = json.decodeFromString<SupabaseInviteSignUpResponseDto>(rawResponse)
        assertTrue(parsed.ok)
        assertEquals("player@example.com", parsed.email)
        assertFalse(parsed.emailConfirmationRequired)
    }

    @Test
    fun recoverAndPasswordUpdateRequestsSerializeProperly() {
        val recover = json.encodeToString(SupabaseRecoverRequest("player@example.com"))
        assertEquals("""{"email":"player@example.com"}""", recover)

        val updatePwd = json.encodeToString(SupabaseUpdatePasswordRequest("NewSecurePass99"))
        assertEquals("""{"password":"NewSecurePass99"}""", updatePwd)

        val verifyOtp = json.encodeToString(SupabaseVerifyOtpRequest("player@example.com", "123456"))
        assertEquals("""{"email":"player@example.com","token":"123456","type":"recovery"}""", verifyOtp)
    }
}
