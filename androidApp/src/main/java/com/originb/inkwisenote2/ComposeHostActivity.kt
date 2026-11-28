package com.originb.inkwisenote2

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.originb.inkwisenote2.nav.RouteStackCodec
import org.basnalcorp.shared.ui.theme.ThemeId
import org.basnalcorp.shared.ui.windowSizeClassFromWidth
import org.koin.java.KoinJavaComponent.get

/**
 * Single Compose Activity hosting shared RootNavGraph.
 * Nav stack and theme survive configuration changes via [RouteStackCodec].
 */
class ComposeHostActivity : ComponentActivity() {

    private var backStack by mutableStateOf<List<Route>>(listOf(Route.Home))
    private var themeId by mutableStateOf(ThemeId.Light)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shell = get<AppShellDependencies>(AppShellDependencies::class.java)
        val workScheduler = get<PlatformWorkScheduler>(PlatformWorkScheduler::class.java)

        val restored = RouteStackCodec.restoreStack(savedInstanceState)
        backStack = restored ?: intentToRouteStack(intent)
        themeId = RouteStackCodec.restoreTheme(savedInstanceState) ?: ThemeId.Light

        setContent {
            val androidContext = LocalContext.current
            val currentRoute = backStack.last()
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
                    fileExplorerStateHolder = shell.fileExplorerStateHolder,
                    relatedNotesStateHolder = shell.relatedNotesStateHolder,
                    onThemeToggle = { themeId = if (themeId == ThemeId.Light) ThemeId.Dark else ThemeId.Light },
                    onShowToast = { msg ->
                        runOnUiThread {
                            Toast.makeText(androidContext, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    chronicleCore = shell.chronicleCore,
                    markdownNoteSystem = shell.markdownNoteSystem,
                    chronicleFileSystem = shell.chronicleFileSystem,
                    notesRoot = shell.notesRoot,
                    storageRoot = shell.storageRoot,
                    configurationSystem = shell.configurationSystem,
                    ocrSystem = shell.ocrSystem,
                    tfIdfSystem = shell.tfIdfSystem,
                    relationDiscoverySystem = shell.relationDiscoverySystem,
                    querySystem = shell.querySystem,
                    searchSystem = shell.searchSystem,
                    notebookDeleteSystem = shell.notebookDeleteSystem,
                    pageSurfaceSystem = shell.pageSurfaceSystem,
                    onHandwrittenNoteSaved = { workScheduler.scheduleHandwrittenOcr(it) },
                    onNotebookRenamed = { oldId, newId, selectedNoteId ->
                        backStack = backStack.rewriteNotebookId(oldId, newId, selectedNoteId)
                        shell.notebookListStateHolder.refreshChronicleNotebooks()
                    },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        RouteStackCodec.save(outState, backStack, themeId)
    }

    private fun intentToRouteStack(intent: android.content.Intent): List<Route> {
        when (intent.getStringExtra(ComposeRouteExtras.ROUTE)) {
            ComposeRouteExtras.ROUTE_FILE_EXPLORER -> {
                val initialPath = intent.getStringExtra(ComposeRouteExtras.FILE_EXPLORER_INITIAL_PATH)
                return listOf(Route.Home, Route.FileExplorer(initialPath = initialPath))
            }
            ComposeRouteExtras.ROUTE_RELATED_NOTES -> {
                val notebookId = intent.getStringExtra(ComposeRouteExtras.NOTEBOOK_ID)?.takeIf { it.isNotBlank() }
                return if (notebookId != null) {
                    listOf(Route.Home, Route.RelatedNotes(notebookId = notebookId))
                } else {
                    listOf(Route.Home)
                }
            }
            ComposeRouteExtras.ROUTE_SMART_NOTEBOOK -> {
                return listOf(Route.Home)
            }
            else -> return listOf(Route.Home)
        }
    }
}
