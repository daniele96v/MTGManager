package com.mtgmanager.platform

data class PickedTextFile(
    val fileName: String,
    val content: String,
)

expect fun pickImportTextFile(): PickedTextFile?

expect fun saveExportTextFile(suggestedFileName: String, content: String): String?
