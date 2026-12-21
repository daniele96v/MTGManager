package com.mtgmanager.platform

import com.mtgmanager.core.model.WebCardDropPayload
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.io.File
import java.io.InputStream
import java.io.Reader
import java.net.URL
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

enum class DragFlavorClassification {
    NONE,
    FILE_IMPORT,
    WEB_CARD,
}

object DesktopDropExtractor {
    fun classifyDragFlavors(flavors: Array<DataFlavor>): DragFlavorClassification {
        val hasWebOrText = flavors.any { flavor ->
            val mime = flavor.mimeType.lowercase()
            mime.startsWith("text/html") ||
                mime.startsWith("text/uri-list") ||
                flavor.representationClass == URL::class.java ||
                flavor.equals(DataFlavor.stringFlavor) ||
                flavor.isFlavorTextType
        }
        if (hasWebOrText) return DragFlavorClassification.WEB_CARD

        val hasFileList = flavors.any { it.equals(DataFlavor.javaFileListFlavor) }
        if (hasFileList) return DragFlavorClassification.FILE_IMPORT

        return DragFlavorClassification.NONE
    }

    fun extractDroppedTextFile(transferable: Transferable): File? {
        if (!transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) return null
        return runCatching {
            @Suppress("UNCHECKED_CAST")
            val files = transferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<File>
            files?.firstOrNull { f ->
                f.isFile && (f.name.endsWith(".txt", ignoreCase = true) || f.name.endsWith(".csv", ignoreCase = true))
            }
        }.getOrNull()
    }

    fun extractWebCardDropPayload(transferable: Transferable): WebCardDropPayload? {
        val flavors = transferable.transferDataFlavors ?: return null

        val rawHtml = extractTextByMimePrefix(transferable, flavors, "text/html")
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        val rawUriList = extractUriList(transferable, flavors)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        val rawText = runCatching {
            if (transferable.isDataFlavorSupported(DataFlavor.stringFlavor)) {
                transferable.getTransferData(DataFlavor.stringFlavor) as? String
            } else {
                null
            }
        }.getOrNull()
            ?.let(::sanitizeExtractedText)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        if (rawHtml == null && rawUriList == null && rawText == null) return null
        return WebCardDropPayload(
            rawHtml = rawHtml,
            rawText = rawText,
            rawUriList = rawUriList,
        )
    }

    private fun extractUriList(transferable: Transferable, flavors: Array<DataFlavor>): String? {
        val urlFlavor = flavors.firstOrNull { it.representationClass == URL::class.java }
        if (urlFlavor != null) {
            val urlStr = runCatching {
                (transferable.getTransferData(urlFlavor) as? URL)?.toExternalForm()
            }.getOrNull()
            if (!urlStr.isNullOrBlank()) return urlStr
        }

        val uriListText = extractTextByMimePrefix(transferable, flavors, "text/uri-list") ?: return null
        return uriListText.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
    }

    private fun extractTextByMimePrefix(
        transferable: Transferable,
        flavors: Array<DataFlavor>,
        mimePrefix: String,
    ): String? {
        val matching = flavors.filter { it.mimeType.startsWith(mimePrefix, ignoreCase = true) }
        if (matching.isEmpty()) return null

        val ordered = matching.sortedBy { flavor ->
            when {
                flavor.representationClass == String::class.java -> 0
                Reader::class.java.isAssignableFrom(flavor.representationClass) -> 1
                InputStream::class.java.isAssignableFrom(flavor.representationClass) -> 2
                else -> 3
            }
        }

        for (flavor in ordered) {
            val text = runCatching {
                when (val data = transferable.getTransferData(flavor)) {
                    is String -> data
                    is Reader -> data.use { it.readText() }
                    is InputStream -> {
                        val charsetName = flavor.getParameter("charset")
                        val charset = charsetName?.let {
                            runCatching { Charset.forName(it) }.getOrNull()
                        } ?: StandardCharsets.UTF_8
                        data.bufferedReader(charset).use { it.readText() }
                    }
                    else -> null
                }
            }.getOrNull()
            val cleaned = text?.let(::sanitizeExtractedText)?.takeIf { it.isNotBlank() }
            if (cleaned != null) return cleaned
        }
        return null
    }

    private fun sanitizeExtractedText(raw: String): String {
        return raw.replace("\uFEFF", "").replace("\u0000", "")
    }
}
