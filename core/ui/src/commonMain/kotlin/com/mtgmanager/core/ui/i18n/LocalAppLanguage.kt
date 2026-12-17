package com.mtgmanager.core.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import com.mtgmanager.core.model.ResolvedAppLanguage

val LocalAppLanguage = compositionLocalOf { ResolvedAppLanguage.IT }

@Composable
@ReadOnlyComposable
fun currentAppLanguage(): ResolvedAppLanguage = LocalAppLanguage.current

@Composable
@ReadOnlyComposable
fun t(it: String, en: String): String =
    if (LocalAppLanguage.current == ResolvedAppLanguage.EN) en else it
