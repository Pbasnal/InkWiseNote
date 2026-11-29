package org.basnalcorp.shared.ui.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun NotebookCardActionButton(
    icon: InkWiseIconName,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    dangerOnHover: Boolean = false,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.size(34.dp),
    ) {
        InkWiseIcon(
            name = icon,
            size = 18.dp,
            contentDescription = contentDescription,
        )
    }
}