package org.basnalcorp.shared.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.basnalcorp.shared.domain.SmartNotebook
import org.basnalcorp.shared.systems.chroniclecore.ChronicleNotebook

/**
 * Reusable notebook card component based on [DesignCard].
 */
@Composable
fun NotebookCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    DesignCard(modifier = modifier, onClick = onClick) {
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Overload for [ChronicleNotebook].
 */
@Composable
fun NotebookCard(
    notebook: ChronicleNotebook,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = notebook.notebookId.takeIf { it.isNotBlank() } ?: "Untitled"
    val noteCount = notebook.noteIds.size
    NotebookCard(
        title = title,
        subtitle = "$noteCount note(s)",
        onClick = onClick,
        modifier = modifier
    )
}

/**
 * Overload for [SmartNotebook].
 */
@Composable
fun NotebookCard(
    notebook: SmartNotebook,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = notebook.smartBook.title?.takeIf { it.isNotBlank() } ?: "Untitled"
    val pageCount = notebook.smartBookPages.size
    NotebookCard(
        title = title,
        subtitle = "$pageCount page(s)",
        onClick = onClick,
        modifier = modifier
    )
}

/**
 * Backward compatibility alias for [ChronicleNotebook].
 */
@Composable
fun ChronicleNotebookCard(
    notebook: ChronicleNotebook,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    NotebookCard(
        notebook = notebook,
        onClick = onClick,
        modifier = modifier
    )
}
