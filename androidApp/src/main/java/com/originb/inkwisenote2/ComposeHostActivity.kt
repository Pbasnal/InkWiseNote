package com.originb.inkwisenote2

import android.os.Bundle
import android.os.SystemClock
import android.view.Choreographer
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.basnalcorp.shared.ui.theme.loadThemeId
import org.basnalcorp.shared.ui.theme.saveThemeId
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import org.basnalcorp.shared.bootstrap.AppShellDependencies
import org.basnalcorp.shared.config.PlatformWorkScheduler
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.Platform
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.nav.RootNavGraph
import org.basnalcorp.shared.ui.nav.rewriteNotebookId
import com.originb.inkwisenote2.common.ComposeRouteExtras
import com.originb.inkwisenote2.debug.BootPerfLog
import com.originb.inkwisenote2.nav.RouteStackCodec
import org.basnalcorp.shared.ui.theme.ThemeId
import org.basnalcorp.shared.ui.windowSizeClassFromWidth
import org.koin.java.KoinJavaComponent.get
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Single Compose Activity hosting shared RootNavGraph.
 * Nav stack and theme survive configuration changes via [RouteStackCodec].
 */
class ComposeHostActivity : ComponentActivity() {

    private var backStack by mutableStateOf<List<Route>>(listOf(Route.Home))
    private var themeId by mutableStateOf(ThemeId.Light)
    private val reportedFullyDrawn = AtomicBoolean(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // #region agent log
        val t0 = SystemClock.elapsedRealtime()
        BootPerfLog.log(
            hypothesisId = "H_activityShell",
            location = "ComposeHostActivity.onCreate",
            message = "activity onCreate start",
            data = mapOf("phase" to "activity_begin"),
        )
        // #endregion
        val shell = get<AppShellDependencies>(AppShellDependencies::class.java)
        // #region agent log
        val tShell = SystemClock.elapsedRealtime()
        BootPerfLog.log(
            hypothesisId = "H_activityShell",
            location = "ComposeHostActivity.onCreate",
            message = "AppShellDependencies resolved",
            data = mapOf(
                "phase" to "activity_shell",
                "ms" to (tShell - t0).toString(),
            ),
        )
        // #endregion
        val workScheduler = get<PlatformWorkScheduler>(PlatformWorkScheduler::class.java)

        val restored = RouteStackCodec.restoreStack(savedInstanceState)
        backStack = restored ?: intentToRouteStack(intent)
        themeId = RouteStackCodec.restoreTheme(savedInstanceState) ?: ThemeId.Light
        if (savedInstanceState == null) {
            themeId = shell.configurationSystem.loadThemeId(themeId)
        }
        // #region agent log
        val tBeforeSetContent = SystemClock.elapsedRealtime()
        BootPerfLog.log(
            hypothesisId = "H_composeFirst",
            location = "ComposeHostActivity.onCreate",
            message = "about to setContent",
            data = mapOf(
                "phase" to "before_setContent",
                "ms" to (tBeforeSetContent - t0).toString(),
            ),
        )
        // #endregion

        setContent {
            // #region agent log
            LaunchedEffect(Unit) {
                BootPerfLog.log(
                    hypothesisId = "H_composeFirst",
                    location = "ComposeHostActivity.setContent",
                    message = "first composition LaunchedEffect",
                    data = mapOf("phase" to "compose_first_effect"),
                )
                Choreographer.getInstance().postFrameCallback {
                    BootPerfLog.log(
                        hypothesisId = "H_composeFirst",
                        location = "ComposeHostActivity.setContent",
                        message = "first Choreographer frame after composition",
                        data = mapOf("phase" to "compose_first_frame"),
                    )
                }
            }
            // #endregion
            val listUi by shell.notebookListStateHolder.uiState.collectAsState()
            LaunchedEffect(listUi.isLoading) {
                if (!listUi.isLoading && reportedFullyDrawn.compareAndSet(false, true)) {
                    reportFullyDrawn()
                    // #region agent log
                    BootPerfLog.log(
                        hypothesisId = "H_composeFirst",
                        location = "ComposeHostActivity.reportFullyDrawn",
                        message = "reportFullyDrawn after notebook list ready",
                        data = mapOf("phase" to "ttfd"),
                    )
                    // #endregion
                }
            }
            val androidContext = LocalContext.current
            val scope = rememberCoroutineScope()
            val currentRoute = backStack.last()
            BackHandler(enabled = backStack.size > 1) {
                backStack = backStack.dropLast(1)
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { testTagsAsResourceId = true }
                    .testTag("home_root"),
            ) {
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
                    onThemeToggle = {
                        val next = if (themeId == ThemeId.Light) ThemeId.Dark else ThemeId.Light
                        themeId = next
                        scope.launch(Dispatchers.Default) {
                            shell.configurationSystem.saveThemeId(next)
                        }
                    },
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
        // #region agent log
        BootPerfLog.log(
            hypothesisId = "H_composeFirst",
            location = "ComposeHostActivity.onCreate",
            message = "setContent returned (composition scheduled)",
            data = mapOf(
                "phase" to "after_setContent",
                "ms" to (SystemClock.elapsedRealtime() - t0).toString(),
            ),
        )
        // #endregion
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
