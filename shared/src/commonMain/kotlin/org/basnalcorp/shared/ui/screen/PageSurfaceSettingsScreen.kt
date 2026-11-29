package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import org.basnalcorp.shared.systems.handwritten.HandwrittenNoteController
import org.basnalcorp.shared.systems.pagesurface.IPageSurfaceSystem
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.component.DesignTopAppBar
import org.basnalcorp.shared.ui.component.GhostButton
import org.basnalcorp.shared.ui.component.PageSurfaceEditor
import org.basnalcorp.shared.ui.theme.DesignSpacing

@Composable
fun PageSurfaceSettingsScreen(
    context: LayoutContext,
    scopeKind: PageSurfaceScope,
    notebookId: String?,
    pageSurfaceSystem: IPageSurfaceSystem?,
    handwrittenController: HandwrittenNoteController? = null,
    onBack: () -> Unit,
    onShowToast: ((String) -> Unit)? = null,
) {
    if (pageSurfaceSystem == null) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                DesignTopAppBar(
                    title = "Page surface",
                    navigationIcon = { GhostButton(text = "← Back", onClick = onBack) },
                )
            },
        ) { padding ->
            GhostButton(
                text = "Page surface unavailable",
                onClick = onBack,
                modifier = Modifier.padding(padding).padding(DesignSpacing.layoutPaddingMobile),
            )
        }
        return
    }

    val scope = rememberCoroutineScope()
    val controller = remember(scopeKind, notebookId, pageSurfaceSystem, handwrittenController) {
        PageSurfaceSettingsController(
            scopeKind = scopeKind,
            notebookId = notebookId,
            pageSurfaceSystem = pageSurfaceSystem,
            handwrittenController = handwrittenController,
            coroutineScope = scope,
            onShowToast = onShowToast,
        )
    }

    LaunchedEffect(controller) {
        controller.load()
    }

    val draft by controller.draft.collectAsState()
    val isSaving by controller.isSaving.collectAsState()
    val importPath by controller.importPath.collectAsState()

    val title = when (scopeKind) {
        PageSurfaceScope.Library -> "Default page surface"
        PageSurfaceScope.Notebook -> "Notebook page style"
        PageSurfaceScope.Page -> "This page style"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DesignTopAppBar(
                title = title,
                navigationIcon = {
                    GhostButton(text = "← Back", onClick = onBack)
                },
            )
        },
    ) { padding ->
        PageSurfaceEditor(
            scopeKind = scopeKind,
            draft = draft,
            importPath = importPath,
            isSaving = isSaving,
            onPattern = controller::setPattern,
            onTexture = controller::setTexture,
            onPaperColor = controller::setPaperColor,
            onImportPathChange = controller::setImportPath,
            onImportCustom = controller::importCustomTexture,
            onClearCustom = controller::clearCustomTexture,
            onResetInherit = controller::resetToInherit,
            onSave = controller::save,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(DesignSpacing.layoutPaddingMobile)
                .verticalScroll(rememberScrollState())
                .fillMaxWidth(),
        )
    }
}
