package org.basnalcorp.shared.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.basnalcorp.shared.ui.theme.DesignSpacing
import org.basnalcorp.shared.ui.theme.inkWiseChrome

@Composable
fun LibrarySectionHeader(
    modifier: Modifier = Modifier,
    title: String = "Your notebooks",
    subtitle: String = "Pick up where you left off",
) {
    val chrome = inkWiseChrome()
    Column(
        modifier = modifier.padding(
            horizontal = DesignSpacing.layoutPaddingMobile,
            vertical = DesignSpacing.scale12,
        ),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = chrome.ink,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = chrome.muted,
        )
    }
}