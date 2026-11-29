package org.basnalcorp.shared.ui.component.notebook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
) {
    val chrome = inkWiseChrome()
    val pageLabel = when {
        state.pageCount > 0 && !state.isOnAddPageSlot ->
            "${state.currentPage + 1} / ${state.pageCount}"
        state.isOnAddPageSlot -> "New"
        else -> "—"
    }
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(chrome.panel.copy(alpha = 0.9f))
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(
            onClick = state.onPrev,
            enabled = state.canGoPrev,
            modifier = Modifier.height(36.dp),
        ) {
            InkWiseIcon(
                name = InkWiseIconName.Chevron,
                size = 17.dp,
                modifier = Modifier.graphicsLayer { rotationZ = 180f },
                contentDescription = "Previous page",
            )
        }
        Text(
            text = pageLabel,
            style = MaterialTheme.typography.labelSmall,
            color = chrome.muted,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        IconButton(
            onClick = state.onNext,
            enabled = state.canGoNext,
            modifier = Modifier.height(36.dp),
        ) {
            InkWiseIcon(
                name = InkWiseIconName.Chevron,
                size = 17.dp,
                contentDescription = "Next page",
            )
        }
    }
}