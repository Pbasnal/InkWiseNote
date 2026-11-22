package org.basnalcorp.shared.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import org.basnalcorp.shared.ui.resources.ArchivalImageResources
import org.basnalcorp.shared.ui.theme.DesignColors
import org.basnalcorp.shared.ui.theme.DesignSpacing
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.unit.dp

/**
 * Reusable empty state view per design system tokens.
 * Displays centered placeholder text and optional title or action button.
 */
@Composable
fun EmptyStateView(
    message: String,
    modifier: Modifier = Modifier,
    title: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DesignSpacing.scale8),
            modifier = Modifier.padding(DesignSpacing.layoutPaddingMobile)
        ) {
            Image(
                painter = painterResource(ArchivalImageResources.EmblemBotanical),
                contentDescription = null,
                modifier = Modifier.size(72.dp),
            )
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = DesignColors.textMuted
            )
            if (action != null) {
                Box(modifier = Modifier.padding(top = DesignSpacing.scale8)) {
                    action()
                }
            }
        }
    }
}
