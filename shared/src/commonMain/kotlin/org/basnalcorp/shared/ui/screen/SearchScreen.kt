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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.basnalcorp.shared.systems.search.ISearchSystem
import org.basnalcorp.shared.systems.search.SearchNoteHit
import org.basnalcorp.shared.systems.search.SearchNotebookHit
import org.basnalcorp.shared.systems.search.SearchQueryResult
import org.basnalcorp.shared.systems.search.SearchResult
import org.basnalcorp.shared.systems.search.SearchSystem
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.component.DesignCard
import org.basnalcorp.shared.ui.component.DesignTextField
import org.basnalcorp.shared.ui.component.DesignTopAppBar
import org.basnalcorp.shared.ui.nav.Route
import org.basnalcorp.shared.ui.component.InkWiseGlyphs
import org.basnalcorp.shared.ui.theme.DesignColors
import org.basnalcorp.shared.ui.theme.DesignSpacing
import org.basnalcorp.shared.ui.theme.FigmaChromeTokens

@Composable
fun SearchScreen(
    context: LayoutContext,
    searchSystem: ISearchSystem?,
    onNavigate: (Route) -> Unit,
    onBack: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<SearchResult?>(null) }
    var hint by remember { mutableStateOf<String?>(null) }

    fun runSearch(raw: String) {
        query = raw
        val system = searchSystem
        if (system == null) {
            hint = "Search unavailable"
            result = null
            return
        }
        when (val outcome = system.search(raw)) {
            is SearchQueryResult.TooShort -> {
                result = null
                hint = if (raw.isBlank()) null else "Enter at least ${outcome.minLength} characters"
            }
            is SearchQueryResult.Ok -> {
                result = outcome.result
                hint = if (outcome.result.notebooks.isEmpty() && outcome.result.notes.isEmpty()) {
                    "No matches"
                } else {
                    null
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DesignTopAppBar(
                title = "Search",
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Text(InkWiseGlyphs.Back, style = MaterialTheme.typography.bodyLarge)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(DesignSpacing.layoutPaddingMobile),
            verticalArrangement = Arrangement.spacedBy(DesignSpacing.sectionSpacing),
        ) {
            DesignTextField(
                value = query,
                onValueChange = { runSearch(it) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "Search notes (min ${SearchSystem.MIN_QUERY_LENGTH} chars)",
            )
            when {
                hint != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(hint!!, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                result != null -> {
                    val current = result!!
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = DesignSpacing.layoutPaddingMobile),
                        verticalArrangement = Arrangement.spacedBy(DesignSpacing.sectionSpacing),
                    ) {
                        if (current.notebooks.isNotEmpty()) {
                            item {
                                Text("Notebooks", style = MaterialTheme.typography.titleMedium)
                            }
                            items(current.notebooks, key = { "nb-${it.notebookId}" }) { nb ->
                                NotebookSearchCard(nb) {
                                    onNavigate(Route.ChronicleNotebook(notebookId = nb.notebookId))
                                }
                            }
                        }
                        if (current.notes.isNotEmpty()) {
                            item {
                                Text("Notes", style = MaterialTheme.typography.titleMedium)
                            }
                            items(current.notes, key = { "note-${it.noteId}" }) { note ->
                                NoteSearchCard(note) {
                                    onNavigate(
                                        Route.ChronicleNotebook(
                                            notebookId = note.notebookId,
                                            selectedNoteId = note.noteId,
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            "Type to search indexed notes and notebook names",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotebookSearchCard(hit: SearchNotebookHit, onClick: () -> Unit) {
    DesignCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column {
            Text(hit.notebookId, style = MaterialTheme.typography.titleMedium)
            Text(
                "${hit.pageCount} page(s)",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NoteSearchCard(hit: SearchNoteHit, onClick: () -> Unit) {
    DesignCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Column {
            Text(hit.title, style = MaterialTheme.typography.titleMedium)
            Text(
                hit.notebookId,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                "${hit.matchedTermCount} matched term(s)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
