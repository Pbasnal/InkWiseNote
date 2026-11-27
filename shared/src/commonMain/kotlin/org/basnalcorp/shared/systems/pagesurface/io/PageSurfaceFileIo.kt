package org.basnalcorp.shared.systems.pagesurface.io

/** Absolute-path file byte helpers for custom page textures. */
expect fun fileBytesExist(absolutePath: String): Boolean
expect fun copyFileBytes(absoluteSourcePath: String, absoluteDestPath: String): Boolean
expect fun readFileBytes(absolutePath: String): ByteArray?
