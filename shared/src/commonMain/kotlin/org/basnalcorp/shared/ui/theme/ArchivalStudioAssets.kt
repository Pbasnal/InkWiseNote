package org.basnalcorp.shared.ui.theme

/**
 * Where to drop shared bitmap/SVG assets for Archival Studio (Compose Multiplatform).
 *
 * **Primary location (Android + Desktop + iOS):**
 * ```
 * shared/src/commonMain/composeResources/drawable/
 * ```
 * After adding files, sync Gradle and reference them as:
 * `painterResource(ArchivalImageResources.<name>)` — see [org.basnalcorp.shared.ui.resources.ArchivalImageResources]
 *
 * **Naming:** `ic_<purpose>_archival.svg` (or `.webp` / `.png` at @2x/@3x if raster).
 * Prefer SVG for toolbar icons; WebP/PNG for textured spine/cloth if needed.
 *
 * **Expected assets (when you have them):**
 * | File | Usage |
 * |------|--------|
 * | `ic_search_archival.svg` | Sidebar search, command header |
 * | `ic_quick_add_archival.svg` | Sidebar + create |
 * | `ic_file_explorer_archival.svg` | Command header |
 * | `ic_saved_queries_archival.svg` | Command header |
 * | `ic_settings_archival.svg` | Command header |
 * | `ic_grid_view_archival.svg` / `ic_view_list_archival.svg` | View mode switcher |
 * | `ic_bookmark_ribbon_archival.svg` | Optional ribbon on cover (else drawn) |
 * | `texture_cloth_weave.webp` | Optional full-bleed cloth (tiled) |
 *
 * **Do not use** `androidApp/src/main/res/drawable/` for library/editor UI — that folder
 * is legacy View-system only and is not visible to `commonMain` Compose.
 *
 * **App launcher / notification icons** stay in `androidApp/src/main/res/mipmap-*` and
 * `androidApp/src/main/res/drawable/` as today.
 *
 * **Previews:** same `composeResources` tree; JVM previews in `shared/src/jvmMain/...` use identical paths.
 */
object ArchivalStudioAssets {
    const val DRAWABLE_ROOT = "shared/src/commonMain/composeResources/drawable"
}