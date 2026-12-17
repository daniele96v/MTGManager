package com.mtgmanager.platform

import com.mtgmanager.core.model.tr
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.dialogs.openFileSaver
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readString
import io.github.vinceglb.filekit.writeString

data class PickedTextFile(
    val fileName: String,
    val content: String,
)

/**
 * Opens the modern native OS file picker:
 * - Windows 11: modern Common Item Dialog (IFileOpenDialog, Dark Mode native)
 * - macOS: NSOpenPanel
 * - Linux: XDG Desktop Portal / GTK
 * - Android: Storage Access Framework (SAF)
 */
suspend fun pickImportTextFile(): PickedTextFile? {
    val file = FileKit.openFilePicker(
        type = FileKitType.File(extensions = listOf("txt", "csv")),
        title = tr("Seleziona lista carte (.txt / .csv)", "Select card list (.txt / .csv)"),
    ) ?: return null
    val content = runCatching { file.readString() }.getOrNull() ?: return null
    return PickedTextFile(fileName = file.name, content = content)
}

suspend fun pickBackupJsonFile(): PickedTextFile? {
    val file = FileKit.openFilePicker(
        type = FileKitType.File(extensions = listOf("json")),
        title = tr("Seleziona file di backup MTGManager (.json)", "Select MTGManager backup file (.json)"),
    ) ?: return null
    val content = runCatching { file.readString() }.getOrNull() ?: return null
    return PickedTextFile(fileName = file.name, content = content)
}

/**
 * Opens the modern native OS save dialog and writes UTF-8 text content.
 */
suspend fun saveExportTextFile(suggestedFileName: String, content: String): String? {
    val baseName = suggestedFileName.substringBeforeLast('.')
    val ext = suggestedFileName.substringAfterLast('.', "txt")
    val target = FileKit.openFileSaver(
        suggestedName = baseName,
        extension = ext,
    ) ?: return null
    target.writeString(content)
    return target.name
}
