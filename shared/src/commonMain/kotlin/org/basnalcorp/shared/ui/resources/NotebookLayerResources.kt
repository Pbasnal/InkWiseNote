package org.basnalcorp.shared.ui.resources

import inkwisenote2.shared.generated.resources.Res
import inkwisenote2.shared.generated.resources.notebook_base_template_clip_card
import inkwisenote2.shared.generated.resources.notebook_base_template_cover
import inkwisenote2.shared.generated.resources.notebook_base_template_pages
import inkwisenote2.shared.generated.resources.notebook_base_template_ribbon
import org.basnalcorp.shared.ui.component.archival.NotebookLayerAssets

object NotebookLayerResources {
    val Pages = Res.drawable.notebook_base_template_pages
    val Cover = Res.drawable.notebook_base_template_cover
    val Ribbon = Res.drawable.notebook_base_template_ribbon
    val ClipCard = Res.drawable.notebook_base_template_clip_card

    val defaultAssets: NotebookLayerAssets = NotebookLayerAssets(
        pagesRes = Pages,
        coverRes = Cover,
        ribbonRes = Ribbon,
        clipCardRes = ClipCard,
    )
}