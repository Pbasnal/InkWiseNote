package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.flowOf
import org.basnalcorp.shared.state.RelatedNotebookItem
import org.basnalcorp.shared.state.RelatedNotesStateHolder
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.WindowSizeClass
import org.basnalcorp.shared.ui.component.DesignCard
import org.basnalcorp.shared.ui.component.DesignTopAppBar
import org.basnalcorp.shared.ui.component.InkWiseGlyphs
import org.basnalcorp.shared.ui.theme.FigmaChromeTokens
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.theme.DesignColors
import org.basnalcorp.shared.ui.theme.DesignSpacing

@Composable
fun RelatedNotesScreen(
    context: LayoutContext,
    stateHolder: RelatedNotesStateHolder?,
    notebookId: String,
    onNavigate: (Route) -> Unit,
    onBack: () -> Unit,
) {
    LaunchedEffect(notebookId) {
        stateHolder?.load(notebookId)
    }
    val related by (stateHolder?.related ?: flowOf(emptyList())).collectAsState(initial = emptyList())
    val isLoading by (stateHolder?.isLoading ?: flowOf(false)).collectAsState(initial = false)

    when (context.windowSizeClass) {
        WindowSizeClass.Compact,
        WindowSizeClass.Medium,
        WindowSizeClass.Expanded -> RelatedNotesLayout(
            related = related,
            isLoading = isLoading,
            onNavigate = onNavigate,
            onBack = onBack,
        )
    }
}

@Composable
private fun RelatedNotesLayout(
    related: List<RelatedNotebookItem>,
    isLoading: Boolean,
    onNavigate: (Route) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DesignTopAppBar(
                title = "Related notebooks",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text(InkWiseGlyphs.Back, style = MaterialTheme.typography.bodyLarge)
                    }
                },
            )
        },
    ) { padding ->
        if (isLoading && related.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else if (related.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No related notebooks",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(DesignSpacing.layoutPaddingMobile),
                verticalArrangement = Arrangement.spacedBy(DesignSpacing.sectionSpacing),
            ) {
                items(related, key = { it.notebookId }) { item ->
                    RelatedNotebookCard(
                        item = item,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onNavigate(Route.ChronicleNotebook(notebookId = item.notebookId))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun RelatedNotebookCard(
    item: RelatedNotebookItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    DesignCard(modifier = modifier, onClick = onClick) {
        Column {
            Text(
                text = item.notebookId.ifBlank { "Untitled" },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${item.pageCount} page(s)",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
