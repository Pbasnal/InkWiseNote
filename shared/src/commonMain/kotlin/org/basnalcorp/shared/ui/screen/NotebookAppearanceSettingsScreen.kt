package org.basnalcorp.shared.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.basnalcorp.shared.systems.chroniclecore.DEFAULT_CLIP_COLOR
import org.basnalcorp.shared.systems.chroniclecore.DEFAULT_COVER_COLOR
import org.basnalcorp.shared.systems.chroniclecore.DEFAULT_PAGES_COLOR
import org.basnalcorp.shared.systems.chroniclecore.ChronicleCore
import org.basnalcorp.shared.systems.chroniclecore.NotebookAppearance
import org.basnalcorp.shared.systems.chroniclecore.NotebookCoverAnchor
import org.basnalcorp.shared.systems.chroniclecore.NotebookEmblemId
import org.basnalcorp.shared.systems.chroniclecore.NotebookTitleFontId
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.ui.LayoutContext
import org.basnalcorp.shared.ui.WindowSizeClass
import org.basnalcorp.shared.ui.component.DesignTopAppBar
import org.basnalcorp.shared.ui.component.GhostButton
import org.basnalcorp.shared.ui.component.archival.BoundNotebookCoverCard
import org.basnalcorp.shared.ui.theme.ArchivalStudioPalette
import org.basnalcorp.shared.ui.theme.DesignSpacing

private val pagesColorOptions = listOf(
    DEFAULT_PAGES_COLOR,
    0xFFF4EFE4L,
    0xFFE8E8E8L,
)

private val coverColorOptions = listOf(
    DEFAULT_COVER_COLOR,
    0xFFF4EFE4L,
    0xFFD95338L,
    0xFF25589BL,
    0xFF1E6B52L,
)

private val ribbonColorOptions = ArchivalStudioPalette.clothCoverColors.map { c ->
    (0xFF000000L or (c.value.toLong() and 0xFFFFFF))
}

private val clipColorOptions = listOf(
    DEFAULT_CLIP_COLOR,
    0xFFF2A93BL,
    0xFFD0C7B6L,
    0xFFB8332AL,
)

@Composable
fun NotebookAppearanceSettingsScreen(
    context: LayoutContext,
    notebookId: String?,
    chronicleCore: ChronicleCore?,
    configurationSystem: IConfigurationSystem?,
    onBack: () -> Unit,
    onShowToast: ((String) -> Unit)? = null,
    onAppearanceSaved: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val controller = remember(notebookId, chronicleCore, configurationSystem) {
        NotebookAppearanceSettingsController(
            notebookId = notebookId,
            chronicleCore = chronicleCore,
            configurationSystem = configurationSystem,
            scope = scope,
            onShowToast = onShowToast,
            onSaved = onAppearanceSaved,
        )
    }

    LaunchedEffect(controller) {
        controller.load()
    }

    val draft by controller.draft.collectAsState()
    val isSaving by controller.isSaving.collectAsState()

    val title = if (controller.isPerNotebook) "Notebook cover" else "Default notebook cover"

    Scaffold(
        topBar = {
            DesignTopAppBar(
                title = title,
                navigationIcon = {
                    GhostButton(text = "← Back", onClick = onBack)
                },
            )
        },
    ) { padding ->
        val isCompact = context.windowSizeClass == WindowSizeClass.Compact
        val intro = if (controller.isPerNotebook) {
            "Customize cover, spine, left clip, emblem, and title layout."
        } else {
            "New notebooks use these defaults."
        }

        if (isCompact) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                AppearancePreviewPane(
                    title = controller.previewTitle,
                    appearance = draft,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.4f)
                        .padding(DesignSpacing.layoutPaddingMobile),
                )
                AppearanceSettingsForm(
                    intro = intro,
                    draft = draft,
                    isSaving = isSaving,
                    controller = controller,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.6f)
                        .verticalScroll(rememberScrollState())
                        .padding(DesignSpacing.layoutPaddingMobile),
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                AppearanceSettingsForm(
                    intro = intro,
                    draft = draft,
                    isSaving = isSaving,
                    controller = controller,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(DesignSpacing.layoutPaddingMobile),
                )
                AppearancePreviewPane(
                    title = controller.previewTitle,
                    appearance = draft,
                    modifier = Modifier
                        .widthIn(min = 220.dp, max = 360.dp)
                        .fillMaxHeight()
                        .padding(DesignSpacing.layoutPaddingMobile),
                )
            }
        }
    }
}

@Composable
private fun AppearancePreviewPane(
    title: String,
    appearance: NotebookAppearance,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        BoundNotebookCoverCard(
            title = title,
            pageCount = 3,
            appearance = appearance,
            onClick = {},
            showPageCount = false,
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .widthIn(max = 280.dp),
        )
    }
}

@Composable
private fun AppearanceSettingsForm(
    intro: String,
    draft: NotebookAppearance,
    isSaving: Boolean,
    controller: NotebookAppearanceSettingsController,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DesignSpacing.sectionSpacing),
    ) {
        Text(
            text = intro,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionLabel("Archival presets")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ArchivalStudioPalette.clothCoverColors.forEachIndexed { index, color ->
                ColorSwatch(
                    color = color,
                    selected = false,
                    onClick = { controller.applyArchivalPreset(index) },
                )
            }
        }

        SectionLabel("Stacked pages layer")
        ColorArgbRow(
            colors = pagesColorOptions,
            selected = draft.pagesColorArgb,
            onSelect = controller::setPagesColor,
        )

        SectionLabel("Cover layer")
        ColorArgbRow(
            colors = coverColorOptions,
            selected = draft.coverColorArgb,
            onSelect = controller::setCoverColor,
        )

        SectionLabel("Ribbon / spine layer")
        ColorArgbRow(
            colors = ribbonColorOptions,
            selected = draft.ribbonColorArgb,
            onSelect = controller::setRibbonColor,
        )

        SectionLabel("Clip card layer")
        ColorArgbRow(
            colors = clipColorOptions,
            selected = draft.clipColorArgb,
            onSelect = controller::setClipColor,
        )

        SectionLabel("Emblem")
        EmblemPicker(selected = draft.emblemId, onSelect = controller::setEmblem)

        SectionLabel("Emblem position")
        AnchorPicker(selected = draft.emblemAlignment, onSelect = controller::setEmblemAlignment)

        SectionLabel("Title position")
        AnchorPicker(selected = draft.titleAlignment, onSelect = controller::setTitleAlignment)

        SectionLabel("Title font")
        TitleFontPicker(selected = draft.titleFontId, onSelect = controller::setTitleFont)

        Spacer(modifier = Modifier.height(8.dp))

        GhostButton(
            text = if (isSaving) "Saving…" else "Save",
            onClick = controller::save,
            enabled = !isSaving,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun ColorSwatch(color: Color, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(40.dp)
            .height(40.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else ArchivalStudioPalette.HairlineRule,
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
    )
}

@Composable
private fun ColorArgbRow(colors: List<Long>, selected: Long, onSelect: (Long) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        colors.forEach { argb ->
            ColorSwatch(
                color = Color(argb),
                selected = (selected and 0xFFFFFF) == (argb and 0xFFFFFF),
                onClick = { onSelect(argb) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmblemPicker(selected: NotebookEmblemId, onSelect: (NotebookEmblemId) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NotebookEmblemId.entries.forEach { emblem ->
            ChoiceChip(
                label = when (emblem) {
                    NotebookEmblemId.Botanical -> "Botanical"
                    NotebookEmblemId.Nib -> "Nib"
                    NotebookEmblemId.AppIcon -> "App icon"
                    NotebookEmblemId.None -> "None"
                },
                selected = emblem == selected,
                onClick = { onSelect(emblem) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnchorPicker(selected: NotebookCoverAnchor, onSelect: (NotebookCoverAnchor) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NotebookCoverAnchor.entries.forEach { anchor ->
            ChoiceChip(
                label = anchor.name.replace(Regex("([a-z])([A-Z])"), "$1 $2"),
                selected = anchor == selected,
                onClick = { onSelect(anchor) },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TitleFontPicker(selected: NotebookTitleFontId, onSelect: (NotebookTitleFontId) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NotebookTitleFontId.entries.forEach { font ->
            ChoiceChip(
                label = font.name,
                selected = font == selected,
                onClick = { onSelect(font) },
            )
        }
    }
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else ArchivalStudioPalette.HairlineRule,
                MaterialTheme.shapes.small,
            )
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}