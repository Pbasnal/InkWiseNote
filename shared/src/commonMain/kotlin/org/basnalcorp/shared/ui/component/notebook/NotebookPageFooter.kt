package org.basnalcorp.shared.ui.component.notebook

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import org.basnalcorp.shared.ui.component.GhostButton
import org.basnalcorp.shared.ui.theme.DesignRadius
import org.basnalcorp.shared.ui.theme.DesignSpacing
import org.basnalcorp.shared.ui.theme.inkWiseChrome

@Composable
fun NotebookPageFooter(
    currentPage: Int,
    totalPages: Int,
    pageCount: Int,
    isOnAddPageSlot: Boolean,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = inkWiseChrome()
    val hint = when {
        isOnAddPageSlot -> "+ Add page"
        pageCount > 0 -> "Swipe for pages"
        else -> ""
    }
    val pageLabel = if (pageCount > 0 && !isOnAddPageSlot) {
        "${currentPage + 1} / $pageCount"
    } else if (isOnAddPageSlot) {
        "New"
    } else {
        "—"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = DesignSpacing.layoutPaddingMobile, vertical = 6.dp)
            .clip(RoundedCornerShape(DesignRadius.card))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.92f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = hint,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GhostButton(text = "← Prev", onClick = onPrev, enabled = canGoPrev)
            Text(
                text = pageLabel,
                style = MaterialTheme.typography.labelSmall,
                color = chrome.muted,
                modifier = Modifier.padding(horizontal = 6.dp),
            )
            GhostButton(text = "Next →", onClick = onNext, enabled = canGoNext)
        }
    }
}