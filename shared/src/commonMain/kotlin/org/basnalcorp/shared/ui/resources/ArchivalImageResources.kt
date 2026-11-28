package org.basnalcorp.shared.ui.resources

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.ContentScale
import inkwisenote2.shared.generated.resources.Res
import inkwisenote2.shared.generated.resources.app_icon
import inkwisenote2.shared.generated.resources.archival_paper_grain
import inkwisenote2.shared.generated.resources.cloth_weave_tile
import inkwisenote2.shared.generated.resources.emblem_botanical
import inkwisenote2.shared.generated.resources.emblem_nib
import inkwisenote2.shared.generated.resources.notebook_base_template
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.imageResource
import org.jetbrains.compose.resources.painterResource

object ArchivalImageResources {
    val AppIcon: DrawableResource = Res.drawable.app_icon
    val PaperGrain: DrawableResource = Res.drawable.archival_paper_grain
    val ClothWeave: DrawableResource = Res.drawable.cloth_weave_tile
    val EmblemBotanical: DrawableResource = Res.drawable.emblem_botanical
    val EmblemNib: DrawableResource = Res.drawable.emblem_nib
    val NotebookBaseTemplate: DrawableResource = Res.drawable.notebook_base_template
}

@OptIn(ExperimentalResourceApi::class)
@Composable
fun rememberTiledBrush(resource: DrawableResource): ShaderBrush {
    val bitmap = imageResource(resource)
    return remember(bitmap) {
        ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
    }
}

@Composable
fun ArchivalAssetImage(
    resource: DrawableResource,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f,
) {
    Image(
        painter = painterResource(resource),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale,
        alpha = alpha,
    )
}