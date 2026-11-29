package org.basnalcorp.shared.ui.component.notebook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.ui.component.InkWiseIcon
import org.basnalcorp.shared.ui.component.InkWiseIconName
import org.basnalcorp.shared.ui.theme.inkWiseChrome

data class NotebookPagerUiState(
    val currentPage: Int,
    val pageCount: Int,
    val isOnAddPageSlot: Boolean,
    val canGoPrev: Boolean,
    val canGoNext: Boolean,
    val onPrev: () -> Unit,
    val onNext: () -> Unit,
)

@Composable
fun NotebookPagePagerControls(
    state: NotebookPagerUiState,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val chrome = inkWiseChrome()
    val pageLabel = when {
        state.pageCount > 0 && !state.isOnAddPageSlot ->
            "${state.currentPage + 1} / ${state.pageCount}"
        state.isOnAddPageSlot -> "New"
        else -> "—"
    }
    val barHeight = if (compact) 36.dp else 44.dp
    val iconSize = if (compact) 14.dp else 17.dp
    val iconButtonSize = if (compact) 30.dp else 36.dp
    Row(
        modifier = modifier
            .height(barHeight)
            .clip(RoundedCornerShape(9.dp))
            .background(chrome.panel.copy(alpha = 0.9f))
            .padding(horizontal = if (compact) 1.dp else 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 0.dp else 2.dp),
    ) {
        IconButton(
            onClick = state.onPrev,
            enabled = state.canGoPrev,
            modifier = Modifier.size(iconButtonSize),
        ) {
            InkWiseIcon(
                name = InkWiseIconName.Chevron,
                size = iconSize,
                modifier = Modifier.graphicsLayer { rotationZ = 180f },
                contentDescription = "Previous page",
            )
        }
        Text(
            text = pageLabel,
            style = MaterialTheme.typography.labelSmall,
            color = chrome.muted,
            modifier = Modifier.padding(horizontal = if (compact) 3.dp else 6.dp),
        )
        IconButton(
            onClick = state.onNext,
            enabled = state.canGoNext,
            modifier = Modifier.size(iconButtonSize),
        ) {
            InkWiseIcon(
                name = InkWiseIconName.Chevron,
                size = iconSize,
                contentDescription = "Next page",
            )
        }
    }
}