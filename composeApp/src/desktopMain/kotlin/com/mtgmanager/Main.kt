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
import com.mtgmanager.core.model.DeckBoard
import com.mtgmanager.core.model.DesktopDragMode
import com.mtgmanager.core.model.WebCardDropZoneResolver
import com.mtgmanager.di.platformDiModule
import com.mtgmanager.di.sharedAppModule
import com.mtgmanager.platform.DesktopDropExtractor
import com.mtgmanager.platform.DragFlavorClassification
import com.mtgmanager.state.AppStateHolder
import io.github.vinceglb.filekit.FileKit
import org.jetbrains.skia.Image as SkiaImage
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import java.awt.Dimension
import java.awt.Point
import java.awt.Window
import java.awt.dnd.DnDConstants
import java.awt.dnd.DropTarget
import java.awt.dnd.DropTargetAdapter
import java.awt.dnd.DropTargetDragEvent
import java.awt.dnd.DropTargetDropEvent
import java.awt.dnd.DropTargetEvent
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

            // Native OS Drag & Drop for .txt / .csv files and cards dragged from EDHREC / web pages
            LaunchedEffect(window) {
                fun pickAcceptedAction(sourceActions: Int): Int = when {
                    (sourceActions and DnDConstants.ACTION_COPY) != 0 -> DnDConstants.ACTION_COPY
                    (sourceActions and DnDConstants.ACTION_LINK) != 0 -> DnDConstants.ACTION_LINK
                    (sourceActions and DnDConstants.ACTION_MOVE) != 0 -> DnDConstants.ACTION_MOVE
                    else -> DnDConstants.ACTION_COPY
                }

                fun computeNormalizedPoint(targetWindow: Window, location: Point): Pair<Float, Float> {
                    val insets = targetWindow.insets
                    val contentW = (targetWindow.width - insets.left - insets.right).coerceAtLeast(1)
                    val contentH = (targetWindow.height - insets.top - insets.bottom).coerceAtLeast(1)
                    val normX = ((location.x - insets.left).toFloat() / contentW.toFloat()).coerceIn(0f, 1f)
                    val normY = ((location.y - insets.top).toFloat() / contentH.toFloat()).coerceIn(0f, 1f)
                    return normX to normY
                }

                fun handleDragUpdate(dtde: DropTargetDragEvent) {
                    when (DesktopDropExtractor.classifyDragFlavors(dtde.currentDataFlavors)) {
                        DragFlavorClassification.NONE -> {
                            dtde.rejectDrag()
                            stateHolder.clearDesktopDragState()
                        }

                        DragFlavorClassification.FILE_IMPORT -> {
                            dtde.acceptDrag(pickAcceptedAction(dtde.sourceActions))
                            stateHolder.updateDesktopDragState(DesktopDragMode.FILE_IMPORT, DeckBoard.MAIN)
                        }

                        DragFlavorClassification.WEB_CARD -> {
                            dtde.acceptDrag(pickAcceptedAction(dtde.sourceActions))
                            val board = if (stateHolder.isDeckDetailCurrentlyOpen()) {
                                val (nx, ny) = computeNormalizedPoint(window, dtde.location)
                                WebCardDropZoneResolver.resolveDeckDropBoard(
                                    normX = nx,
                                    normY = ny,
                                    supportsCommander = stateHolder.currentOpenDeckSupportsCommander(),
                                )
                            } else {
                                DeckBoard.MAIN
                            }
                            stateHolder.updateDesktopDragState(DesktopDragMode.WEB_CARD, board)
                        }
                    }
                }

                window.dropTarget = DropTarget(
                    window,
                    DnDConstants.ACTION_COPY_OR_MOVE or DnDConstants.ACTION_LINK,
                    object : DropTargetAdapter() {
                        override fun dragEnter(dtde: DropTargetDragEvent) {
                            handleDragUpdate(dtde)
                        }

                        override fun dragOver(dtde: DropTargetDragEvent) {
                            handleDragUpdate(dtde)
                        }

                        override fun dragExit(dte: DropTargetEvent) {
                            stateHolder.clearDesktopDragState()
                        }

                        override fun drop(dtde: DropTargetDropEvent) {
                            val openDeck = stateHolder.isDeckDetailCurrentlyOpen()
                            val supportsCmd = stateHolder.currentOpenDeckSupportsCommander()
                            val (nx, ny) = computeNormalizedPoint(window, dtde.location)
                            stateHolder.clearDesktopDragState()

                            val classification = DesktopDropExtractor.classifyDragFlavors(dtde.currentDataFlavors)
                            if (classification == DragFlavorClassification.NONE) {
                                dtde.rejectDrop()
                                return
                            }

                            dtde.acceptDrop(pickAcceptedAction(dtde.sourceActions))
                            val transferable = dtde.transferable

                            // Read everything synchronously on the EDT before dropComplete
                            val droppedFile = DesktopDropExtractor.extractDroppedTextFile(transferable)
                            if (droppedFile != null) {
                                val content = runCatching {
                                    droppedFile.readText(StandardCharsets.UTF_8)
                                }.getOrNull()
                                dtde.dropComplete(content != null)
                                if (content != null) {
                                    stateHolder.prepareImportFromText(droppedFile.name, content)
                                }
                                return
                            }

                            val webPayload = DesktopDropExtractor.extractWebCardDropPayload(transferable)
                            if (webPayload != null) {
                                val targetBoard = if (openDeck) {
                                    WebCardDropZoneResolver.resolveDeckDropBoard(
                                        normX = nx,
                                        normY = ny,
                                        supportsCommander = supportsCmd,
                                    )
                                } else {
                                    DeckBoard.MAIN
                                }
                                dtde.dropComplete(true)
                                stateHolder.handleDroppedWebContent(webPayload, targetBoard)
                                return
                            }

                            dtde.dropComplete(false)
                        }
                    },
                    true,
                )
            }

            MtgManagerApp(stateHolder = stateHolder)
        }
    }
}
