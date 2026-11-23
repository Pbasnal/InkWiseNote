package org.basnalcorp.shared.ui.component.archival

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
) {
    val style = appearance.toLayeredStyle(title)

    Column(
        modifier = modifier.then(if (showPageCount) Modifier.clickable(onClick = onClick) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showPageCount) {
            Text(
                text = "$pageCount PAGES",
                modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = ArchivalStudioPalette.MutedGraphite,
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
                modifier = Modifier.fillMaxWidth(),
                layerTintKeys = NotebookLayerTintKeys(
                    pagesColorArgb = appearance.pagesColorArgb,
                    coverColorArgb = appearance.coverColorArgb,
                    ribbonColorArgb = appearance.ribbonColorArgb,
                    clipColorArgb = appearance.clipColorArgb,
                ),
            )
        }
    }
}