package com.originb.inkwisenote2

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import org.basnalcorp.shared.bootstrap.AppShellDependencies
import org.basnalcorp.shared.config.PlatformWorkScheduler
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.Platform
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.nav.RootNavGraph
import org.basnalcorp.shared.ui.nav.rewriteNotebookId
import com.originb.inkwisenote2.common.ComposeRouteExtras
import com.originb.inkwisenote2.compose.HandwrittenNoteContentAndroid
import org.basnalcorp.shared.ui.theme.ThemeId
import org.basnalcorp.shared.ui.windowSizeClassFromWidth
import org.koin.java.KoinJavaComponent.get

/**
 * Single Compose Activity hosting shared RootNavGraph (Phase 5.4 / 6.2).
 * Phase 7.2: Back stack in state; onBack pops; all navigation via onNavigate.
 */
class ComposeHostActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shell = get<AppShellDependencies>(AppShellDependencies::class.java)
        val workScheduler = get<PlatformWorkScheduler>(PlatformWorkScheduler::class.java)
        val initialStack = intentToRouteStack(intent)
        setContent {
            val androidContext = LocalContext.current
            var backStack by remember { mutableStateOf(initialStack) }
            val currentRoute = backStack.last()
            var themeId by remember { mutableStateOf(ThemeId.Light) }
            BackHandler(enabled = backStack.size > 1) {
                backStack = backStack.dropLast(1)
            }
            BoxWithConstraints {
                val context = LayoutContext(
                    platform = Platform.Android,
                    windowSizeClass = windowSizeClassFromWidth(maxWidth)
                )
                RootNavGraph(
                    context = context,
                    currentRoute = currentRoute,
                    onNavigate = { backStack = backStack + it },
                    onBack = { if (backStack.size > 1) backStack = backStack.dropLast(1) },
                    themeId = themeId,
                    notebookListStateHolder = shell.notebookListStateHolder,
                    queryListStateHolder = shell.queryListStateHolder,
                    smartNotebookStateHolder = shell.smartNotebookStateHolder,
                    noteDetailStateHolder = shell.noteDetailStateHolder,
                    fileExplorerStateHolder = shell.fileExplorerStateHolder,
                    relatedNotesStateHolder = shell.relatedNotesStateHolder,
                    onThemeToggle = { themeId = if (themeId == ThemeId.Light) ThemeId.Dark else ThemeId.Light },
                    onShowToast = { msg -> Toast.makeText(androidContext, msg, Toast.LENGTH_SHORT).show() },
                    handwrittenNoteContent = { modifier, atomicNote, bookId ->
                        HandwrittenNoteContentAndroid(
                            modifier = modifier,
                            note = atomicNote,
                            bookId = bookId
                        )
                    },
                    chronicleCore = shell.chronicleCore,
                    markdownNoteSystem = shell.markdownNoteSystem,
                    chronicleFileSystem = shell.chronicleFileSystem,
                    notesRoot = shell.notesRoot,
                    configurationSystem = shell.configurationSystem,
                    ocrSystem = shell.ocrSystem,
                    tfIdfSystem = shell.tfIdfSystem,
                    onHandwrittenNoteSaved = { workScheduler.scheduleHandwrittenOcr(it) },
                    onNotebookRenamed = { oldId, newId, selectedNoteId ->
                        backStack = backStack.rewriteNotebookId(oldId, newId, selectedNoteId)
                        shell.notebookListStateHolder.refreshChronicleNotebooks()
                    },
                )
            }
        }
    }

    private fun intentToRouteStack(intent: android.content.Intent): List<Route> {
        when (intent.getStringExtra(ComposeRouteExtras.ROUTE)) {
            ComposeRouteExtras.ROUTE_FILE_EXPLORER -> {
                val initialPath = intent.getStringExtra(ComposeRouteExtras.FILE_EXPLORER_INITIAL_PATH)
                return listOf(Route.Home, Route.FileExplorer(initialPath = initialPath))
            }
            ComposeRouteExtras.ROUTE_RELATED_NOTES -> {
                val bookId = intent.getLongExtra(ComposeRouteExtras.BOOK_ID, -1L)
                return listOf(Route.Home, Route.RelatedNotes(bookId = if (bookId != -1L) bookId else 0L))
            }
            ComposeRouteExtras.ROUTE_SMART_NOTEBOOK -> {
                val bookId = intent.getLongExtra(ComposeRouteExtras.BOOK_ID, -1L)
                val workingPath = intent.getStringExtra(ComposeRouteExtras.WORKING_PATH)
                if (bookId == -1L && workingPath != null) {
                    return listOf(Route.Home, Route.InitNote(workingPath = workingPath))
                }
                val route = Route.SmartNotebook(
                    bookId = if (bookId != -1L) bookId else null,
                    workingPath = workingPath,
                    bookTitle = intent.getStringExtra(ComposeRouteExtras.BOOK_TITLE),
                    noteIds = intent.getStringExtra(ComposeRouteExtras.NOTE_IDS),
                    selectedNoteId = intent.getLongExtra(ComposeRouteExtras.SELECTED_NOTE_ID, -1L).takeIf { it != -1L }
                )
                return listOf(Route.Home, route)
            }
            else -> return listOf(Route.Home)
        }
    }
}
