package org.basnalcorp.shared

import app.cash.sqldelight.db.SqlDriver

actual fun createDriver(): SqlDriver =
    error("On Android, SqlDriver is provided by androidDriverModule via Koin — do not call createDriver()")
