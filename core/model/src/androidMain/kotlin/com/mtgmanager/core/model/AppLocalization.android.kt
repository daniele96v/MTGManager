package com.mtgmanager.core.model

import java.util.Locale

actual fun detectSystemLanguageCode(): String =
    Locale.getDefault().language.lowercase().ifBlank { "en" }
