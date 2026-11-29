package com.originb.inkwisenote2.desktop

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.basnalcorp.shared.ui.theme.loadThemeId
import org.basnalcorp.shared.ui.theme.saveThemeId
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import org.basnalcorp.shared.bootstrap.AppShellDependencies
import org.basnalcorp.shared.bootstrap.BootstrapConfig
import org.basnalcorp.shared.bootstrap.InkWiseBootstrap
import org.basnalcorp.shared.di.appShellModule
import org.basnalcorp.shared.di.configModule
import org.basnalcorp.shared.di.sharedModule
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.Platform
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.nav.RootNavGraph
import org.basnalcorp.shared.ui.nav.rewriteNotebookId
import org.basnalcorp.shared.ui.theme.ThemeId
import org.basnalcorp.shared.ui.windowSizeClassFromWidth
import org.koin.java.KoinJavaComponent.get

/**
 * Phase 6.3 / 8.1: Desktop runs shared RootNavGraph with full data (Koin + jvmMain actuals).
 */
fun main() {
    InkWiseBootstrap.start(BootstrapConfig.desktop()) {
        modules(desktopActualsModule, sharedModule(), configModule(), appShellModule())
    }
    application {
        val shell = get<AppShellDependencies>(AppShellDependencies::class.java)
        Window(
            onCloseRequest = ::exitApplication,
            title = "InkWiseNote"
        ) {
            var backStack by remember { mutableStateOf(listOf<Route>(Route.Home)) }
            val currentRoute = backStack.last()
            var themeId by remember { mutableStateOf(ThemeId.Light) }
            val scope = rememberCoroutineScope()
            LaunchedEffect(shell.configurationSystem) {
                val loaded = withContext(Dispatchers.Default) {
                    shell.configurationSystem.loadThemeId()
                }
                themeId = loaded
            }
            BoxWithConstraints {
                val context = LayoutContext(
                    platform = Platform.Desktop,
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
                    onShowToast = { msg -> println(msg) },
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
                    onNotebookRenamed = { oldId, newId, selectedNoteId ->
                        backStack = backStack.rewriteNotebookId(oldId, newId, selectedNoteId)
                        shell.notebookListStateHolder.refreshChronicleNotebooks()
                    },
                )
            }
        }
    }
}
