package org.basnalcorp.shared.systems.pagesurface

import kotlinx.coroutines.flow.StateFlow

interface IPageSurfaceSystem {
    /** Bumps when library or notebook surface specs are saved (live cascade). */
    val revision: StateFlow<Long>

    fun librarySpec(): PageSurfaceSpec
    suspend fun saveLibrarySpec(spec: PageSurfaceSpec)

    fun notebookSpec(notebookId: String): PageSurfaceSpec
    suspend fun saveNotebookSpec(notebookId: String, spec: PageSurfaceSpec)

    fun pageSpec(frontmatter: Map<String, String>): PageSurfaceSpec
    fun frontmatterPatch(spec: PageSurfaceSpec): Map<String, String?>

    fun resolve(
        page: PageSurfaceSpec = PageSurfaceSpec(),
        notebookId: String? = null,
    ): PageSurfaceStyle

    /**
     * Copies [absoluteSourcePath] into the notebook or library textures folder.
     * Returns the relative path to store in [PageSurfaceSpec.customTextureRelPath], or null on failure.
     */
    suspend fun importCustomTexture(
        absoluteSourcePath: String,
        notebookId: String?,
    ): String?
}
