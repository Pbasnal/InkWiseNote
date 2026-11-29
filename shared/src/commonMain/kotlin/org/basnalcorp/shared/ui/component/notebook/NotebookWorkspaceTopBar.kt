package org.basnalcorp.shared.ui.component.notebook

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import org.basnalcorp.shared.ui.component.DesignTopAppBar
import org.basnalcorp.shared.ui.component.InkWiseGlyphs
import org.basnalcorp.shared.ui.component.InkWiseIconName
import org.basnalcorp.shared.ui.component.TopBarIconButton
import org.basnalcorp.shared.ui.nav.Route

@Composable
fun NotebookWorkspaceTopBar(
    editingTitle: Boolean,
    draftTitle: String,
    onDraftTitleChange: (String) -> Unit,
    titleFocusRequester: FocusRequester,
    titleHadFocus: Boolean,
    onTitleHadFocus: () -> Unit,
    onCommitTitleEdit: () -> Unit,
    notebookId: String,
    pageSuffix: String?,
    onStartTitleEdit: () -> Unit,
    onBack: () -> Unit,
    editingPage: Boolean,
    onDeletePageClick: () -> Unit,
    onNavigate: (Route) -> Unit,
    onAddPage: () -> Unit,
    onEditPageStyle: () -> Unit,
    onDeleteNotebook: () -> Unit,
    showInkwiseEyebrow: Boolean = false,
) {
    DesignTopAppBar(
        showInkwiseEyebrow = showInkwiseEyebrow,
        title = {
            if (editingTitle) {
                BasicTextField(
                    value = draftTitle,
                    onValueChange = onDraftTitleChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocusRequester)
                        .onFocusChanged { state ->
                            if (state.isFocused) {
                                onTitleHadFocus()
                            } else if (titleHadFocus) {
                                onCommitTitleEdit()
                            }
                        },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { onCommitTitleEdit() }),
                )
            } else {
                Text(
                    text = notebookId + (pageSuffix ?: ""),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.clickable(onClick = onStartTitleEdit),
                    maxLines = 1,
                )
            }
        },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Text(InkWiseGlyphs.Back, style = MaterialTheme.typography.bodyLarge)
            }
        },
        actions = {
            if (editingPage) {
                TopBarIconButton(
                    icon = InkWiseIconName.Trash,
                    onClick = onDeletePageClick,
                    contentDescription = "Delete page",
                )
            }
            NotebookOverflowMenuButton(
                notebookId = notebookId,
                editingPage = editingPage,
                onNavigate = onNavigate,
                onDeletePage = onDeletePageClick,
                onDeleteNotebook = onDeleteNotebook,
                onAddPage = onAddPage,
                onEditPageStyle = onEditPageStyle,
            )
        },
    )
}