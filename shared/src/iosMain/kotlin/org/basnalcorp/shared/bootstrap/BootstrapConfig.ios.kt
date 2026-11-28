package org.basnalcorp.shared.bootstrap

actual fun defaultDesktopStorageRoot(): String =
    error("defaultDesktopStorageRoot() is only available on JVM desktop targets")
