package org.basnalcorp.shared.ui.component.archival

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
/**
 * Normalized regions inside [notebook_base_template] (3:4 frame).
 * Retune here when the PNG asset changes.
 */
object NotebookTemplateGeometry {
    const val aspectWidth = 3f
    const val aspectHeight = 4f

    const val bookLeft = 0.065f
    const val bookTop = 0.098f
    const val frontCoverRight = 0.905f
    const val frontCoverBottom = 0.865f
    const val backLipBottom = 0.896f
    const val spineRight = 0.272f
    /** Left wrap tab only — stays left of [spineRight] so it does not tint the main cover face. */
    const val clipLeft = 0.060f
    const val clipRight = 0.185f
    const val clipTop = 0.328f
    const val clipBottom = 0.532f
    const val lipGap = 0.018f

    fun frontCoverSize(canvas: Size): Size = Size(
        width = canvas.width * (frontCoverRight - spineRight),
        height = canvas.height * (frontCoverBottom - bookTop),
    )

    fun frontCoverTopLeft(canvas: Size): Offset = Offset(
        x = canvas.width * spineRight,
        y = canvas.height * bookTop,
    )

    fun spineSize(canvas: Size): Size = Size(
        width = canvas.width * (spineRight - bookLeft),
        height = canvas.height * (backLipBottom - bookTop),
    )

    fun spineTopLeft(canvas: Size): Offset = Offset(
        x = canvas.width * bookLeft,
        y = canvas.height * bookTop,
    )

    fun backLipSize(canvas: Size): Size {
        val top = frontCoverBottom + canvas.height * lipGap
        return Size(
            width = canvas.width * (frontCoverRight - spineRight),
            height = canvas.height * backLipBottom - top,
        )
    }

    fun backLipTopLeft(canvas: Size): Offset {
        val top = frontCoverBottom + canvas.height * lipGap
        return Offset(x = canvas.width * spineRight, y = top)
    }

    fun clipSize(canvas: Size): Size = Size(
        width = canvas.width * (clipRight - clipLeft),
        height = canvas.height * (clipBottom - clipTop),
    )

    fun clipTopLeft(canvas: Size): Offset = Offset(
        x = canvas.width * clipLeft,
        y = canvas.height * clipTop,
    )
}