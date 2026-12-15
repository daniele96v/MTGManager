package com.mtgmanager

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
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
import io.github.vinceglb.filekit.FileKit
import org.jetbrains.skia.Image as SkiaImage
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import java.awt.Dimension
import java.awt.datatransfer.DataFlavor
import java.awt.dnd.DnDConstants
import java.awt.dnd.DropTarget
import java.awt.dnd.DropTargetAdapter
import java.awt.dnd.DropTargetDragEvent
import java.awt.dnd.DropTargetDropEvent
import java.awt.dnd.DropTargetEvent
import java.io.File
import java.nio.charset.StandardCharsets

fun main() {
    FileKit.init(appId = "MTGManager")
    val koin = GlobalContext.getOrNull() ?: startKoin {
        modules(platformDiModule(), sharedAppModule)
    }.koin
    val stateHolder: AppStateHolder = koin.get()

    application {
        val windowState = rememberWindowState(width = 1280.dp, height = 820.dp)
        val appWindowIcon = remember {
            runCatching {
                val bytes = Thread.currentThread().contextClassLoader
                    ?.getResourceAsStream("app_icon.png")
                    ?.use { it.readBytes() }
                bytes?.let { BitmapPainter(SkiaImage.makeFromEncoded(it).toComposeImageBitmap()) }
            }.getOrNull()
        }

        Window(
            onCloseRequest = {
                stateHolder.close()
                exitApplication()
            },
            state = windowState,
            icon = appWindowIcon,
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

            // Native OS Drag & Drop for .txt / .csv deck & binder lists
            LaunchedEffect(window) {
                window.dropTarget = DropTarget(
                    window,
                    DnDConstants.ACTION_COPY,
                    object : DropTargetAdapter() {
                        override fun dragEnter(dtde: DropTargetDragEvent) {
                            if (dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                                dtde.acceptDrag(DnDConstants.ACTION_COPY)
                                stateHolder.setFileDragHovering(true)
                            } else {
                                dtde.rejectDrag()
                            }
                        }

                        override fun dragExit(dte: DropTargetEvent) {
                            stateHolder.setFileDragHovering(false)
                        }

                        override fun drop(dtde: DropTargetDropEvent) {
                            stateHolder.setFileDragHovering(false)
                            if (!dtde.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                                dtde.rejectDrop()
                                return
                            }
                            dtde.acceptDrop(DnDConstants.ACTION_COPY)
                            val dropped = runCatching {
                                @Suppress("UNCHECKED_CAST")
                                val files = dtde.transferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<File>
                                val textFile = files?.firstOrNull { f ->
                                    f.isFile && (f.name.endsWith(".txt", ignoreCase = true) || f.name.endsWith(".csv", ignoreCase = true))
                                }
                                if (textFile != null) {
                                    val content = textFile.readText(StandardCharsets.UTF_8)
                                    stateHolder.prepareImportFromText(textFile.name, content)
                                    true
                                } else {
                                    false
                                }
                            }.getOrDefault(false)
                            dtde.dropComplete(dropped)
                        }
                    },
                    true,
                )
            }

            MtgManagerApp(stateHolder = stateHolder)
        }
    }
}
