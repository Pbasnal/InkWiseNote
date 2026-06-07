package org.basnalcorp.shared.bootstrap

import java.io.File

actual fun defaultDesktopStorageRoot(): String =
    File(System.getProperty("user.home"), ".inkwisenote").absolutePath
