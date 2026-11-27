package org.basnalcorp.shared.di

import org.basnalcorp.shared.data.repository.NoteTermFrequencyRepository
import org.basnalcorp.shared.data.repository.QueryRepository
import org.basnalcorp.shared.data.repository.impl.NoteTermFrequencyRepositoryImpl
import org.basnalcorp.shared.data.repository.impl.QueryRepositoryImpl
import org.basnalcorp.shared.state.FileExplorerStateHolder
import org.basnalcorp.shared.state.NotebookListStateHolder
import org.basnalcorp.shared.state.RelatedNotesStateHolder
import org.basnalcorp.shared.state.QueryListStateHolder
import org.basnalcorp.shared.tfidf.NoteTfIdfLogic
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * Koin module for shared repositories and state holders.
 * Requires the host to provide SQLDelight [org.basnalcorp.shared.db.NotesDatabase] and [org.basnalcorp.shared.PlatformLogger].
 */
fun sharedModule(): Module = module {
    single { NoteTermFrequencyRepositoryImpl(get()) }.bind<NoteTermFrequencyRepository>()
    single { QueryRepositoryImpl(get()) }.bind<QueryRepository>()
    singleOf(::NoteTfIdfLogic)
    single {
        NotebookListStateHolder(
            get<ChronicleCore>(),
            get<org.basnalcorp.shared.systems.configurations.IConfigurationSystem>(),
        )
    }
    singleOf(::QueryListStateHolder)
    singleOf(::FileExplorerStateHolder)
    single {
        RelatedNotesStateHolder(
            relationDiscoverySystem = get(),
            chronicleCore = get(),
        )
    }
}
