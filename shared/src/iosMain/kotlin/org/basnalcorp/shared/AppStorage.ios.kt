package org.basnalcorp.shared

import org.basnalcorp.shared.bootstrap.BootstrapHolder

actual fun appStorageRoot(): String = BootstrapHolder.requireConfig().storageRoot
