package com.mtgmanager.core.sync

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.charset.StandardCharsets

class DesktopCloudSessionStore(
    private val storageFile: File = defaultSessionFile(),
) : CloudSessionStore {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    override fun load(): PersistedCloudState {
        if (!storageFile.isFile) return PersistedCloudState()
        return runCatching {
            val text = storageFile.readText(StandardCharsets.UTF_8)
            json.decodeFromString<PersistedCloudState>(text)
        }.getOrDefault(PersistedCloudState())
    }

    override fun save(state: PersistedCloudState) {
        runCatching {
            storageFile.parentFile?.mkdirs()
            storageFile.writeText(json.encodeToString(state), StandardCharsets.UTF_8)
            storageFile.setReadable(false, false)
            storageFile.setReadable(true, true)
            storageFile.setWritable(false, false)
            storageFile.setWritable(true, true)
        }
    }

    companion object {
        fun defaultSessionFile(): File {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val home = System.getProperty("user.home").orEmpty()
            val appDir = when {
                os.contains("win") -> {
                    val appData = System.getenv("APPDATA")?.takeIf { it.isNotBlank() }
                    if (appData != null) File(appData, "MTGManager") else File(home, ".mtgmanager")
                }
                os.contains("mac") -> File(home, "Library/Application Support/MTGManager")
                else -> {
                    val xdg = System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }
                    if (xdg != null) File(xdg, "MTGManager") else File(home, ".local/share/MTGManager")
                }
            }
            return File(appDir, "cloud_session.json")
        }
    }
}
