package org.basnalcorp.shared.ui.component.archival

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

data class NotebookLayerAssets(
    val pagesRes: DrawableResource,
    val coverRes: DrawableResource,
    val ribbonRes: DrawableResource,
    val clipCardRes: DrawableResource,
)

data class LayeredNotebookStyle(
    val title: String,
    val pagesTint: Color = Color.White,
    val coverTint: Color = Color(0xFFFAF7F0),
    val ribbonTint: Color = Color(0xFF1E6B52),
    val clipCardTint: Color = Color(0xFFE5DFD2),
    val titleColor: Color = Color(0xFF1A2230),
    val titleFont: androidx.compose.ui.text.font.FontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
    val titleAlignment: Alignment = Alignment.Center,
    val emblemRes: DrawableResource? = null,
    val emblemTint: Color = Color(0xFF1A2230).copy(alpha = 0.65f),
    val emblemAlignment: Alignment = Alignment.BottomEnd,
)

@Composable
fun LayeredCustomizableNotebook(
    assets: NotebookLayerAssets,
    style: LayeredNotebookStyle,
    modifier: Modifier = Modifier,
    aspectRatio: Float = NotebookTemplateGeometry.aspectWidth / NotebookTemplateGeometry.aspectHeight,
) {
    BoxWithConstraints(
        modifier = modifier.aspectRatio(aspectRatio),
    ) {
        val titleFontSize = (maxWidth.value * 0.075f).coerceIn(10f, 18f).sp
        val lineHeight = (titleFontSize.value * 1.25f).sp
        val emblemSize = maxWidth * 0.26f
        val overlayStart = maxWidth * 0.28f
        val overlayEnd = maxWidth * 0.11f
        val overlayTop = maxHeight * 0.10f
        val overlayBottom = maxHeight * 0.10f

        Box(modifier = Modifier.fillMaxSize()) {
            key(style.pagesTint) {
                TintedNotebookLayer(assets.pagesRes, style.pagesTint, Modifier.fillMaxSize())
            }
            key(style.coverTint) {
                TintedNotebookLayer(assets.coverRes, style.coverTint, Modifier.fillMaxSize())
            }
            key(style.ribbonTint) {
                TintedNotebookLayer(assets.ribbonRes, style.ribbonTint, Modifier.fillMaxSize())
            }
            key(style.clipCardTint) {
                TintedNotebookLayer(assets.clipCardRes, style.clipCardTint, Modifier.fillMaxSize())
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = overlayStart,
                        end = overlayEnd,
                        top = overlayTop,
                        bottom = overlayBottom,
                    ),
            ) {
                key(style.title, style.titleColor, style.titleFont, style.titleAlignment) {
                    Text(
                        text = style.title,
                        fontFamily = style.titleFont,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Normal,
                        fontSize = titleFontSize,
                        lineHeight = lineHeight,
                        textAlign = TextAlign.Center,
                        color = style.titleColor,
                        modifier = Modifier.align(style.titleAlignment),
                    )
                }
                style.emblemRes?.let { emblem ->
                    key(emblem, style.emblemTint, style.emblemAlignment) {
                        Image(
                            painter = painterResource(emblem),
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(style.emblemTint),
                            modifier = Modifier
                                .size(emblemSize)
                                .align(style.emblemAlignment),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TintedNotebookLayer(
    drawableRes: DrawableResource,
    tintColor: Color,
    modifier: Modifier = Modifier,
) {
    val colorFilter = if (tintColor.isLayerTintNeutral()) {
        null
    } else {
        ColorFilter.tint(tintColor, BlendMode.Multiply)
    }
    Image(
        painter = painterResource(drawableRes),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        colorFilter = colorFilter,
        modifier = modifier,
    )
}

/** White / unset tints keep the layer PNG as-authored (e.g. stacked pages). */
private fun Color.isLayerTintNeutral(): Boolean {
    val rgb = value.toLong() and 0xFFFFFF
    return rgb == 0xFFFFFFL || rgb == 0L
}

internal fun Long.toNotebookLayerColor(): Color = Color(this and 0xFFFFFFFFL)