package org.basnalcorp.shared.di

import org.basnalcorp.shared.bootstrap.AppShellDependencies
import org.basnalcorp.shared.bootstrap.BootstrapConfig
import org.basnalcorp.shared.state.FileExplorerStateHolder
import org.basnalcorp.shared.state.NotebookListStateHolder
import org.basnalcorp.shared.state.QueryListStateHolder
import org.basnalcorp.shared.state.RelatedNotesStateHolder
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
        // #region agent log
        val t0 = kotlin.time.TimeSource.Monotonic.markNow()
        fun elapsedMs(): String = t0.elapsedNow().inWholeMilliseconds.toString()
        org.basnalcorp.shared.systems.handwritten.agentDebugLog(
            hypothesisId = "H_activityShell",
            location = "appShellModule.AppShellDependencies",
            message = "AppShellDependencies factory begin",
            data = mapOf("phase" to "shell_begin"),
        )
        // #endregion
        val config = get<BootstrapConfig>()
        val notebookListStateHolder = get<NotebookListStateHolder>()
        // #region agent log
        org.basnalcorp.shared.systems.handwritten.agentDebugLog(
            hypothesisId = "H_activityShell",
            location = "appShellModule.AppShellDependencies",
            message = "NotebookListStateHolder resolved",
            data = mapOf("phase" to "shell_notebook_list", "ms" to elapsedMs()),
        )
        // #endregion
        val configurationSystem = get<IConfigurationSystem>()
        // #region agent log
        org.basnalcorp.shared.systems.handwritten.agentDebugLog(
            hypothesisId = "H_activityShell",
            location = "appShellModule.AppShellDependencies",
            message = "ConfigurationSystem resolved",
            data = mapOf("phase" to "shell_config", "ms" to elapsedMs()),
        )
        // #endregion
        val pageSurfaceSystem = get<IPageSurfaceSystem>()
        // #region agent log
        org.basnalcorp.shared.systems.handwritten.agentDebugLog(
            hypothesisId = "H_activityShell",
            location = "appShellModule.AppShellDependencies",
            message = "PageSurfaceSystem resolved",
            data = mapOf("phase" to "shell_page_surface", "ms" to elapsedMs()),
        )
        // #endregion
        AppShellDependencies(
            notebookListStateHolder = notebookListStateHolder,
            queryListStateHolder = get(),
            fileExplorerStateHolder = get(),
            relatedNotesStateHolder = get(),
            chronicleCore = get(),
            chronicleFileSystem = get(),
            markdownNoteSystem = get(),
            configurationSystem = configurationSystem,
            ocrSystem = get<IOcrSystem>(),
            tfIdfSystem = get<ITfIdfSystem>(),
            relationDiscoverySystem = get<IRelationDiscoverySystem>(),
            querySystem = get<IQuerySystem>(),
            searchSystem = get<ISearchSystem>(),
            notebookDeleteSystem = get<INotebookDeleteSystem>(),
            pageSurfaceSystem = pageSurfaceSystem,
            notesRoot = config.notesRoot,
            storageRoot = config.storageRoot,
        ).also {
            // #region agent log
            org.basnalcorp.shared.systems.handwritten.agentDebugLog(
                hypothesisId = "H_activityShell",
                location = "appShellModule.AppShellDependencies",
                message = "AppShellDependencies factory done",
                data = mapOf("phase" to "shell_done", "ms" to elapsedMs()),
            )
            // #endregion
        }
    }
}
