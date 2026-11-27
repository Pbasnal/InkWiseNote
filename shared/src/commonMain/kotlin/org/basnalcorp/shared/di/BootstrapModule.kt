package org.basnalcorp.shared.di

import org.basnalcorp.shared.bootstrap.AppShellDependencies
import org.basnalcorp.shared.bootstrap.BootstrapConfig
import org.basnalcorp.shared.state.FileExplorerStateHolder
import org.basnalcorp.shared.state.NoteDetailStateHolder
import org.basnalcorp.shared.state.NotebookListStateHolder
import org.basnalcorp.shared.state.QueryListStateHolder
import org.basnalcorp.shared.state.RelatedNotesStateHolder
import org.basnalcorp.shared.state.SmartNotebookStateHolder
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.markdownnote.MarkdownNoteSystem
import org.basnalcorp.shared.systems.ocr.IOcrSystem
import org.basnalcorp.shared.systems.cascade.INotebookDeleteSystem
import org.basnalcorp.shared.systems.pagesurface.IPageSurfaceSystem
import org.basnalcorp.shared.systems.query.IQuerySystem
import org.basnalcorp.shared.systems.relations.IRelationDiscoverySystem
import org.basnalcorp.shared.systems.search.ISearchSystem
import org.basnalcorp.shared.systems.tfidf.ITfIdfSystem
import org.koin.core.module.Module
import org.koin.dsl.module

fun bootstrapModule(config: BootstrapConfig): Module = module {
    single { config }
}

fun appShellModule(): Module = module {
    single {
        val config = get<BootstrapConfig>()
        AppShellDependencies(
            notebookListStateHolder = get(),
            queryListStateHolder = get(),
            smartNotebookStateHolder = get(),
            noteDetailStateHolder = get(),
            fileExplorerStateHolder = get(),
            relatedNotesStateHolder = get(),
            chronicleCore = get(),
            chronicleFileSystem = get(),
            markdownNoteSystem = get(),
            configurationSystem = get<IConfigurationSystem>(),
            ocrSystem = get<IOcrSystem>(),
            tfIdfSystem = get<ITfIdfSystem>(),
            relationDiscoverySystem = get<IRelationDiscoverySystem>(),
            querySystem = get<IQuerySystem>(),
            searchSystem = get<ISearchSystem>(),
            notebookDeleteSystem = get<INotebookDeleteSystem>(),
            pageSurfaceSystem = get<IPageSurfaceSystem>(),
            notesRoot = config.notesRoot,
            storageRoot = config.storageRoot,
        )
    }
}
