package com.mtgmanager.platform

import android.content.Context
import java.io.File

private const val SCAN_SESSION_FILE_NAME = "scan_session.json"

class AndroidScanSessionStore(
    context: Context,
) : ScanSessionStore {
    private val appContext = context.applicationContext
    private val lock = Any()
    private val sessionFile: File
        get() = File(appContext.filesDir, SCAN_SESSION_FILE_NAME)

    override fun readSessionJson(): String? = synchronized(lock) {
        runCatching {
            val file = sessionFile
            if (file.exists()) file.readText().takeIf { it.isNotBlank() } else null
        }.getOrNull()
    }

    override fun writeSessionJson(json: String) = synchronized(lock) {
        runCatching {
            val file = sessionFile
            if (json.isBlank()) {
                if (file.exists()) file.delete()
            } else {
                val tmp = File(appContext.filesDir, "$SCAN_SESSION_FILE_NAME.tmp")
                tmp.writeText(json)
                if (!tmp.renameTo(file)) {
                    file.writeText(json)
                    tmp.delete()
                }
            }
        }
        Unit
    }

    override fun clearSession() = synchronized(lock) {
        runCatching {
            val file = sessionFile
            if (file.exists()) file.delete()
            val tmp = File(appContext.filesDir, "$SCAN_SESSION_FILE_NAME.tmp")
            if (tmp.exists()) tmp.delete()
        }
        Unit
    }
}
