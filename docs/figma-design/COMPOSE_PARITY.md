# Figma → Compose parity

Reference: [docs/figma-design/src](src).

| Figma token | Compose |
|-------------|---------|
| `--ink` | `FigmaChromeTokens.ink` / `DesignColors.textPrimary` |
| `--mat` | `DesignColors.backgroundPrimary` / `FigmaChromeTokens.mat` |
| `--paper` | `DesignColors.backgroundSecondary` / `FigmaChromeTokens.paper` |
| `--marigold` | `FigmaChromeTokens.marigold` / `DesignColors.accentWarm` |
| Primary actions | `DesignColors.primaryBase` (`#4E8F5B`) |

## Components

| Figma | Compose |
|-------|---------|
| `screen-bar` + INKWISE | `DesignTopAppBar` (`showInkwiseEyebrow`) |
| `overflow-menu` | `InkWiseLibraryOverflowDropdown`, `NotebookOverflowMenuButton` |
| `tool-dock` (top overlay) | `WritingToolDock` above pager |
| Library card meta | `BoundNotebookCoverCard` actions below cover |
| Sidebar collapse | `LibraryNavigationSidebar` `expanded` + chevron |
| `pager-controls` (top dock, right) | `NotebookPagePagerControls` in `WritingToolDock` |
| `segmented` (markdown) | `InkWiseSegmentedControl` |
| `delete-dialog` | `InkWiseConfirmDialog` |
| Glyph labels | `InkWiseGlyphs` (text affordances) |

## Screen parity checklist

- [x] Home: overflow nav + tablet sidebar + library header (`NotebookListScreen`)
- [x] Notebook: top tool dock + right-aligned pager cluster, delete page (`ChronicleNotebookScreen` + notebook components)
- [x] Handwritten single: shared `WritingToolDock`
- [x] Markdown: segmented Raw/Preview (`ChronicleNoteDetailScreen`)
- [x] Utilities: mat chrome on Search, Query*, Related, File explorer
- [x] Settings: mat chrome on cover/page surface screens
- [x] Figma prototype notebook footer/pager sync (`screens.tsx`)
- [x] JVM previews: home + notebook
- [ ] Side-by-side screenshot pass (manual — see [ROUTE_QA_MATRIX.md](ROUTE_QA_MATRIX.md))