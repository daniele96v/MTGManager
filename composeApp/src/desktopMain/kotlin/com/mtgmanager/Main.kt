package com.mtgmanager

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.mtgmanager.di.platformDiModule
import com.mtgmanager.di.sharedAppModule
import com.mtgmanager.state.AppStateHolder
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import java.awt.Dimension

fun main() {
    val koin = GlobalContext.getOrNull() ?: startKoin {
        modules(platformDiModule(), sharedAppModule)
    }.koin
    val stateHolder: AppStateHolder = koin.get()

    application {
        val windowState = rememberWindowState(width = 1280.dp, height = 820.dp)

        Window(
            onCloseRequest = {
                stateHolder.close()
                exitApplication()
            },
            state = windowState,
            title = "MTGManager — Collection & Deck Builder",
            onPreviewKeyEvent = { event ->
                val isSearchShortcut = event.type == KeyEventType.KeyDown &&
                    (event.isCtrlPressed || event.isMetaPressed) &&
                    event.key == Key.K
                if (isSearchShortcut) {
                    stateHolder.setQuickSearchOpen(true)
                    true
                } else {
                    false
                }
            },
        ) {
            window.minimumSize = Dimension(900, 600)
            MtgManagerApp(stateHolder = stateHolder)
        }
    }
}
