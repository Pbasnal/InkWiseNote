package org.basnalcorp.shared.ui.nav

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import org.basnalcorp.shared.state.FileExplorerStateHolder
import org.basnalcorp.shared.state.NoteDetailStateHolder
import org.basnalcorp.shared.state.NotebookListStateHolder
import org.basnalcorp.shared.state.QueryListStateHolder
import org.basnalcorp.shared.state.RelatedNotesStateHolder
import org.basnalcorp.shared.state.SmartNotebookStateHolder
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.screen.AdminScreen
import org.basnalcorp.shared.ui.screen.ChronicleHandwrittenNoteScreen
import org.basnalcorp.shared.ui.screen.ChronicleNoteDetailScreen
import org.basnalcorp.shared.ui.screen.ChronicleNotebookScreen
import org.basnalcorp.shared.ui.screen.ChronicleTestScreen
import org.basnalcorp.shared.ui.screen.FileExplorerScreen
import org.basnalcorp.shared.ui.screen.InitNoteScreen
import org.basnalcorp.shared.ui.screen.NotebookAppearanceSettingsScreen
import org.basnalcorp.shared.ui.screen.NotebookListScreen
import org.basnalcorp.shared.ui.screen.PageSurfaceScope
import org.basnalcorp.shared.ui.screen.PageSurfaceSettingsScreen
import org.basnalcorp.shared.ui.screen.QueryCreationScreen
import org.basnalcorp.shared.ui.screen.QueryListScreen
import org.basnalcorp.shared.ui.screen.QueryResultsScreen
import org.basnalcorp.shared.ui.screen.RelatedNotesScreen
import org.basnalcorp.shared.ui.screen.SearchScreen
import org.basnalcorp.shared.domain.AtomicNote
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.cascade.INotebookDeleteSystem
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.handwritten.HandwrittenNoteSaved
import org.basnalcorp.shared.systems.markdownnote.MarkdownNoteSystem
import org.basnalcorp.shared.systems.ocr.IOcrSystem
import org.basnalcorp.shared.systems.pagesurface.IPageSurfaceSystem
import org.basnalcorp.shared.systems.query.IQuerySystem
import org.basnalcorp.shared.systems.relations.IRelationDiscoverySystem
import org.basnalcorp.shared.systems.search.ISearchSystem
import org.basnalcorp.shared.systems.tfidf.ITfIdfSystem
import org.basnalcorp.shared.ui.theme.ThemeId
import org.basnalcorp.shared.ui.theme.ThemeRegistry

/**
 * Root navigation graph (Phase 7.1/7.2): applies theme and renders current screen by [Route].
 * Host provides [context], [currentRoute], [onNavigate], [onBack], and optional state holders.
 */
@Composable
fun RootNavGraph(
    context: LayoutContext,
    currentRoute: Route,
    onNavigate: (Route) -> Unit,
    onBack: () -> Unit,
    themeId: ThemeId = ThemeId.Light,
    notebookListStateHolder: NotebookListStateHolder? = null,
    queryListStateHolder: QueryListStateHolder? = null,
    smartNotebookStateHolder: SmartNotebookStateHolder? = null,
    noteDetailStateHolder: NoteDetailStateHolder? = null,
    fileExplorerStateHolder: FileExplorerStateHolder? = null,
    relatedNotesStateHolder: RelatedNotesStateHolder? = null,
    onThemeToggle: (() -> Unit)? = null,
    onShowToast: ((String) -> Unit)? = null,
    handwrittenNoteContent: (@Composable (Modifier, AtomicNote, Long) -> Unit)? = null,
    chronicleCore: ChronicleCore? = null,
    markdownNoteSystem: MarkdownNoteSystem? = null,
    chronicleFileSystem: ChronicleFileSystem? = null,
    notesRoot: String? = null,
    storageRoot: String? = null,
    configurationSystem: IConfigurationSystem? = null,
    ocrSystem: IOcrSystem? = null,
    tfIdfSystem: ITfIdfSystem? = null,
    relationDiscoverySystem: IRelationDiscoverySystem? = null,
    querySystem: IQuerySystem? = null,
    searchSystem: ISearchSystem? = null,
    notebookDeleteSystem: INotebookDeleteSystem? = null,
    pageSurfaceSystem: IPageSurfaceSystem? = null,
    onHandwrittenNoteSaved: ((HandwrittenNoteSaved) -> Unit)? = null,
    onNotebookRenamed: ((oldId: String, newId: String, selectedNoteId: Long?) -> Unit)? = null,
) {
    val theme = ThemeRegistry.get(themeId)
    MaterialTheme(colorScheme = theme.colorScheme, typography = theme.typography) {
        when (val route = currentRoute) {
            is Route.Home -> NotebookListScreen(
                context = context,
                stateHolder = notebookListStateHolder,
                chronicleCore = chronicleCore,
                configurationSystem = configurationSystem,
                notebookDeleteSystem = notebookDeleteSystem,
                onNavigate = onNavigate,
                onThemeToggle = onThemeToggle,
                onShowToast = onShowToast
            )
            is Route.Search -> SearchScreen(
                context = context,
                searchSystem = searchSystem,
                onNavigate = onNavigate,
                onBack = onBack,
            )
            is Route.QueryList -> QueryListScreen(
                context = context,
                stateHolder = queryListStateHolder,
                onNavigate = onNavigate,
                onBack = onBack
            )
            is Route.QueryResults -> QueryResultsScreen(
                context = context,
                queryName = route.queryName,
                querySystem = querySystem,
                onNavigate = onNavigate,
                onBack = onBack
            )
            is Route.QueryCreation -> QueryCreationScreen(
                context = context,
                querySystem = querySystem,
                onNavigate = onNavigate,
                onBack = onBack,
                onShowToast = onShowToast,
            )
            is Route.InitNote -> {
                if (route.chronicleNotebookId != null) {
                    InitNoteScreen(
                        context = context,
                        workingPath = route.workingPath,
                        chronicleNotebookId = route.chronicleNotebookId,
                        stateHolder = smartNotebookStateHolder,
                        noteDetailStateHolder = noteDetailStateHolder,
                        chronicleCore = chronicleCore,
                        markdownNoteSystem = markdownNoteSystem,
                        onNavigate = onNavigate,
                        onBack = onBack,
                        onShowToast = onShowToast
                    )
                } else {
                    LegacyRouteClosed(
                        message = "Legacy note create is retired — use Chronicle notebooks",
                        onShowToast = onShowToast,
                        onBack = onBack,
                    )
                }
            }
            is Route.SmartNotebook -> LegacyRouteClosed(
                message = "Legacy SmartNotebook is retired — use Chronicle notebooks",
                onShowToast = onShowToast,
                onBack = onBack,
            )
            is Route.NoteDetail -> LegacyRouteClosed(
                message = "Legacy note detail is retired — use Chronicle notebooks",
                onShowToast = onShowToast,
                onBack = onBack,
            )
            is Route.NotebookLibraryAppearance -> NotebookAppearanceSettingsScreen(
                context = context,
                notebookId = null,
                chronicleCore = chronicleCore,
                configurationSystem = configurationSystem,
                onBack = onBack,
                onShowToast = onShowToast,
            )
            is Route.ChronicleNotebookAppearance -> NotebookAppearanceSettingsScreen(
                context = context,
                notebookId = route.notebookId,
                chronicleCore = chronicleCore,
                configurationSystem = configurationSystem,
                onBack = onBack,
                onShowToast = onShowToast,
                onAppearanceSaved = { notebookListStateHolder?.refreshChronicleNotebooks() },
            )
            is Route.NotebookLibraryPageSurface -> PageSurfaceSettingsScreen(
                context = context,
                scopeKind = PageSurfaceScope.Library,
                notebookId = null,
                pageSurfaceSystem = pageSurfaceSystem,
                onBack = onBack,
                onShowToast = onShowToast,
            )
            is Route.ChronicleNotebookPageSurface -> PageSurfaceSettingsScreen(
                context = context,
                scopeKind = PageSurfaceScope.Notebook,
                notebookId = route.notebookId,
                pageSurfaceSystem = pageSurfaceSystem,
                onBack = onBack,
                onShowToast = onShowToast,
            )
            is Route.Admin -> AdminScreen(context = context, onNavigate = onNavigate, onBack = onBack)
            is Route.FileExplorer -> FileExplorerScreen(
                context = context,
                stateHolder = fileExplorerStateHolder,
                initialPath = route.initialPath,
                onNavigate = onNavigate,
                onBack = onBack
            )
            is Route.RelatedNotes -> RelatedNotesScreen(
                context = context,
                stateHolder = relatedNotesStateHolder,
                notebookId = route.notebookId,
                onNavigate = onNavigate,
                onBack = onBack
            )
            is Route.ChronicleTest -> ChronicleTestScreen(
                context = context,
                chronicleCore = chronicleCore,
                onBack = onBack,
                onNavigate = onNavigate,
                onShowToast = onShowToast
            )
            is Route.ChronicleNotebook -> ChronicleNotebookScreen(
                context = context,
                notebookId = route.notebookId,
                selectedNoteId = route.selectedNoteId,
                chronicleCore = chronicleCore,
                chronicleFileSystem = chronicleFileSystem,
                notesRoot = notesRoot,
                storageRoot = storageRoot,
                configurationSystem = configurationSystem,
                ocrSystem = ocrSystem,
                tfIdfSystem = tfIdfSystem,
                relationDiscoverySystem = relationDiscoverySystem,
                notebookDeleteSystem = notebookDeleteSystem,
                pageSurfaceSystem = pageSurfaceSystem,
                onBack = onBack,
                onNavigate = onNavigate,
                onShowToast = onShowToast,
                onHandwrittenNoteSaved = onHandwrittenNoteSaved,
                onNotebookRenamed = onNotebookRenamed,
            )
            is Route.ChronicleNoteDetail -> ChronicleNoteDetailScreen(
                context = context,
                notebookId = route.notebookId,
                noteId = route.noteId,
                markdownNoteSystem = markdownNoteSystem,
                onBack = onBack,
                onNavigate = onNavigate,
                onShowToast = onShowToast
            )
            is Route.ChronicleHandwrittenNoteDetail -> ChronicleHandwrittenNoteScreen(
                context = context,
                notebookId = route.notebookId,
                noteId = route.noteId,
                chronicleCore = chronicleCore,
                chronicleFileSystem = chronicleFileSystem,
                notesRoot = notesRoot,
                storageRoot = storageRoot,
                configurationSystem = configurationSystem,
                ocrSystem = ocrSystem,
                tfIdfSystem = tfIdfSystem,
                relationDiscoverySystem = relationDiscoverySystem,
                pageSurfaceSystem = pageSurfaceSystem,
                onBack = onBack,
                onNavigate = onNavigate,
                onShowToast = onShowToast,
                onHandwrittenNoteSaved = onHandwrittenNoteSaved
            )
        }
    }
}

@Composable
private fun LegacyRouteClosed(
    message: String,
    onShowToast: ((String) -> Unit)?,
    onBack: () -> Unit,
) {
    LaunchedEffect(message) {
        onShowToast?.invoke(message)
        onBack()
    }
}
