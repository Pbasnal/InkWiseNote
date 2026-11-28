package org.basnalcorp.shared.systems.pagesurface.render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import org.basnalcorp.shared.systems.pagesurface.PageSurfaceStyle
import org.basnalcorp.shared.systems.pagesurface.PageTextureId
import org.basnalcorp.shared.systems.pagesurface.io.decodeImageBitmap
import org.basnalcorp.shared.systems.pagesurface.io.readFileBytes
import org.basnalcorp.shared.ui.resources.ArchivalImageResources
import org.basnalcorp.shared.ui.resources.rememberTiledBrush
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Resolves absolute path for a relative texture path under [notesRoot] or [storageRoot].
 */
fun resolveTextureAbsolutePath(
    relPath: String,
    notesRoot: String,
    storageRoot: String,
): String {
    val trimmed = relPath.trim().trimStart('/')
    return when {
        trimmed.startsWith("config/") -> "$storageRoot/$trimmed"
        else -> "$notesRoot/$trimmed"
    }
}

@OptIn(ExperimentalResourceApi::class)
@Composable
fun rememberPageTextureBrush(
    style: PageSurfaceStyle,
    notesRoot: String?,
    storageRoot: String?,
): ShaderBrush? {
    val customPath = style.customTextureRelPath
    if (!customPath.isNullOrBlank() && !notesRoot.isNullOrBlank() && !storageRoot.isNullOrBlank()) {
        val abs = resolveTextureAbsolutePath(customPath, notesRoot, storageRoot)
        val bytes = remember(abs) { readFileBytes(abs) }
        val bitmap = remember(bytes) { bytes?.let { decodeImageBitmap(it) } }
        if (bitmap != null) {
            return remember(bitmap) {
                ShaderBrush(ImageShader(bitmap, TileMode.Repeated, TileMode.Repeated))
            }
        }
    }
    return when (style.textureId) {
        PageTextureId.PaperGrain -> rememberTiledBrush(ArchivalImageResources.PaperGrain)
        PageTextureId.None, PageTextureId.Unset -> null
    }
}
