package org.basnalcorp.shared.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.ui.resources.ArchivalImageResources
import org.basnalcorp.shared.ui.theme.DesignComponents
import org.basnalcorp.shared.ui.theme.inkWiseChrome
import org.jetbrains.compose.resources.painterResource

/**
 * Top app bar per design.json: height 56.dp, transparent bg, title left-aligned, icon size 24.dp.
 */
@Composable
fun DesignTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable (() -> Unit)? = null,
    showArchivalBrandMark: Boolean = false,
    showInkwiseEyebrow: Boolean = true,
    dense: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {}
) {
  DesignTopAppBar(
        title = {
            Text(
                text = title,
                style = if (dense) {
                    MaterialTheme.typography.titleMedium
                } else {
                    MaterialTheme.typography.headlineMedium
                },
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        modifier = modifier,
        navigationIcon = navigationIcon,
        showArchivalBrandMark = showArchivalBrandMark,
        showInkwiseEyebrow = showInkwiseEyebrow,
        dense = dense,
        actions = actions,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DesignTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable (() -> Unit)? = null,
    showArchivalBrandMark: Boolean = false,
    showInkwiseEyebrow: Boolean = false,
    dense: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val chrome = inkWiseChrome()
    val brandIconSize = if (dense) 22.dp else 28.dp
    val minBarHeight = if (dense && showArchivalBrandMark && showInkwiseEyebrow) {
        64.dp
    } else {
        DesignComponents.topBarHeight
    }
    TopAppBar(
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (showArchivalBrandMark) {
                    Image(
                        painter = painterResource(ArchivalImageResources.AppIcon),
                        contentDescription = "InkWise",
                        modifier = Modifier
                            .size(brandIconSize)
                            .padding(end = if (dense) 8.dp else 10.dp),
                    )
                }
                Column {
                    if (showInkwiseEyebrow) {
                        Text(
                            text = "INKWISE",
                            style = MaterialTheme.typography.labelSmall,
                            color = chrome.marigoldDeep,
                        )
                    }
                    title()
                }
            }
        },
        modifier = modifier.heightIn(min = minBarHeight),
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
    contentDescription: String? = null,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier.size(DesignComponents.topBarIconSize),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = iconText, style = textStyle)
        }
    }
}

@Composable
fun TopBarIconButton(
    icon: InkWiseIconName,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        InkWiseIcon(
            name = icon,
            size = DesignComponents.topBarIconSize,
            contentDescription = contentDescription,
        )
    }
}
