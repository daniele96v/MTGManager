package com.mtgmanager

import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.awtTransferable
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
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
import java.awt.datatransfer.DataFlavor
import java.awt.dnd.DropTargetDragEvent
import java.awt.dnd.DropTargetDropEvent
import java.nio.charset.StandardCharsets

@OptIn(ExperimentalComposeUiApi::class)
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

            var rootSize by remember { mutableStateOf(IntSize.Zero) }

            val dropTarget = remember(stateHolder) {
                fun extractFlavors(event: DragAndDropEvent): Array<DataFlavor> {
                    val native = event.nativeEvent
                    return (native as? DropTargetDragEvent)?.currentDataFlavors
                        ?: (native as? DropTargetDropEvent)?.currentDataFlavors
                        ?: runCatching { event.awtTransferable.transferDataFlavors }.getOrNull()
                        ?: emptyArray()
                }

                fun resolveHoveredBoard(event: DragAndDropEvent): DeckBoard {
                    if (!stateHolder.isDeckDetailCurrentlyOpen()) {
                        return DeckBoard.MAIN
                    }
                    val native = event.nativeEvent
                    val location = (native as? DropTargetDragEvent)?.location
                        ?: (native as? DropTargetDropEvent)?.location
                        ?: return DeckBoard.MAIN
                    val comp = (native as? DropTargetDragEvent)?.dropTargetContext?.component
                        ?: (native as? DropTargetDropEvent)?.dropTargetContext?.component
                    val w = (comp?.width?.takeIf { it > 0 } ?: window.contentPane.width.takeIf { it > 0 } ?: rootSize.width).coerceAtLeast(1)
                    val h = (comp?.height?.takeIf { it > 0 } ?: window.contentPane.height.takeIf { it > 0 } ?: rootSize.height).coerceAtLeast(1)
                    val normX = (location.x.toFloat() / w.toFloat()).coerceIn(0f, 1f)
                    val normY = (location.y.toFloat() / h.toFloat()).coerceIn(0f, 1f)
                    return WebCardDropZoneResolver.resolveDeckDropBoard(
                        normX = normX,
                        normY = normY,
                        supportsCommander = stateHolder.currentOpenDeckSupportsCommander(),
                    )
                }

                fun updateHover(event: DragAndDropEvent) {
                    when (DesktopDropExtractor.classifyDragFlavors(extractFlavors(event))) {
                        DragFlavorClassification.NONE -> stateHolder.clearDesktopDragState()
                        DragFlavorClassification.FILE_IMPORT ->
                            stateHolder.updateDesktopDragState(DesktopDragMode.FILE_IMPORT, DeckBoard.MAIN)
                        DragFlavorClassification.WEB_CARD ->
                            stateHolder.updateDesktopDragState(DesktopDragMode.WEB_CARD, resolveHoveredBoard(event))
                    }
                }

                object : DragAndDropTarget {
                    override fun onEntered(event: DragAndDropEvent) = updateHover(event)

                    override fun onMoved(event: DragAndDropEvent) = updateHover(event)

                    override fun onExited(event: DragAndDropEvent) {
                        stateHolder.clearDesktopDragState()
                    }

                    override fun onEnded(event: DragAndDropEvent) {
                        stateHolder.clearDesktopDragState()
                    }

                    override fun onDrop(event: DragAndDropEvent): Boolean {
                        val openDeck = stateHolder.isDeckDetailCurrentlyOpen()
                        val targetBoard = if (openDeck) resolveHoveredBoard(event) else DeckBoard.MAIN
                        stateHolder.clearDesktopDragState()

                        val transferable = runCatching { event.awtTransferable }.getOrNull() ?: return false

                        val droppedFile = DesktopDropExtractor.extractDroppedTextFile(transferable)
                        if (droppedFile != null) {
                            val content = runCatching {
                                droppedFile.readText(StandardCharsets.UTF_8)
                            }.getOrNull() ?: return false
                            stateHolder.prepareImportFromText(droppedFile.name, content)
                            return true
                        }

                        val webPayload = DesktopDropExtractor.extractWebCardDropPayload(transferable)
                        if (webPayload != null) {
                            stateHolder.handleDroppedWebContent(webPayload, targetBoard)
                            return true
                        }

                        return false
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { rootSize = it }
                    .dragAndDropTarget(
                        shouldStartDragAndDrop = { event ->
                            val native = event.nativeEvent
                            val flavors = (native as? DropTargetDragEvent)?.currentDataFlavors
                                ?: (native as? DropTargetDropEvent)?.currentDataFlavors
                                ?: runCatching { event.awtTransferable.transferDataFlavors }.getOrNull()
                                ?: emptyArray()
                            DesktopDropExtractor.classifyDragFlavors(flavors) != DragFlavorClassification.NONE
                        },
                        target = dropTarget,
                    ),
            ) {
                MtgManagerApp(stateHolder = stateHolder)
            }
        }
    }
}
