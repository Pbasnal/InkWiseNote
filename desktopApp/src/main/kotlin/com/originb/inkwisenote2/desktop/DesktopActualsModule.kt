package com.originb.inkwisenote2.desktop

import app.cash.sqldelight.db.SqlDriver
import org.basnalcorp.shared.createDriver
import org.basnalcorp.shared.di.infrastructureModule
import org.koin.dsl.module

val desktopDriverModule = module {
    single<SqlDriver> { createDriver() }
}

val desktopActualsModule = module {
    includes(desktopDriverModule, infrastructureModule())
}
