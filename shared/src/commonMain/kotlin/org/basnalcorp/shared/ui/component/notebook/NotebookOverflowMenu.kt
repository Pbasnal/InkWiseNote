package org.basnalcorp.shared.ui.component.notebook

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.ui.component.TopBarIconButton
import org.basnalcorp.shared.ui.nav.Route

@Composable
fun NotebookOverflowMenuButton(
    notebookId: String,
    editingPage: Boolean,
    onNavigate: (Route) -> Unit,
    onDeletePage: () -> Unit,
    onDeleteNotebook: () -> Unit,
    onAddPage: () -> Unit,
    onEditPageStyle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    TopBarIconButton(
        iconText = "···",
        onClick = { expanded = true },
        contentDescription = "More options",
        modifier = modifier,
    )
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(
            text = { Text("Related notebooks") },
            onClick = {
                expanded = false
                onNavigate(Route.RelatedNotes(notebookId = notebookId))
            },
        )
        DropdownMenuItem(
            text = { Text("Notebook cover") },
            onClick = {
                expanded = false
                onNavigate(Route.ChronicleNotebookAppearance(notebookId = notebookId))
            },
        )
        DropdownMenuItem(
            text = { Text("Notebook page style") },
            onClick = {
                expanded = false
                onNavigate(Route.ChronicleNotebookPageSurface(notebookId = notebookId))
            },
        )
        DropdownMenuItem(
            text = { Text("This page style") },
            onClick = {
                expanded = false
                onEditPageStyle()
            },
        )
        DropdownMenuItem(
            text = { Text("Add page") },
            onClick = {
                expanded = false
                onAddPage()
            },
        )
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
        DropdownMenuItem(
            enabled = editingPage,
            text = { Text("Delete this page", color = MaterialTheme.colorScheme.error) },
            onClick = {
                expanded = false
                if (editingPage) onDeletePage()
            },
        )
        DropdownMenuItem(
            text = { Text("Delete notebook", color = MaterialTheme.colorScheme.error) },
            onClick = {
                expanded = false
                onDeleteNotebook()
            },
        )
    }
}