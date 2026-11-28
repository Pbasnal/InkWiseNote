package org.basnalcorp.shared.ui.component.archival

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.basnalcorp.shared.systems.chroniclecore.NotebookAppearance
import org.basnalcorp.shared.ui.resources.NotebookLayerResources
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette

@Composable
fun BoundNotebookCoverCard(
    title: String,
    pageCount: Int,
    appearance: NotebookAppearance,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showPageCount: Boolean = true,
    onRename: ((String) -> Unit)? = null,
    onRelatedClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
) {
    var editing by remember { mutableStateOf(false) }
    var draftTitle by remember(title) { mutableStateOf(title) }
    var hadFocus by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val style = appearance.toLayeredStyle(if (editing) draftTitle else title)

    fun commitRename() {
        if (!editing) return
        editing = false
        hadFocus = false
        val next = draftTitle.trim()
        if (next.isNotEmpty() && next != title) {
            onRename?.invoke(next)
        } else {
            draftTitle = title
        }
    }

    LaunchedEffect(editing) {
        if (editing) {
            hadFocus = false
            focusRequester.requestFocus()
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showPageCount || onRelatedClick != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showPageCount) {
                    Text(
                        text = "$pageCount PAGES",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        color = ArchivalStudioPalette.MutedGraphite,
                    )
                }
                if (onRename != null && !editing) {
                    Text(
                        text = "Edit",
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .clickable {
                                draftTitle = title
                                editing = true
                            },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        color = ArchivalStudioPalette.IronGallInk,
                    )
                }
                if (onRelatedClick != null) {
                    Text(
                        text = "🔗",
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .clickable(onClick = onRelatedClick),
                        fontSize = 14.sp,
                        color = ArchivalStudioPalette.IronGallInk,
                    )
                }
                if (onDeleteClick != null) {
                    Text(
                        text = "Delete",
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .clickable { confirmDelete = true },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.sp,
                        letterSpacing = 1.2.sp,
                        color = ArchivalStudioPalette.IronGallInk,
                    )
                }
            }
        }

        if (confirmDelete && onDeleteClick != null) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text("Delete notebook?") },
                text = {
                    Text(
                        "This permanently deletes \"$title\" and all pages, OCR text, strokes, and search index data."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmDelete = false
                            onDeleteClick()
                        },
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) {
                        Text("Cancel")
                    }
                },
            )
        }

        key(
            appearance.pagesColorArgb,
            appearance.coverColorArgb,
            appearance.ribbonColorArgb,
            appearance.clipColorArgb,
            appearance.emblemId,
            appearance.emblemAlignment,
            appearance.titleAlignment,
            appearance.titleFontId,
            title,
        ) {
            LayeredCustomizableNotebook(
                assets = NotebookLayerResources.defaultAssets,
                style = style,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !editing, onClick = onClick),
                layerTintKeys = NotebookLayerTintKeys(
                    pagesColorArgb = appearance.pagesColorArgb,
                    coverColorArgb = appearance.coverColorArgb,
                    ribbonColorArgb = appearance.ribbonColorArgb,
                    clipColorArgb = appearance.clipColorArgb,
                ),
                titleEditing = editing && onRename != null,
                onTitleChange = if (editing && onRename != null) {
                    { draftTitle = it }
                } else {
                    null
                },
                titleFocusRequester = if (editing && onRename != null) focusRequester else null,
                onTitleFocusChanged = if (editing && onRename != null) {
                    { focused ->
                        if (focused) {
                            hadFocus = true
                        } else if (hadFocus) {
                            commitRename()
                        }
                    }
                } else {
                    null
                },
                onTitleDone = if (editing && onRename != null) {
                    { commitRename() }
                } else {
                    null
                },
            )
        }
    }
}
