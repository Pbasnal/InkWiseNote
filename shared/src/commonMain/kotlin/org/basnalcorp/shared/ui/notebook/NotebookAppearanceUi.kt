package org.basnalcorp.shared.ui.notebook

import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontFamily
import org.basnalcorp.shared.systems.chroniclecore.NotebookCoverAnchor
import org.basnalcorp.shared.systems.chroniclecore.NotebookEmblemId
import org.basnalcorp.shared.systems.chroniclecore.NotebookTitleFontId
import org.basnalcorp.shared.ui.resources.ArchivalImageResources
import androidx.compose.ui.graphics.Color
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette
import org.jetbrains.compose.resources.DrawableResource

fun readableInkOnCover(coverColor: Color): Color {
    val lum = coverColor.red * 0.299f + coverColor.green * 0.587f + coverColor.blue * 0.114f
    return if (lum < 0.52f) ArchivalStudioPalette.PaperIvory else ArchivalStudioPalette.IronGallInk
}

fun emblemTintOnCover(coverColor: Color): Color =
    readableInkOnCover(coverColor).copy(alpha = 0.65f)

fun NotebookEmblemId.toDrawable(): DrawableResource? = when (this) {
    NotebookEmblemId.Botanical -> ArchivalImageResources.EmblemBotanical
    NotebookEmblemId.Nib -> ArchivalImageResources.EmblemNib
    NotebookEmblemId.AppIcon -> ArchivalImageResources.AppIcon
    NotebookEmblemId.None -> null
}

/** @deprecated use [toDrawable] */
fun NotebookEmblemId.drawable(): DrawableResource? = toDrawable()

fun NotebookTitleFontId.toComposeFontFamily(): FontFamily = when (this) {
    NotebookTitleFontId.Serif -> FontFamily.Serif
    NotebookTitleFontId.Sans -> FontFamily.SansSerif
    NotebookTitleFontId.Monospace -> FontFamily.Monospace
    NotebookTitleFontId.Script -> FontFamily.Cursive
}

fun NotebookCoverAnchor.toComposeAlignment(): Alignment = when (this) {
    NotebookCoverAnchor.TopStart -> Alignment.TopStart
    NotebookCoverAnchor.TopCenter -> Alignment.TopCenter
    NotebookCoverAnchor.TopEnd -> Alignment.TopEnd
    NotebookCoverAnchor.CenterStart -> Alignment.CenterStart
    NotebookCoverAnchor.Center -> Alignment.Center
    NotebookCoverAnchor.CenterEnd -> Alignment.CenterEnd
    NotebookCoverAnchor.BottomStart -> Alignment.BottomStart
    NotebookCoverAnchor.BottomCenter -> Alignment.BottomCenter
    NotebookCoverAnchor.BottomEnd -> Alignment.BottomEnd
}