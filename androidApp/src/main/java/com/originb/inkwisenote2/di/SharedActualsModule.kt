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
        AndroidSqliteDriver(NotesDatabase.Schema, get(), "notes.db")
    }
}

val sharedActualsModule = module {
    includes(androidDriverModule, infrastructureModule())
}
