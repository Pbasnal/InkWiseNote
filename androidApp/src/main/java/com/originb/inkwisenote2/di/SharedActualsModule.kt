package com.originb.inkwisenote2.di

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.basnalcorp.shared.db.NotesDatabase
import org.basnalcorp.shared.di.infrastructureModule
import org.koin.dsl.module

/**
 * Android SQLDelight driver + shared infrastructure bindings.
 */
val androidDriverModule = module {
    single<SqlDriver> {
        // #region agent log
        val t0 = android.os.SystemClock.elapsedRealtime()
        // #endregion
        AndroidSqliteDriver(NotesDatabase.Schema, get(), "notes.db").also {
            // #region agent log
            com.originb.inkwisenote2.debug.BootPerfLog.log(
                hypothesisId = "H_sqlDriver",
                location = "androidDriverModule.SqlDriver",
                message = "AndroidSqliteDriver created (schema migrate)",
                data = mapOf(
                    "phase" to "sql_driver",
                    "ms" to (android.os.SystemClock.elapsedRealtime() - t0).toString(),
                ),
            )
            // #endregion
        }
    }
}

val sharedActualsModule = module {
    includes(androidDriverModule, infrastructureModule())
}
