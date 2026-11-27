package org.basnalcorp.shared.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.domain.SmartNotebook
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNotebook
import org.basnalcorp.shared.ui.component.archival.BoundNotebookCoverCard
import org.basnalcorp.shared.ui.theme.DesignSpacing

/**
 * Displays a single-column scrollable list of Chronicle notebooks.
 */
@Composable
fun ChronicleNotebookListColumn(
    notebooks: List<ChronicleNotebook>,
    onNotebookClick: (ChronicleNotebook) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(DesignSpacing.layoutPaddingMobile),
    onNotebookRename: ((ChronicleNotebook, String) -> Unit)? = null,
    onNotebookRelatedClick: ((ChronicleNotebook) -> Unit)? = null,
    onNotebookDeleteClick: ((ChronicleNotebook) -> Unit)? = null,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(DesignSpacing.sectionSpacing)
    ) {
        items(notebooks, key = { it.notebookId }) { notebook ->
            val title = notebook.notebookId.ifBlank { "Untitled" }
            BoundNotebookCoverCard(
                title = title,
                pageCount = notebook.noteIds.size,
                appearance = notebook.appearance,
                onClick = { onNotebookClick(notebook) },
                modifier = Modifier.fillMaxWidth(),
                onRename = onNotebookRename?.let { rename ->
                    { newName -> rename(notebook, newName) }
                },
                onRelatedClick = onNotebookRelatedClick?.let { related ->
                    { related(notebook) }
                },
                onDeleteClick = onNotebookDeleteClick?.let { delete ->
                    { delete(notebook) }
                },
            )
        }
    }
}

/**
 * Displays an adaptive multi-column grid of Chronicle notebooks.
 */
@Composable
fun ChronicleNotebookGrid(
    notebooks: List<ChronicleNotebook>,
    onNotebookClick: (ChronicleNotebook) -> Unit,
    modifier: Modifier = Modifier,
    minColumnSize: Dp = 185.dp,
    contentPadding: PaddingValues = PaddingValues(DesignSpacing.layoutPaddingMobile),
    onNotebookRename: ((ChronicleNotebook, String) -> Unit)? = null,
    onNotebookRelatedClick: ((ChronicleNotebook) -> Unit)? = null,
    onNotebookDeleteClick: ((ChronicleNotebook) -> Unit)? = null,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minColumnSize),
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        items(notebooks, key = { nb -> nb.notebookId }) { notebook ->
            val title = notebook.notebookId.ifBlank { "Untitled" }
            BoundNotebookCoverCard(
                title = title,
                pageCount = notebook.noteIds.size,
                appearance = notebook.appearance,
                onClick = { onNotebookClick(notebook) },
                modifier = Modifier.fillMaxWidth(),
                onRename = onNotebookRename?.let { rename ->
                    { newName -> rename(notebook, newName) }
                },
                onRelatedClick = onNotebookRelatedClick?.let { related ->
                    { related(notebook) }
                },
                onDeleteClick = onNotebookDeleteClick?.let { delete ->
                    { delete(notebook) }
                },
            )
        }
    }
}

/**
 * Displays a single-column scrollable list of legacy SmartNotebooks.
 */
@Composable
fun SmartNotebookListColumn(
    notebooks: List<SmartNotebook>,
    onNotebookClick: (SmartNotebook) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(DesignSpacing.layoutPaddingMobile)
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(DesignSpacing.sectionSpacing)
    ) {
        items(notebooks, key = { it.smartBook.bookId }) { notebook ->
            NotebookCard(
                notebook = notebook,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onNotebookClick(notebook) }
            )
        }
    }
}

/**
 * Displays an adaptive multi-column grid of legacy SmartNotebooks.
 */
@Composable
fun SmartNotebookGrid(
    notebooks: List<SmartNotebook>,
    onNotebookClick: (SmartNotebook) -> Unit,
    modifier: Modifier = Modifier,
    minColumnSize: Dp = 280.dp,
    contentPadding: PaddingValues = PaddingValues(DesignSpacing.layoutPaddingMobile)
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minColumnSize),
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(DesignSpacing.sectionSpacing),
        verticalArrangement = Arrangement.spacedBy(DesignSpacing.sectionSpacing)
    ) {
        items(notebooks, key = { it.smartBook.bookId }) { notebook ->
            NotebookCard(
                notebook = notebook,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onNotebookClick(notebook) }
            )
        }
    }
}
