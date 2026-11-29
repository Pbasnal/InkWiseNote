package org.basnalcorp.shared.ui.component.archival

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.systems.chroniclecore.NotebookAppearance
import org.basnalcorp.shared.ui.component.InkWiseIconName
import org.basnalcorp.shared.ui.component.NotebookCardActionButton
import org.basnalcorp.shared.ui.resources.NotebookLayerResources
import org.basnalcorp.shared.ui.theme.inkWiseChrome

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
    val chrome = inkWiseChrome()
    var editing by remember { mutableStateOf(false) }
    var draftTitle by remember(title) { mutableStateOf(title) }
    var hadFocus by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val style = appearance.toLayeredStyle(if (editing) draftTitle else title)
    val hoverSource = remember { MutableInteractionSource() }
    val isHovered by hoverSource.collectIsHoveredAsState()
    val liftY by animateDpAsState(
        targetValue = if (isHovered && !editing) (-5).dp else 0.dp,
        animationSpec = tween(durationMillis = 220),
        label = "coverLift",
    )
    val coverShape = RoundedCornerShape(topStart = 5.dp, topEnd = 12.dp, bottomEnd = 12.dp, bottomStart = 5.dp)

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
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .wrapContentHeight()
                    .hoverable(hoverSource)
                    .graphicsLayer {
                        translationY = liftY.toPx()
                        rotationZ = if (isHovered && !editing) -0.35f else 0f
                    }
                    .then(
                        if (isHovered && !editing) {
                            Modifier.drawBehind {
                                val shadowDy = 10.dp.toPx()
                                val insetX = 3.dp.toPx()
                                drawRoundRect(
                                    color = Color(0x402D2B25),
                                    topLeft = Offset(insetX, shadowDy),
                                    size = Size(size.width - insetX * 2, size.height - shadowDy * 0.35f),
                                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                )
                            }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                LayeredCustomizableNotebook(
                    assets = NotebookLayerResources.defaultAssets,
                    style = style,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(coverShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            enabled = !editing,
                            onClick = onClick,
                        ),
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

        val showMeta = showPageCount || onRename != null || onRelatedClick != null || onDeleteClick != null
        if (showMeta) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 11.dp, start = 5.dp, end = 1.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (showPageCount) {
                    val label = if (pageCount == 1) "1 page" else "$pageCount pages"
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = chrome.muted,
                    )
                } else {
                    androidx.compose.foundation.layout.Spacer(Modifier)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                    if (onRename != null && !editing) {
                        NotebookCardActionButton(
                            icon = InkWiseIconName.Edit,
                            onClick = {
                                draftTitle = title
                                editing = true
                            },
                            contentDescription = "Rename $title",
                        )
                    }
                    if (onRelatedClick != null) {
                        NotebookCardActionButton(
                            icon = InkWiseIconName.Link,
                            onClick = onRelatedClick,
                            contentDescription = "Related notes for $title",
                        )
                    }
                    if (onDeleteClick != null) {
                        NotebookCardActionButton(
                            icon = InkWiseIconName.Trash,
                            onClick = { confirmDelete = true },
                            contentDescription = "Delete $title",
                            dangerOnHover = true,
                        )
                    }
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
    }
}