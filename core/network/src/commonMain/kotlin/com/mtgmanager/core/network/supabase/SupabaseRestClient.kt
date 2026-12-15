package com.mtgmanager.core.network.supabase

import com.mtgmanager.core.model.AuthSession
import com.mtgmanager.core.model.SupabaseConfig
import com.mtgmanager.core.model.currentEpochMillis
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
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
    ): SupabaseSignUpOutcome {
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
            ?: throw SupabaseHttpException(500, "Risposta di autenticazione Supabase incompleta.")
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
            ?: throw SupabaseHttpException(401, "Sessione scaduta: effettua nuovamente l'accesso.")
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
            ?: body.take(240).ifBlank { "Errore HTTP ${response.status.value}" }

        val friendly = when {
            rawMsg.contains("Invalid login credentials", ignoreCase = true) ->
                "Email o password non validi."
            rawMsg.contains("Email not confirmed", ignoreCase = true) ->
                "Email non ancora confermata: controlla la posta (oppure disattiva 'Confirm email' su Supabase)."
            rawMsg.contains("User already registered", ignoreCase = true) ->
                "Esiste già un account con questa email: usa 'Accedi'."
            rawMsg.contains("Password should be at least", ignoreCase = true) ->
                "La password deve essere lunga almeno 6 caratteri."
            else -> rawMsg
        }
        throw SupabaseHttpException(response.status.value, friendly)
    }
}
