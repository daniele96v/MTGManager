package com.mtgmanager.platform

import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.nio.charset.StandardCharsets

actual fun pickImportTextFile(): PickedTextFile? {
    val dialog = FileDialog(null as Frame?, "Seleziona file lista carte (.txt / .csv)", FileDialog.LOAD).apply {
        setFilenameFilter { _, name ->
            name.endsWith(".txt", ignoreCase = true) || name.endsWith(".csv", ignoreCase = true)
        }
        isVisible = true
    }
    val dir = dialog.directory ?: return null
    val fileName = dialog.file ?: return null
    val file = File(dir, fileName)
    if (!file.exists() || !file.isFile) return null
    return PickedTextFile(
        fileName = file.name,
        content = file.readText(StandardCharsets.UTF_8),
    )
}

actual fun saveExportTextFile(suggestedFileName: String, content: String): String? {
    val dialog = FileDialog(null as Frame?, "Salva esportazione", FileDialog.SAVE).apply {
        file = suggestedFileName
        isVisible = true
    }
    val dir = dialog.directory ?: return null
    val fileName = dialog.file ?: return null
    val target = File(dir, fileName)
    target.writeText(content, StandardCharsets.UTF_8)
    return target.absolutePath
}
