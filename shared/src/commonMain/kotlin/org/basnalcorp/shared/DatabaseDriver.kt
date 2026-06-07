package org.basnalcorp.shared

import app.cash.sqldelight.db.SqlDriver

/**
 * Creates a SQLDelight driver for the current platform.
 * Desktop/iOS use this directly; Android provides [SqlDriver] via Koin with Application [android.content.Context].
 */
expect fun createDriver(): SqlDriver
