package org.basnalcorp.shared.ui.component.archival

import androidx.compose.ui.graphics.Color
import org.basnalcorp.shared.systems.chroniclecore.NotebookAppearance
import org.basnalcorp.shared.ui.notebook.emblemTintOnCover
import org.basnalcorp.shared.ui.notebook.readableInkOnCover
import org.basnalcorp.shared.ui.notebook.toComposeAlignment
import org.basnalcorp.shared.ui.notebook.toComposeFontFamily
import org.basnalcorp.shared.ui.notebook.toDrawable

fun NotebookAppearance.toLayeredStyle(title: String): LayeredNotebookStyle {
    val cover = coverColorArgb.toNotebookLayerColor()
    return LayeredNotebookStyle(
        title = title,
        pagesTint = pagesColorArgb.toNotebookLayerColor(),
        coverTint = cover,
        ribbonTint = ribbonColorArgb.toNotebookLayerColor(),
        clipCardTint = clipColorArgb.toNotebookLayerColor(),
        titleColor = readableInkOnCover(cover),
        titleFont = titleFontId.toComposeFontFamily(),
        titleAlignment = titleAlignment.toComposeAlignment(),
        emblemRes = emblemId.toDrawable(),
        emblemTint = emblemTintOnCover(cover),
        emblemAlignment = emblemAlignment.toComposeAlignment(),
    )
}