package org.basnalcorp.shared.systems.pagesurface

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.basnalcorp.shared.systems.chroniclecore.ChronicleFileSystem
import org.basnalcorp.shared.systems.chroniclecore.colorToHex
import org.basnalcorp.shared.systems.chroniclecore.parseColorHex
import org.basnalcorp.shared.systems.configurations.ConfigurationKeys
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.configurations.readStringOrDefault
import org.basnalcorp.shared.systems.pagesurface.io.copyFileBytes
import org.basnalcorp.shared.systems.pagesurface.io.fileBytesExist
import kotlin.time.Clock

class PageSurfaceSystem(
    private val configuration: IConfigurationSystem,
    private val fileSystem: ChronicleFileSystem,
    private val notesRoot: String,
    private val storageRoot: String,
) : IPageSurfaceSystem {

    private val _revision = MutableStateFlow(0L)
    override val revision: StateFlow<Long> = _revision.asStateFlow()

    private fun bumpRevision() {
        _revision.value = _revision.value + 1
    }

    override fun librarySpec(): PageSurfaceSpec {
        val patternKey = configuration.readStringOrDefault(ConfigurationKeys.PAGE_SURFACE_PATTERN, "")
        val textureKey = configuration.readStringOrDefault(ConfigurationKeys.PAGE_SURFACE_TEXTURE, "")
        val custom = configuration.readStringOrDefault(ConfigurationKeys.PAGE_SURFACE_CUSTOM_TEXTURE, "")
        val colorKey = configuration.readStringOrDefault(ConfigurationKeys.PAGE_SURFACE_PAPER_COLOR, "")
        return PageSurfaceSpec(
            pattern = PagePatternId.fromKey(patternKey.ifBlank { null }),
            textureId = PageTextureId.fromKey(textureKey.ifBlank { null }),
            customTextureRelPath = when {
                custom == CUSTOM_CLEAR -> ""
                custom.isBlank() -> null
                else -> custom
            },
            paperColorArgb = parseColorHex(colorKey.ifBlank { null }),
        )
    }

    override suspend fun saveLibrarySpec(spec: PageSurfaceSpec) {
        configuration.saveUserConfig(
            ConfigurationKeys.PAGE_SURFACE_PATTERN,
            spec.pattern?.let { PagePatternId.toKey(it) }.orEmpty(),
        )
        configuration.saveUserConfig(
            ConfigurationKeys.PAGE_SURFACE_TEXTURE,
            if (spec.textureId == PageTextureId.Unset) "" else PageTextureId.toKey(spec.textureId),
        )
        configuration.saveUserConfig(
            ConfigurationKeys.PAGE_SURFACE_CUSTOM_TEXTURE,
            when (val path = spec.customTextureRelPath) {
                null -> ""
                "" -> CUSTOM_CLEAR
                else -> path
            },
        )
        configuration.saveUserConfig(
            ConfigurationKeys.PAGE_SURFACE_PAPER_COLOR,
            spec.paperColorArgb?.let { colorToHex(it) }.orEmpty(),
        )
        configuration.commitUserChanges()
        bumpRevision()
    }

    override fun notebookSpec(notebookId: String): PageSurfaceSpec =
        loadNotebookPageSurface(fileSystem, notesRoot, notebookId)

    override suspend fun saveNotebookSpec(notebookId: String, spec: PageSurfaceSpec) {
        saveNotebookPageSurface(fileSystem, notesRoot, notebookId, spec)
        bumpRevision()
    }

    override fun pageSpec(frontmatter: Map<String, String>): PageSurfaceSpec =
        pageSpecFromFrontmatter(frontmatter)

    override fun frontmatterPatch(spec: PageSurfaceSpec): Map<String, String?> =
        frontmatterPatchFromSpec(spec)

    override fun resolve(page: PageSurfaceSpec, notebookId: String?): PageSurfaceStyle {
        val notebook = if (notebookId.isNullOrBlank()) PageSurfaceSpec() else notebookSpec(notebookId)
        return resolvePageSurfaceStyle(
            page = page,
            notebook = notebook,
            library = librarySpec(),
            builtIn = PageSurfaceStyle.BuiltIn,
        )
    }

    override suspend fun importCustomTexture(absoluteSourcePath: String, notebookId: String?): String? {
        if (!fileBytesExist(absoluteSourcePath)) return null
        val ext = absoluteSourcePath.substringAfterLast('.', "png").lowercase().ifBlank { "png" }
        val safeExt = if (ext in setOf("png", "jpg", "jpeg", "webp")) ext else "png"
        val fileName = "${Clock.System.now().toEpochMilliseconds()}.$safeExt"
        val (absDir, relPrefix) = if (!notebookId.isNullOrBlank()) {
            "$notesRoot/$notebookId/textures" to "$notebookId/textures"
        } else {
            "$storageRoot/config/textures" to "config/textures"
        }
        fileSystem.createDirectory(absDir)
        val destAbs = "$absDir/$fileName"
        if (!copyFileBytes(absoluteSourcePath, destAbs)) return null
        return "$relPrefix/$fileName"
    }

    companion object {
        private const val CUSTOM_CLEAR = "__clear__"
    }
}
