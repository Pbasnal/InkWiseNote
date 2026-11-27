package org.basnalcorp.shared.systems.pagesurface.io

import java.io.File

actual fun fileBytesExist(absolutePath: String): Boolean =
    try {
        File(absolutePath).isFile
    } catch (_: Exception) {
        false
    }

actual fun copyFileBytes(absoluteSourcePath: String, absoluteDestPath: String): Boolean =
    try {
        val dest = File(absoluteDestPath)
        dest.parentFile?.mkdirs()
        File(absoluteSourcePath).copyTo(dest, overwrite = true)
        true
    } catch (_: Exception) {
        false
    }

actual fun readFileBytes(absolutePath: String): ByteArray? =
    try {
        File(absolutePath).takeIf { it.isFile }?.readBytes()
    } catch (_: Exception) {
        null
    }
