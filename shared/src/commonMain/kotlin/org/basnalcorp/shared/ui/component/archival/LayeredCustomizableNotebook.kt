package org.basnalcorp.shared.ui.component.archival

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.imageResource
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
    layerTintKeys: NotebookLayerTintKeys? = null,
    titleEditing: Boolean = false,
    onTitleChange: ((String) -> Unit)? = null,
    titleFocusRequester: FocusRequester? = null,
    onTitleFocusChanged: ((Boolean) -> Unit)? = null,
    onTitleDone: (() -> Unit)? = null,
) {
    val pagesKey = layerTintKeys?.pagesColorArgb ?: (style.pagesTint.toArgb().toLong() and 0xFFFFFFFFL)
    val coverKey = layerTintKeys?.coverColorArgb ?: (style.coverTint.toArgb().toLong() and 0xFFFFFFFFL)
    val ribbonKey = layerTintKeys?.ribbonColorArgb ?: (style.ribbonTint.toArgb().toLong() and 0xFFFFFFFFL)
    val clipKey = layerTintKeys?.clipColorArgb ?: (style.clipCardTint.toArgb().toLong() and 0xFFFFFFFFL)

    BoxWithConstraints(
        modifier = modifier.aspectRatio(aspectRatio),
    ) {
        val constrainedMaxWidth = maxWidth
        val constrainedMaxHeight = maxHeight
        val titleFontSize = (constrainedMaxWidth.value * 0.075f).coerceIn(10f, 18f).sp
        val lineHeight = (titleFontSize.value * 1.25f).sp
        val emblemSize = constrainedMaxWidth * 0.26f
        val overlayStart = constrainedMaxWidth * 0.28f
        val overlayEnd = constrainedMaxWidth * 0.11f
        val overlayTop = constrainedMaxHeight * 0.10f
        val overlayBottom = constrainedMaxHeight * 0.10f
        val titleMaxWidth = constrainedMaxWidth - overlayStart - overlayEnd
        val titleTextStyle = TextStyle(
            fontFamily = style.titleFont,
            fontWeight = FontWeight.SemiBold,
            fontStyle = FontStyle.Normal,
            fontSize = titleFontSize,
            lineHeight = lineHeight,
            textAlign = TextAlign.Center,
            color = style.titleColor,
        )

        Box(modifier = Modifier.fillMaxSize()) {
            key(pagesKey) {
                TintedNotebookLayer(assets.pagesRes, style.pagesTint, Modifier.fillMaxSize())
            }
            key(coverKey) {
                TintedNotebookLayer(assets.coverRes, style.coverTint, Modifier.fillMaxSize())
            }
            key(ribbonKey) {
                TintedNotebookLayer(assets.ribbonRes, style.ribbonTint, Modifier.fillMaxSize())
            }
            key(clipKey) {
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
                // Do not key on live title text — remounts kill focus while editing.
                key(style.titleColor, style.titleFont, style.titleAlignment, titleEditing) {
                    if (titleEditing && onTitleChange != null) {
                        val requester = titleFocusRequester
                        BasicTextField(
                            value = style.title,
                            onValueChange = onTitleChange,
                            modifier = Modifier
                                .align(style.titleAlignment)
                                .widthIn(max = titleMaxWidth)
                                .then(
                                    if (requester != null) Modifier.focusRequester(requester)
                                    else Modifier
                                )
                                .onFocusChanged { state ->
                                    onTitleFocusChanged?.invoke(state.isFocused)
                                },
                            singleLine = true,
                            textStyle = titleTextStyle,
                            cursorBrush = SolidColor(style.titleColor),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = { onTitleDone?.invoke() },
                            ),
                        )
                    } else {
                        Text(
                            text = style.title,
                            style = titleTextStyle,
                            modifier = Modifier.align(style.titleAlignment),
                        )
                    }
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

data class NotebookLayerTintKeys(
    val pagesColorArgb: Long,
    val coverColorArgb: Long,
    val ribbonColorArgb: Long,
    val clipColorArgb: Long,
)

@OptIn(ExperimentalResourceApi::class)
@Composable
private fun TintedNotebookLayer(
    drawableRes: DrawableResource,
    tintColor: Color,
    modifier: Modifier = Modifier,
) {
    val bitmap = imageResource(drawableRes)
    val neutral = tintColor.isLayerTintNeutral()
    val colorFilter = if (neutral) {
        null
    } else {
        grayscaleMultiplyColorFilter(tintColor)
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
        drawImage(
            image = bitmap,
            dstSize = dstSize,
            colorFilter = colorFilter,
        )
    }
}

/** Multiplies neutral grayscale layer pixels by [tint] while preserving alpha. */
private fun grayscaleMultiplyColorFilter(tint: Color): ColorFilter {
    val r = tint.red
    val g = tint.green
    val b = tint.blue
    return ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                r, 0f, 0f, 0f, 0f,
                0f, g, 0f, 0f, 0f,
                0f, 0f, b, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}

/** White tints keep the layer PNG as-authored (e.g. stacked pages). */
private fun Color.isLayerTintNeutral(): Boolean =
    (toArgb() and 0xFFFFFF) == 0xFFFFFF

internal fun Long.toNotebookLayerColor(): Color = Color(this and 0xFFFFFFFFL)