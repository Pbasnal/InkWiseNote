# Route QA matrix (manual)

Run Compose on **phone (Compact)** and **tablet (Expanded)**. Compare structure to `docs/figma-design` where listed.

| Route | Phone checks | Tablet checks |
|-------|----------------|---------------|
| Home | Overflow menu; Find → Search; FAB create; delete card dialog | Persistent sidebar; grid + section header |
| Search | Mat chrome; INKWISE eyebrow; min-length hint | Same |
| Query list / new / results | Back glyph; mat background | Same |
| Chronicle notebook | Bottom tool dock; footer pager **right**; delete page (bar + overflow) | Reduced page peek; dock + footer |
| Markdown note | Raw/Preview segmented control; Save on raw | Same |
| Handwritten note | Shared WritingToolDock; workspace mat | Same |
| Init new page | Mat chrome; markdown/handwritten cards | Same |
| Related | Empty + results cards | Same |
| File explorer | Refresh; list navigation | Same |
| Cover / page settings | Mat chrome; preview cards | Two-column where applicable |
| Admin stub | EmptyState + Figma mat | Same |
| Chronicle test | Primary buttons; utility label | Same |

**Notebook acceptance (Phase 0)**

- Prev / index / Next grouped on the **right** in the footer
- Compact canvas uses **full width** (no side peek)
- Delete page visible with confirmation dialog

**Visual pass**

```bash
cd docs/figma-design && pnpm dev
```

JVM previews:

```bash
./gradlew :shared:compileKotlinJvm
```

Open `NotebookListScreenPreview.jvm.kt` and `ChronicleNotebookScreenPreview.jvm.kt` in the IDE preview panel.