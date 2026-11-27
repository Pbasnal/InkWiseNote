package org.basnalcorp.shared.ui.component

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.systems.pagesurface.DEFAULT_PAPER_COLOR_ARGB
import org.basnalcorp.shared.systems.pagesurface.PagePatternId
import org.basnalcorp.shared.systems.pagesurface.PageSurfaceSpec
import org.basnalcorp.shared.systems.pagesurface.PageTextureId
import org.basnalcorp.shared.ui.screen.PageSurfaceScope
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette
import org.basnalcorp.shared.ui.theme.DesignRadius
import org.basnalcorp.shared.ui.theme.DesignSpacing

private val paperColorOptions = listOf(
    DEFAULT_PAPER_COLOR_ARGB,
    0xFFFFFFFFL,
    0xFFF4EFE4L,
    0xFFE8E8E8L,
    0xFFFFF8E7L,
)

/**
 * Shared editor for library / notebook / page surface overrides.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PageSurfaceEditor(
    scopeKind: PageSurfaceScope,
    draft: PageSurfaceSpec,
    importPath: String,
    isSaving: Boolean,
    onPattern: (PagePatternId?) -> Unit,
    onTexture: (PageTextureId) -> Unit,
    onPaperColor: (Long?) -> Unit,
    onImportPathChange: (String) -> Unit,
    onImportCustom: () -> Unit,
    onClearCustom: () -> Unit,
    onResetInherit: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inheritLabel = when (scopeKind) {
        PageSurfaceScope.Library -> "Use built-in default"
        PageSurfaceScope.Notebook -> "Inherit library"
        PageSurfaceScope.Page -> "Inherit notebook"
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DesignSpacing.sectionSpacing),
    ) {
        Text(
            text = when (scopeKind) {
                PageSurfaceScope.Library ->
                    "Default pattern and texture for pages that do not override them."
                PageSurfaceScope.Notebook ->
                    "Notebook default. Pages without overrides inherit this, then the library."
                PageSurfaceScope.Page ->
                    "Override for this page only. Leave unset to inherit the notebook."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        EditorSectionLabel("Pattern")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChoiceChip(
                label = "Inherit",
                selected = draft.pattern == null,
                onClick = { onPattern(null) },
            )
            PagePatternId.entries.forEach { id ->
                ChoiceChip(
                    label = id.name,
                    selected = draft.pattern == id,
                    onClick = { onPattern(id) },
                )
            }
        }

        EditorSectionLabel("Texture")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChoiceChip(
                label = "Inherit",
                selected = draft.textureId == PageTextureId.Unset,
                onClick = { onTexture(PageTextureId.Unset) },
            )
            ChoiceChip(
                label = "None",
                selected = draft.textureId == PageTextureId.None,
                onClick = { onTexture(PageTextureId.None) },
            )
            ChoiceChip(
                label = "Paper grain",
                selected = draft.textureId == PageTextureId.PaperGrain,
                onClick = { onTexture(PageTextureId.PaperGrain) },
            )
        }

        EditorSectionLabel("Custom texture path")
        Text(
            text = "Absolute file path to import (png/jpg/webp). Copied under notebook or config textures.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        DesignTextField(
            value = importPath,
            onValueChange = onImportPathChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = "/path/to/texture.png",
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton(text = "Import", onClick = onImportCustom, enabled = !isSaving)
            GhostButton(text = "Clear custom", onClick = onClearCustom, enabled = !isSaving)
        }
        val custom = draft.customTextureRelPath
        if (!custom.isNullOrBlank()) {
            Text(
                text = "Stored: $custom",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (custom != null) {
            Text(
                text = "Custom cleared (use texture above)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        EditorSectionLabel("Paper color")
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChoiceChip(
                label = "Inherit",
                selected = draft.paperColorArgb == null,
                onClick = { onPaperColor(null) },
            )
            paperColorOptions.forEach { argb ->
                ChoiceChip(
                    label = paperLabel(argb),
                    selected = draft.paperColorArgb == argb,
                    onClick = { onPaperColor(argb) },
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        GhostButton(
            text = inheritLabel,
            onClick = onResetInherit,
            enabled = !isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
        GhostButton(
            text = if (isSaving) "Saving…" else "Save",
            onClick = onSave,
            enabled = !isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun EditorSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .clip(RoundedCornerShape(DesignRadius.card))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else ArchivalStudioPalette.HairlineRule,
                shape = RoundedCornerShape(DesignRadius.card),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

private fun paperLabel(argb: Long): String = when (argb) {
    DEFAULT_PAPER_COLOR_ARGB -> "Ivory"
    0xFFFFFFFFL -> "White"
    0xFFF4EFE4L -> "Warm"
    0xFFE8E8E8L -> "Gray"
    0xFFFFF8E7L -> "Cream"
    else -> "Color"
}
