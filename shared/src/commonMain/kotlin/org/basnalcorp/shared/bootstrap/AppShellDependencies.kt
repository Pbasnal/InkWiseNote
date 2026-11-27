package org.basnalcorp.shared.bootstrap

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
import org.basnalcorp.shared.systems.cascade.INotebookDeleteSystem
import org.basnalcorp.shared.systems.ocr.IOcrSystem
import org.basnalcorp.shared.systems.pagesurface.IPageSurfaceSystem
import org.basnalcorp.shared.systems.query.IQuerySystem
import org.basnalcorp.shared.systems.relations.IRelationDiscoverySystem
import org.basnalcorp.shared.systems.search.ISearchSystem
import org.basnalcorp.shared.systems.tfidf.ITfIdfSystem

/**
 * Facade for UI hosts so Activities/Windows do not manually resolve each Koin dependency.
 */
data class AppShellDependencies(
    val notebookListStateHolder: NotebookListStateHolder,
    val queryListStateHolder: QueryListStateHolder,
    val smartNotebookStateHolder: SmartNotebookStateHolder,
    val noteDetailStateHolder: NoteDetailStateHolder,
    val fileExplorerStateHolder: FileExplorerStateHolder,
    val relatedNotesStateHolder: RelatedNotesStateHolder,
    val chronicleCore: ChronicleCore,
    val chronicleFileSystem: ChronicleFileSystem,
    val markdownNoteSystem: MarkdownNoteSystem,
    val configurationSystem: IConfigurationSystem,
    val ocrSystem: IOcrSystem,
    val tfIdfSystem: ITfIdfSystem,
    val relationDiscoverySystem: IRelationDiscoverySystem,
    val querySystem: IQuerySystem,
    val searchSystem: ISearchSystem,
    val notebookDeleteSystem: INotebookDeleteSystem,
    val pageSurfaceSystem: IPageSurfaceSystem,
    val notesRoot: String,
    val storageRoot: String,
)
