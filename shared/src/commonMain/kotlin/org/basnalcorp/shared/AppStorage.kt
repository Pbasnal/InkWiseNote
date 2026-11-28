package org.basnalcorp.shared

/**
 * Returns the root directory path for app storage (DB, files, etc.).
 * Set via [org.basnalcorp.shared.bootstrap.InkWiseBootstrap.start] before use.
 */
expect fun appStorageRoot(): String
