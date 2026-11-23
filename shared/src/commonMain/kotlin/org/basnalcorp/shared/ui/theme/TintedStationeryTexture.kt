package org.basnalcorp.shared.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.ExperimentalResourceApi
import org.jetbrains.compose.resources.imageResource

/**
 * Solid [baseColor] with a seamless repeating neutral texture multiplied on top.
 * Use grayscale/off-white tiles (e.g. cloth_weave_tile, archival_paper_grain).
 */
fun Modifier.tintedStationeryTexture(
    baseColor: Color,
    textureTile: ImageBitmap,
    grainIntensity: Float = 0.25f,
): Modifier = drawWithCache {
    val tiledBrush = ShaderBrush(
        ImageShader(
            image = textureTile,
            tileModeX = TileMode.Repeated,
            tileModeY = TileMode.Repeated,
        ),
    )
    val intensity = grainIntensity.coerceIn(0f, 1f)
    onDrawBehind {
        drawRect(color = baseColor)
        drawRect(
            brush = tiledBrush,
            alpha = intensity,
            blendMode = BlendMode.Multiply,
        )
    }
}

@OptIn(ExperimentalResourceApi::class)
@Composable
fun rememberTextureTile(resource: DrawableResource): ImageBitmap =
    imageResource(resource)

@OptIn(ExperimentalResourceApi::class)
@Composable
fun Modifier.tintedStationeryTexture(
    baseColor: Color,
    texture: DrawableResource,
    grainIntensity: Float = 0.25f,
): Modifier {
    val tile = rememberTextureTile(texture)
    return tintedStationeryTexture(baseColor, tile, grainIntensity)
}