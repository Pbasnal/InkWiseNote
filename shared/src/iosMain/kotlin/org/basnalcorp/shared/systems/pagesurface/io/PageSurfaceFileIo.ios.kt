package org.basnalcorp.shared.systems.pagesurface.io

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.dataWithContentsOfFile
import platform.Foundation.writeToFile
import platform.posix.memcpy

actual fun fileBytesExist(absolutePath: String): Boolean =
    NSFileManager.defaultManager.fileExistsAtPath(absolutePath)

@OptIn(ExperimentalForeignApi::class)
actual fun copyFileBytes(absoluteSourcePath: String, absoluteDestPath: String): Boolean {
    return try {
        val fm = NSFileManager.defaultManager
        val parent = absoluteDestPath.substringBeforeLast('/', missingDelimiterValue = "")
        if (parent.isNotEmpty()) {
            fm.createDirectoryAtPath(parent, withIntermediateDirectories = true, attributes = null, error = null)
        }
        if (fm.fileExistsAtPath(absoluteDestPath)) {
            fm.removeItemAtPath(absoluteDestPath, error = null)
        }
        fm.copyItemAtPath(absoluteSourcePath, toPath = absoluteDestPath, error = null)
    } catch (_: Exception) {
        false
    }
}

@OptIn(ExperimentalForeignApi::class)
actual fun readFileBytes(absolutePath: String): ByteArray? {
    val data = NSData.dataWithContentsOfFile(absolutePath) ?: return null
    val size = data.length.toInt()
    if (size <= 0) return ByteArray(0)
    val out = ByteArray(size)
    out.usePinned { pinned ->
        memcpy(pinned.addressOf(0), data.bytes, data.length)
    }
    return out
}
