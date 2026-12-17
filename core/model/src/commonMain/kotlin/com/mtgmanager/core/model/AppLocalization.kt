package com.mtgmanager.core.model

import kotlinx.serialization.Serializable
import kotlin.concurrent.Volatile

/**
 * Concrete UI language actually rendered by the app.
 */
enum class ResolvedAppLanguage {
    IT,
    EN,
}

/**
 * User-selectable language preference stored in `user_settings.preferred_language`.
 * Uses `ui:` prefixes (`ui:system`, `ui:it`, `ui:en`) so Supabase's `char_length <= 16` check
 * and legacy `"en"` defaults both work seamlessly (legacy `"en"` defaults to [SYSTEM] so existing
 * users follow their device locale until they explicitly pick Italian or English).
 */
@Serializable
enum class AppLanguage(val dbKey: String) {
    SYSTEM("ui:system"),
    ITALIAN("ui:it"),
    ENGLISH("ui:en");

    fun resolve(systemLangCode: String = detectSystemLanguageCode()): ResolvedAppLanguage = when (this) {
        ITALIAN -> ResolvedAppLanguage.IT
        ENGLISH -> ResolvedAppLanguage.EN
        SYSTEM -> if (systemLangCode.trim().lowercase().startsWith("it")) {
            ResolvedAppLanguage.IT
        } else {
            ResolvedAppLanguage.EN
        }
    }

    fun localizedLabel(
        lang: ResolvedAppLanguage = AppLocalization.current,
        systemLangCode: String = detectSystemLanguageCode(),
    ): String = when (this) {
        SYSTEM -> {
            val resolvedName = if (SYSTEM.resolve(systemLangCode) == ResolvedAppLanguage.IT) "Italiano" else "English"
            tr("Sistema ($resolvedName)", "System ($resolvedName)", lang)
        }
        ITALIAN -> "Italiano"
        ENGLISH -> "English"
    }

    companion object {
        fun fromDbKey(raw: String?): AppLanguage = when (raw?.trim()?.lowercase()) {
            "ui:it", "it", "italian", "italiano" -> ITALIAN
            "ui:en", "english" -> ENGLISH
            else -> SYSTEM
        }
    }
}

/**
 * Returns the ISO 639 lowercase language code of the host OS/device (e.g., `"it"`, `"en"`).
 */
expect fun detectSystemLanguageCode(): String

/**
 * Process-wide active UI language holder for non-Compose domain code (`:core:model`, `:core:sync`,
 * `:core:network`, `AppStateHolder`), synchronized reactively by `MtgManagerTheme` and `AppStateHolder`.
 * Defaults to [ResolvedAppLanguage.IT] until initialized by the app runtime so standalone domain
 * callers/tests stay deterministic unless switched explicitly.
 */
object AppLocalization {
    @Volatile
    var current: ResolvedAppLanguage = ResolvedAppLanguage.IT
        private set

    fun setLanguage(language: AppLanguage, systemLangCode: String = detectSystemLanguageCode()) {
        current = language.resolve(systemLangCode)
    }

    fun setResolved(resolved: ResolvedAppLanguage) {
        current = resolved
    }
}

/**
 * Lightweight domain-layer bilingual selector (Italian / English).
 */
fun tr(
    it: String,
    en: String,
    lang: ResolvedAppLanguage = AppLocalization.current,
): String = if (lang == ResolvedAppLanguage.EN) en else it
