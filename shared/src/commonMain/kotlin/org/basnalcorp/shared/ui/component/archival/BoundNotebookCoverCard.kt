package org.basnalcorp.shared.ui.component.archival

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.basnalcorp.shared.ui.resources.ArchivalImageResources
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette
import org.jetbrains.compose.resources.painterResource

private val CoverShape = RoundedCornerShape(
    topStart = 3.dp,
    bottomStart = 3.dp,
    topEnd = 10.dp,
    bottomEnd = 10.dp,
)

/**
 * Tactile cloth-bound notebook cover for the library grid (Archival Studio).
 */
@Composable
fun BoundNotebookCoverCard(
    title: String,
    pageCount: Int,
    coverIndex: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cloth = ArchivalStudioPalette.clothForIndex(coverIndex)
    val stitchColor = Color.White.copy(alpha = 0.35f)

    Box(
        modifier = modifier
            .aspectRatio(0.76f)
            .shadow(4.dp, CoverShape)
            .clip(CoverShape)
            .border(1.dp, ArchivalStudioPalette.HairlineRule, CoverShape)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(ArchivalStudioPalette.PaperIvory)
                },
        ) {
            Box(
                modifier = Modifier
                    .width(24.dp)
                    .fillMaxHeight()
                    .align(Alignment.CenterStart)
                    .drawBehind {
                        drawRect(cloth)
                        val stitchX = 4.dp.toPx()
                        drawLine(
                            stitchColor,
                            Offset(stitchX, 8.dp.toPx()),
                            Offset(stitchX, size.height - 8.dp.toPx()),
                            strokeWidth = 1f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f)),
                        )
                        val bandH = 3.dp.toPx()
                        drawRect(Color.Black.copy(alpha = 0.12f), topLeft = Offset(0f, 12.dp.toPx()), size = Size(size.width, bandH))
                        drawRect(Color.Black.copy(alpha = 0.12f), topLeft = Offset(0f, size.height - 12.dp.toPx() - bandH), size = Size(size.width, bandH))
                    },
            ) {
                Image(
                    painter = painterResource(ArchivalImageResources.ClothWeave),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.45f,
                    colorFilter = ColorFilter.tint(cloth, BlendMode.Multiply),
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 32.dp, end = 12.dp, top = 20.dp, bottom = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .border(1.dp, ArchivalStudioPalette.HairlineRule, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(ArchivalImageResources.PaperGrain),
                        contentDescription = null,
                        modifier = Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop,
                        alpha = 0.22f,
                    )
                    Text(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        text = title,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontStyle = FontStyle.Normal,
                        fontSize = 17.sp,
                        lineHeight = 22.sp,
                        color = ArchivalStudioPalette.IronGallInk,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = "$pageCount PAGES",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 32.dp, bottom = 10.dp),
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 1.2.sp,
                color = ArchivalStudioPalette.MutedGraphite,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 4.dp, bottom = 8.dp)
                    .width(14.dp)
                    .fillMaxHeight(0.22f)
                    .drawBehind {
                        drawRect(ArchivalStudioPalette.RibbonCrimson)
                    },
            )
        }
    }
}