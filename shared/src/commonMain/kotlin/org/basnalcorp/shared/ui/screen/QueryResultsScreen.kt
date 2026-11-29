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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.basnalcorp.shared.systems.query.IQuerySystem
import org.basnalcorp.shared.systems.query.QueryHit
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
fun QueryResultsScreen(
    context: LayoutContext,
    queryName: String,
    querySystem: IQuerySystem?,
    onNavigate: (Route) -> Unit,
    onBack: () -> Unit,
) {
    val hits = remember(queryName, querySystem) {
        querySystem?.evaluate(queryName)?.hits.orEmpty()
    }
    when (context.windowSizeClass) {
        WindowSizeClass.Compact,
        WindowSizeClass.Medium,
        WindowSizeClass.Expanded -> QueryResultsLayout(
            queryName = queryName,
            hits = hits,
            onNavigate = onNavigate,
            onBack = onBack,
        )
    }
}

@Composable
private fun QueryResultsLayout(
    queryName: String,
    hits: List<QueryHit>,
    onNavigate: (Route) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DesignTopAppBar(
                title = "Results: $queryName",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text(InkWiseGlyphs.Back, style = MaterialTheme.typography.bodyLarge)
                    }
                },
            )
        },
    ) { padding ->
        if (hits.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No matching notes",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(DesignSpacing.layoutPaddingMobile),
                verticalArrangement = Arrangement.spacedBy(DesignSpacing.sectionSpacing),
            ) {
                items(hits, key = { it.noteId }) { hit ->
                    DesignCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onNavigate(
                                Route.ChronicleNotebook(
                                    notebookId = hit.notebookId,
                                    selectedNoteId = hit.noteId,
                                )
                            )
                        },
                    ) {
                        Column {
                            Text(
                                text = hit.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = hit.notebookId,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${hit.matchedTermCount} matched term(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
