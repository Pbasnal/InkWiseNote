package org.basnalcorp.shared.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import org.basnalcorp.shared.ui.theme.DesignComponents

/**
 * Top app bar per design.json: height 56.dp, transparent bg, title left-aligned, icon size 24.dp.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium
            )
        },
        modifier = modifier.height(DesignComponents.topBarHeight),
        navigationIcon = { navigationIcon?.invoke() },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Color.Transparent,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
            actionIconContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

/**
 * Reusable icon button for top app bar actions using standard icon dimensions (24.dp).
 */
@Composable
fun TopBarIconButton(
    iconText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    contentDescription: String? = null
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier.size(DesignComponents.topBarIconSize),
            contentAlignment = Alignment.Center
        ) {
            Text(text = iconText, style = textStyle)
        }
    }
}

