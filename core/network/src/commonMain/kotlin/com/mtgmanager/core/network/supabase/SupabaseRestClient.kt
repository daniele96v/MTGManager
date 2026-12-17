package com.mtgmanager.core.network.supabase

import com.mtgmanager.core.model.AuthSession
import com.mtgmanager.core.model.SupabaseConfig
import com.mtgmanager.core.model.currentEpochMillis
import com.mtgmanager.core.model.tr
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

sealed interface SupabaseSignUpOutcome {
    data class SignedIn(val session: AuthSession) : SupabaseSignUpOutcome
    data class ConfirmationEmailRequired(val email: String) : SupabaseSignUpOutcome
}

class SupabaseHttpException(
    val statusCode: Int,
    override val message: String,
) : Exception(message)

/**
 * Lightweight Ktor-based Supabase GoTrue Auth + PostgREST client.
 * Works seamlessly with both `sb_publishable_*` keys and legacy `anon` JWT keys.
 */
class SupabaseRestClient(
    private val httpClient: HttpClient,
) {
    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = true
    }

    suspend fun signUp(
        config: SupabaseConfig,
        email: String,
        password: String,
        inviteCode: String? = null,
    ): SupabaseSignUpOutcome {
        val cleanedInvite = inviteCode?.trim().orEmpty()
        if (cleanedInvite.isNotEmpty()) {
            return signUpWithInvite(config, email, password, cleanedInvite)
        }

        val response = httpClient.post("${config.normalizedUrl}/auth/v1/signup") {
            header("apikey", config.publishableKey.trim())
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(SupabaseAuthRequest(email.trim(), password)))
        }
        val body = response.bodyAsText()
        ensureSuccess(response, body)

        val dto = json.decodeFromString<SupabaseAuthResponseDto>(body)
        val session = dto.toAuthSession(fallbackEmail = email.trim())
        return if (session != null) {
            SupabaseSignUpOutcome.SignedIn(session)
        } else {
            SupabaseSignUpOutcome.ConfirmationEmailRequired(email.trim())
        }
    }

    /**
     * Invite-only registration via the `register-with-invite` Edge Function.
     * Works even when public signups are disabled in Supabase Auth.
     */
    suspend fun signUpWithInvite(
        config: SupabaseConfig,
        email: String,
        password: String,
        inviteCode: String,
    ): SupabaseSignUpOutcome {
        val cleanEmail = email.trim()
        val response = httpClient.post("${config.normalizedUrl}/functions/v1/register-with-invite") {
            header("apikey", config.publishableKey.trim())
            contentType(ContentType.Application.Json)
            setBody(
                json.encodeToString(
                    SupabaseInviteSignUpRequest(
                        email = cleanEmail,
                        password = password,
                        inviteCode = inviteCode.trim().uppercase(),
                    ),
                ),
            )
        }
        val body = response.bodyAsText()
        ensureSuccess(response, body)

        val dto = runCatching {
            json.decodeFromString<SupabaseInviteSignUpResponseDto>(body)
        }.getOrNull()

        return if (dto?.emailConfirmationRequired == true) {
            SupabaseSignUpOutcome.ConfirmationEmailRequired(dto.email ?: cleanEmail)
        } else {
            val session = signIn(config, cleanEmail, password)
            SupabaseSignUpOutcome.SignedIn(session)
        }
    }

    suspend fun requestPasswordReset(
        config: SupabaseConfig,
        email: String,
    ) {
        val response = httpClient.post("${config.normalizedUrl}/auth/v1/recover") {
            header("apikey", config.publishableKey.trim())
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(SupabaseRecoverRequest(email.trim())))
        }
        val body = response.bodyAsText()
        ensureSuccess(response, body)
    }

    /**
     * Verifies an email recovery OTP code (`{{ .Token }}` from the Reset Password email template)
     * and returns an authenticated [AuthSession] so the user can set a new password right inside the app.
     */
    suspend fun verifyRecoveryOtp(
        config: SupabaseConfig,
        email: String,
        otpToken: String,
    ): AuthSession {
        val cleanEmail = email.trim()
        val response = httpClient.post("${config.normalizedUrl}/auth/v1/verify") {
            header("apikey", config.publishableKey.trim())
            contentType(ContentType.Application.Json)
            setBody(
                json.encodeToString(
                    SupabaseVerifyOtpRequest(
                        email = cleanEmail,
                        token = otpToken.trim(),
                        type = "recovery",
                    ),
                ),
            )
        }
        val body = response.bodyAsText()
        ensureSuccess(response, body)

        val dto = json.decodeFromString<SupabaseAuthResponseDto>(body)
        return dto.toAuthSession(fallbackEmail = cleanEmail)
            ?: throw SupabaseHttpException(400, "Codice di ripristino non valido o scaduto.")
    }

    suspend fun updatePassword(
        config: SupabaseConfig,
        accessToken: String,
        newPassword: String,
    ) {
        val response = httpClient.put("${config.normalizedUrl}/auth/v1/user") {
            header("apikey", config.publishableKey.trim())
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(SupabaseUpdatePasswordRequest(newPassword)))
        }
        val body = response.bodyAsText()
        ensureSuccess(response, body)
    }

    suspend fun deleteMyAccount(
        config: SupabaseConfig,
        accessToken: String,
    ) {
        val response = httpClient.post("${config.normalizedUrl}/rest/v1/rpc/mtg_delete_my_account") {
            header("apikey", config.publishableKey.trim())
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            contentType(ContentType.Application.Json)
            setBody("{}")
        }
        val body = response.bodyAsText()
        ensureSuccess(response, body)
    }

    suspend fun signIn(
        config: SupabaseConfig,
        email: String,
        password: String,
    ): AuthSession {
        val response = httpClient.post("${config.normalizedUrl}/auth/v1/token") {
            parameter("grant_type", "password")
            header("apikey", config.publishableKey.trim())
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(SupabaseAuthRequest(email.trim(), password)))
        }
        val body = response.bodyAsText()
        ensureSuccess(response, body)

        val dto = json.decodeFromString<SupabaseAuthResponseDto>(body)
        return dto.toAuthSession(fallbackEmail = email.trim())
            ?: throw SupabaseHttpException(
                500,
                tr("Risposta di autenticazione Supabase incompleta.", "Incomplete Supabase authentication response."),
            )
    }

    suspend fun refreshSession(
        config: SupabaseConfig,
        refreshToken: String,
        fallbackEmail: String,
    ): AuthSession {
        val response = httpClient.post("${config.normalizedUrl}/auth/v1/token") {
            parameter("grant_type", "refresh_token")
            header("apikey", config.publishableKey.trim())
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(SupabaseRefreshRequest(refreshToken)))
        }
        val body = response.bodyAsText()
        ensureSuccess(response, body)

        val dto = json.decodeFromString<SupabaseAuthResponseDto>(body)
        return dto.toAuthSession(fallbackEmail = fallbackEmail)
            ?: throw SupabaseHttpException(
                401,
                tr("Sessione scaduta: effettua nuovamente l'accesso.", "Session expired: please sign in again."),
            )
    }

    suspend fun signOut(
        config: SupabaseConfig,
        accessToken: String,
    ) {
        runCatching {
            httpClient.post("${config.normalizedUrl}/auth/v1/logout") {
                header("apikey", config.publishableKey.trim())
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
        }
    }

    suspend fun upsertJsonRows(
        config: SupabaseConfig,
        accessToken: String,
        table: String,
        onConflict: String,
        payloadJson: String,
    ) {
        val response = httpClient.post("${config.normalizedUrl}/rest/v1/$table") {
            parameter("on_conflict", onConflict)
            header("apikey", config.publishableKey.trim())
            header(HttpHeaders.Authorization, "Bearer $accessToken")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(payloadJson)
        }
        val body = response.bodyAsText()
        ensureSuccess(response, body)
    }

    suspend fun fetchDeltaJson(
        config: SupabaseConfig,
        accessToken: String,
        table: String,
        sinceServerUpdatedAt: String?,
        limit: Int = 500,
        offset: Int = 0,
    ): String {
        val response = httpClient.get("${config.normalizedUrl}/rest/v1/$table") {
            parameter("select", "*")
            parameter("order", "server_updated_at.asc")
            parameter("limit", limit)
            parameter("offset", offset)
            if (!sinceServerUpdatedAt.isNullOrBlank()) {
                parameter("server_updated_at", "gte.$sinceServerUpdatedAt")
            }
            header("apikey", config.publishableKey.trim())
            header(HttpHeaders.Authorization, "Bearer $accessToken")
        }
        val body = response.bodyAsText()
        ensureSuccess(response, body)
        return body
    }

    private fun SupabaseAuthResponseDto.toAuthSession(fallbackEmail: String): AuthSession? {
        val token = accessToken?.takeIf { it.isNotBlank() } ?: return null
        val refresh = refreshToken?.takeIf { it.isNotBlank() } ?: return null
        val uid = user?.id ?: id ?: return null
        val resolvedEmail = user?.email ?: email ?: fallbackEmail
        val computedExpiresAt = expiresAt ?: ((currentEpochMillis() / 1000L) + (expiresIn ?: 3600L))
        return AuthSession(
            accessToken = token,
            refreshToken = refresh,
            userId = uid,
            email = resolvedEmail,
            expiresAtEpochSec = computedExpiresAt,
        )
    }

    private fun ensureSuccess(response: HttpResponse, body: String) {
        if (response.status.isSuccess()) return
        val parsed = runCatching { json.decodeFromString<SupabaseErrorDto>(body) }.getOrNull()
        val rawMsg = parsed?.errorDescription
            ?: parsed?.msg
            ?: parsed?.message
            ?: parsed?.error
            ?: body.take(240).ifBlank { tr("Errore HTTP ${response.status.value}", "HTTP Error ${response.status.value}") }

        val friendly = when {
            rawMsg.contains("Invalid login credentials", ignoreCase = true) ->
                tr("Email o password non validi.", "Invalid email or password.")
            rawMsg.contains("Email not confirmed", ignoreCase = true) ->
                tr("Email non ancora confermata: controlla la posta prima di accedere.", "Email not confirmed yet: check your inbox before signing in.")
            rawMsg.contains("User already registered", ignoreCase = true) ->
                tr("Esiste già un account con questa email: usa 'Accedi'.", "An account with this email already exists: use 'Sign in'.")
            rawMsg.contains("Signups not allowed", ignoreCase = true) ||
                rawMsg.contains("signup is disabled", ignoreCase = true) ->
                tr("Registrazione aperta solo su invito: inserisci il codice invito della tua community.", "Sign-up is invite-only: enter your community invite code.")
            rawMsg.contains("Email rate limit exceeded", ignoreCase = true) ||
                rawMsg.contains("over_email_send_rate_limit", ignoreCase = true) ->
                tr("Limite invio email raggiunto: attendi qualche minuto e riprova.", "Email rate limit exceeded: wait a few minutes and try again.")
            rawMsg.contains("Password should be at least", ignoreCase = true) ->
                tr("La password deve essere lunga almeno 8 caratteri.", "Password must be at least 8 characters long.")
            rawMsg.contains("New password should be different", ignoreCase = true) ->
                tr("La nuova password deve essere diversa da quella attuale.", "New password must differ from the current one.")
            else -> rawMsg
        }
        throw SupabaseHttpException(response.status.value, friendly)
    }
}
