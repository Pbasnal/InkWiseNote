# InkWiseNote: Staff Review & Systems Design Proposal

This document reviews the current architecture through the lens of **ChronicleCore** — the best-designed subsystem in the codebase — and proposes how to implement the rest of the application’s functionality using the same patterns. It complements [ARCHITECTURE.md](./ARCHITECTURE.md) (layer stack) and [BOOTSTRAP.md](./BOOTSTRAP.md) (process lifecycle).

**Audience:** engineers implementing migration away from the legacy Android stack.  
**Status:** design proposal (not yet approved for implementation).

---

## 1. Executive Summary

InkWiseNote today runs **two application models in parallel**:

| Model | Persistence | Identity | UI entry | Background work |
|-------|-------------|----------|----------|-------------------|
| **Chronicle (target)** | FS + `chronicle_notes` index | `notebookId: String`, `noteId: Long` | Compose home → Chronicle routes | `PlatformWorkScheduler` → WorkManager (partial) |
| **Legacy SmartNotebook** | SQLDelight smart books + **Room** mirror | `bookId: Long` | `SmartNotebook` / `NoteDetail` routes, View activities | EventBus → WorkManager (full pipeline) |

**ChronicleCore** already demonstrates the right shape: actor-style command processing, filesystem as source of truth, SQL index as read model, typed command results, and `SharedFlow` domain events. **MarkdownNoteSystem** shows how thin domain facades sit on top.

The gap is that OCR, TF-IDF, related-notes discovery, and standing queries still assume the legacy identity model (`bookId`, Room DAOs, EventBus). Recent bootstrap work added `InkWiseBootstrap`, `PlatformWorkScheduler`, and `ChronicleHandwrittenOcrWorker`, but only the first hop of the pipeline.

**Recommendation:** treat every major capability as a **CoreSystem** (ChronicleCore-shaped) or a **thin facade** over one, with a single **DomainEventRouter** fan-out to platform schedulers. Retire Room and EventBus once each capability has a Chronicle-native path. Do not extend the legacy stack.

---

## 2. What ChronicleCore Gets Right

ChronicleCore (`shared/.../systems/chroniclecore/`) is the reference implementation. Extract these **non-negotiable principles** for all new systems.

### 2.1 CoreSystem contract

```
┌─────────────────────────────────────────────────────────────┐
│  CoreSystem                                                  │
│  • Single-threaded command loop (Channel + actor coroutine) │
│  • Commands carry CompletableDeferred replies               │
│  • Mutations: FS step → DB step (index), with FS rollback   │
│  • Reads: served from index DB or FS as appropriate         │
│  • events: SharedFlow<DomainEvent> (in-process, ordered)    │
│  • No android.*, EventBus, Room, or UI imports            │
└─────────────────────────────────────────────────────────────┘
```

**Why it works**

- **Ordering:** one consumer on the command channel eliminates races on notebook/note mutations.
- **Source of truth:** markdown bodies live in `{notesRoot}/{notebookId}/{noteId}.md`; `chronicle_notes` is an index only.
- **Explicit failure:** `ChronicleCommandResult` (Success / Failure / FailButRetry) plus `ChronicleEvent.OperationFailed` give UI actionable feedback.
- **Optimistic concurrency:** `expectedLastModified` on updates prevents silent overwrites.
- **Testability:** `ChronicleFileSystem` and `ChronicleCoreDb` are interfaces; impls are swappable.

### 2.2 Thin facades

`MarkdownNoteSystem` does not duplicate Chronicle logic — it sets `note_type` frontmatter and delegates. New note kinds should follow the same rule: **one CoreSystem owns persistence; facades only add type-specific defaults.**

### 2.3 Sidecar files for binary / structured data

Handwritten Chronicle notes use:

- `{noteId}.md` — frontmatter + body (owned by ChronicleCore)
- `{noteId}.strokes.json` — stroke payload (`StrokeStorage`)
- `{noteId}.ocr.txt` — OCR sidecar (Android worker, not yet in shared domain)

This mirrors how markdown is FS-primary with DB index. **Any derived artifact (OCR text, TF-IDF terms, thumbnails) should be either a sidecar file or an index table keyed by `(notebookId, noteId)` — never Room.**

### 2.4 Bootstrap integration (current)

Post-refactor boot path:

```
InkWiseBootstrap.start(BootstrapConfig)
  → infrastructureModule (ChronicleCore, SQLDelight, …)
  → sharedModule (repositories, state holders)
  → androidPlatformModule (InkWiseAppConfig, PlatformWorkScheduler)
  → legacyModule (Room, EventBus — to delete)
```

Platform shell translates OS concepts into ports (`BootstrapConfig`, `PlatformWorkScheduler`, `InkWiseAppConfig`). Domain stays in `shared`.

---

## 3. Application Capability Map

What the product must do, and which stack owns it today.

| Capability | User-visible behavior | Chronicle path today | Legacy path today | Shared logic exists? |
|------------|----------------------|----------------------|-------------------|----------------------|
| **Notebook list** | Home shows notebooks | `ChronicleCore.listNotebooks()` | `SmartNotebookRepository.getAll()` | Partial (dual UI in `NotebookListScreen`) |
| **Create notebook** | FAB → name → notes | `ChronicleCore.createNotebook()` | `SmartNotebookStateHolder` + SQLDelight | Yes |
| **Markdown notes** | Edit title/body | `MarkdownNoteSystem` + `ChronicleNoteDetailScreen` | `TextNoteFragment` / SQLDelight text notes | Yes (Compose) |
| **Handwritten notes** | Draw strokes | `ChronicleHandwrittenNoteScreen` + `DrawingSurface` | `HandwrittenNoteContentAndroid` + `DrawingView` + Room | Partial |
| **OCR** | Ink → searchable text | `ChronicleHandwrittenOcrWorker` → `.ocr.txt` | `TextParsingWorker` → Room `note_ocr_text` | `DigitalInkRecognizerService` (Android) |
| **Text indexing (TF-IDF)** | Terms for search | **Not wired** | `TextProcessingWorker` → `NoteTfIdfLogic` | **Yes** (`shared/tfidf`) |
| **Related notes** | Graph of similar notebooks | **Not wired** (uses `bookId: Long`) | `NoteRelationWorker` + `note_relation` | SQLDelight table exists |
| **Standing queries** | Saved search queries | `QueryListScreen` + SQLDelight | Same | Yes |
| **Full-text search** | Search screen | Unclear / partial | `NoteSearchViewModel` + Room | Partial |
| **File explorer** | Browse files | `FileExplorerStateHolder` + FS | Legacy activity | Yes |
| **Admin / debug** | Raw DB views | `AdminScreen` (Compose) | `AdminActivity` + Room DAOs | Partial |
| **Config / features** | Flags, templates, canvas | `InkWiseAppConfig` port | `ConfigReader` singleton | Port + Android adapter |

**Identity mismatch (root cause of dual pipelines)**

| Concept | Chronicle | Legacy |
|---------|-----------|--------|
| Notebook key | `notebookId: String` (directory name) | `bookId: Long` (SQLDelight / Room) |
| Note key | `noteId: Long` (global) | `noteId: Long` (per smart book) |
| Notebook metadata | Implicit from FS | `SmartBookEntity`, pages table |
| OCR storage | `.ocr.txt` sidecar | `note_ocr_text` Room table |
| Term index | `note_term_frequency` SQLDelight (unused by Chronicle) | Room + worker |

Until identity and derived-data storage align, **every background worker will need two implementations**.

---

## 4. Current State Assessment

### 4.1 What's working

1. **ChronicleCore** — production-quality domain boundary for markdown-centric notebooks.
2. **Compose host + `RootNavGraph`** — host-owned back stack; shared UI is platform-agnostic.
3. **Bootstrap unification** — `InkWiseBootstrap`, `BootstrapConfig`, `AppShellDependencies`.
4. **Config port** — `InkWiseAppConfig` / `FeatureFlags`; Android adapter over JSON config.
5. **Chronicle handwritten UI** — pure Compose `DrawingSurface`, stroke sidecar, autosave debounce.
6. **SQLDelight shared schema** — repositories, `NoteTfIdfLogic`, `note_text`, `chronicle_notes`, `note_relation` already in `shared`.

### 4.2 What's fragile

1. **Dual home list** — `NotebookListScreen` switches between Chronicle list and legacy `SmartNotebook` list; confusing mental model.
2. **Handwritten fork** — Chronicle uses Compose strokes; legacy `NoteDetail` embeds `DrawingView` + Room metadata sync.
3. **OCR pipeline split** — Chronicle writes `.ocr.txt`; legacy writes Room; `TextProcessingWorker` never runs for Chronicle saves.
4. **Event models split** — `ChronicleEvent` vs `Events.HandwrittenNoteSaved` (Android) vs `HandwrittenNoteSaved` (shared callback). No unified router.
5. **`HandwrittenNoteSaved` callback** — UI invokes platform scheduler directly instead of flowing through a domain event bus (acceptable short-term; should converge on `ChronicleEvent` extensions or a dedicated system event).
6. **Related notes** — `RelatedNotesStateHolder` keys on `bookId: Long` and SQLDelight `note_relation`; incompatible with Chronicle notebook IDs without a mapping layer.
7. **Room + EventBus boot cost** — `legacyModule` still `createdAtStart` for five listeners though launcher is Compose-only.

### 4.3 Architectural smells to avoid repeating

| Smell | Legacy example | Chronicle counter-pattern |
|-------|----------------|---------------------------|
| Hidden side effects in `init` | EventBus.register in listener constructors | Explicit `createdAtStart` or event router subscription |
| GC retention hacks | Application held listener refs | Koin `createdAtStart` or router owns lifecycle |
| DAO in UI | `AtomicNoteEntitiesDao` in Compose (removed) | Commands through CoreSystem only |
| Global singletons | `ConfigReader.getInstance()` | `InkWiseAppConfig` via Koin |
| Implicit pub/sub | EventBus stringly events | Typed `SharedFlow` events |

---

## 5. Target Architecture

### 5.1 Layer model

```
┌──────────────────────────────────────────────────────────────┐
│ Platform shell (androidApp / desktopApp / iosApp)             │
│ WorkManager, Context, config load, ML Kit / Azure adapters    │
└────────────────────────────┬─────────────────────────────────┘
                             │ ports only
┌────────────────────────────▼─────────────────────────────────┐
│ Bootstrap: InkWiseBootstrap, BootstrapConfig, AppShellDependencies│
└────────────────────────────┬─────────────────────────────────┘
                             │
┌────────────────────────────▼─────────────────────────────────┐
│ Domain systems (shared/systems/*)                              │
│ ChronicleCore, HandwrittenNoteSystem, NoteTextSystem,        │
│ SearchIndexSystem, RelationDiscoverySystem, QuerySystem        │
└────────────────────────────┬─────────────────────────────────┘
                             │ DomainEventRouter
┌────────────────────────────▼─────────────────────────────────┐
│ Infrastructure (shared/data, platform actuals)                 │
│ SQLDelight indices, ChronicleFileSystem, OCR adapters,       │
│ BackgroundScheduler, PlatformWorkScheduler                     │
└──────────────────────────────────────────────────────────────┘
```

### 5.2 CoreSystem roster

Each system follows the ChronicleCore shape. Facades are optional.

```mermaid
flowchart TB
    subgraph CoreSystems["Domain CoreSystems (shared)"]
        CC[ChronicleCore]
        HNS[HandwrittenNoteSystem]
        NTS[NoteTextSystem]
        SIS[SearchIndexSystem]
        RDS[RelationDiscoverySystem]
        QS[QuerySystem]
    end

    subgraph Storage["Storage"]
        FS[(Chronicle FS)]
        IDX[(SQLDelight indices)]
    end

    CC --> FS
    CC --> IDX
    HNS --> CC
    HNS --> FS
    NTS --> FS
    NTS --> IDX
    SIS --> IDX
    RDS --> IDX
    QS --> IDX

    CC -->|ChronicleEvent| Router[DomainEventRouter]
    HNS -->|HandwrittenNoteCommitted| Router
    NTS -->|NoteTextExtracted| Router
    SIS -->|IndexUpdated| Router
    RDS -->|RelationsUpdated| Router
```

#### ChronicleCore (exists — extend lightly)

**Owns:** notebook directories, markdown note files, `chronicle_notes` index, resync.  
**Extend:** emit richer events when `note_type` frontmatter changes; optional `NoteRenamed` if filenames ever change.

#### HandwrittenNoteSystem (new — elevate from screen logic)

**Owns:** stroke sidecar lifecycle, coordination with ChronicleCore body updates, pen/canvas config from `HandwrittenConfig` / `InkWiseAppConfig`.

**Commands (proposal):**

```kotlin
sealed interface HandwrittenCommand {
    data class SaveStrokes(val notebookId: String, val noteId: Long, val strokes: List<Stroke>, val expectedLastModified: Long, val reply: CompletableDeferred<...>)
    data class LoadStrokes(val notebookId: String, val noteId: Long, val reply: CompletableDeferred<List<Stroke>>)
}
```

**Behavior:**

1. Validate notebook/note exist via ChronicleCore read commands.
2. Write `{noteId}.strokes.json` via `StrokeStorage` (FS step).
3. Update markdown body strokes block via ChronicleCore `updateNote` (DB+FS step).
4. Emit `HandwrittenNoteCommitted(notebookId, noteId, strokesHash, isAutosave)`.

**Move out of UI:** autosave debounce stays in Compose; **commit** goes through this system so OCR/search can subscribe to one event.

#### NoteTextSystem (new — unified OCR + text extraction)

**Owns:** derived plain text for every note kind, stored in SQLDelight `note_text` (already defined) **and/or** `.ocr.txt` sidecar for debug/export parity.

**Why a system, not just a worker:** OCR is multi-step (read strokes → recognize → hash check → persist → emit). Workers are platform **adapters** that run heavy ML Kit / Azure steps; the system owns idempotency and index updates.

**Commands:**

```kotlin
data class ExtractText(val notebookId: String, val noteId: Long, val contentHash: String, val reply: ...)
data class GetExtractedText(val noteId: Long, val reply: ...)
```

**Platform adapter:**

```kotlin
interface InkRecognitionPort {
    suspend fun recognizeStrokes(strokes: List<Stroke>): String?
    suspend fun recognizeBitmap(imagePath: String): String?  // Azure path
}
```

Android: ML Kit + Azure behind this port. Desktop: stub or cloud API. Tests: fake port.

**Worker shape:** `ChronicleHandwrittenOcrWorker` becomes a thin shell calling `NoteTextSystem.dispatch(ExtractText)` after loading strokes — or the system schedules via `PlatformWorkScheduler` and worker only runs the port.

#### SearchIndexSystem (new — wraps NoteTfIdfLogic)

**Owns:** term-document index in `note_term_frequency` SQLDelight.

**Trigger:** subscribe to `NoteTextSystem` events (`NoteTextExtracted`).

**Commands:**

```kotlin
data class IndexNote(val noteId: Long, val terms: List<String>, ...)
data class RemoveNote(val noteId: Long, ...)
data class QuerySimilar(val terms: Set<String>, ...): Map<String, Set<Long>>  // term → noteIds
```

**Reuse:** existing `NoteTfIdfLogic` — already in `commonMain`. Replace Android `NoteTfIdfLogic` duplicate in `legacyModule`.

#### RelationDiscoverySystem (new)

**Owns:** `note_relation` SQLDelight table; computes related **notebook pairs** from TF-IDF similarity.

**Identity shift:** relations should be stored as `(notebook_id_a, notebook_id_b)` strings OR `(note_id_a, note_id_b)` with notebook context — **not** `book_id: Long`. Migration must map or rebuild.

**Commands:**

```kotlin
data class DiscoverRelations(val notebookId: String, val noteId: Long, ...)
data class GetRelatedNotebooks(val notebookId: String, ...): List<String>
```

**UI:** `RelatedNotesScreen` takes `notebookId: String` route param; state holder reads from this system.

#### QuerySystem (thin — mostly exists)

**Owns:** standing queries CRUD + evaluation against `SearchIndexSystem`.

**Today:** `QueryRepository` + screens. Refactor to actor only if query evaluation becomes concurrent/contended; otherwise repository + `BackgroundScheduler` is sufficient.

### 5.3 DomainEventRouter

Single subscription point replacing EventBus for new code.

```kotlin
class DomainEventRouter(
    chronicleCore: ChronicleCore,
    handwrittenSystem: HandwrittenNoteSystem,
    noteTextSystem: NoteTextSystem,
    searchIndexSystem: SearchIndexSystem,
    relationSystem: RelationDiscoverySystem,
    private val platformScheduler: PlatformWorkScheduler,
    private val backgroundScheduler: BackgroundScheduler,
    scope: CoroutineScope,
) {
    init {
        scope.launch {
            merge(
                chronicleCore.events,
                handwrittenSystem.events,
                noteTextSystem.events,
                // ...
            ).collect { event -> route(event) }
        }
    }
}
```

**Routing rules (proposal):**

| Event | In-process action | Durable action (Android) |
|-------|-------------------|--------------------------|
| `HandwrittenNoteCommitted` | — | `PlatformWorkScheduler.scheduleTextExtraction` |
| `NoteTextExtracted` | `SearchIndexSystem.index` | optional follow-up |
| `IndexUpdated` (note) | `RelationDiscoverySystem.discover` | `scheduleRelationDiscovery` |
| `ChronicleEvent.NoteDeleted` | `SearchIndexSystem.remove`, cleanup sidecars | cancel work tags |
| `ChronicleEvent.NotebookDeleted` | cascade deletes in indices | — |

Desktop: `PlatformWorkScheduler` remains no-op; router uses `BackgroundScheduler` for all steps.

**Boot wiring:** `single(createdAtStart = true) { DomainEventRouter(...) }` in `infrastructureModule` or `domainModule` — explicit, testable, no EventBus.

---

## 6. Data Model Unification

### 6.1 Canonical identity

**Proposal:** Chronicle identity is canonical.

| Entity | Canonical key | Legacy mapping (temporary) |
|--------|---------------|----------------------------|
| Notebook | `notebookId: String` | `bookId: Long` via migration table `legacy_book_map(book_id, notebook_id)` |
| Note | `noteId: Long` (global) | Same numeric ID if migration preserves IDs |

Home screen lists **only** Chronicle notebooks after Phase 2. Legacy smart books become read-only import source.

### 6.2 Derived data placement

| Artifact | Primary store | Index |
|----------|---------------|-------|
| Markdown body | `.md` file | `chronicle_notes` |
| Strokes | `.strokes.json` | pointer in `.md` body block |
| OCR / extracted text | `note_text` SQLDelight | optional `.ocr.txt` mirror for FS backup |
| Term frequencies | `note_term_frequency` | per `note_id` |
| Relations | `note_relation` | refactor columns to string notebook IDs |
| Thumbnails (legacy) | `.png` sidecar | drop after Compose preview uses stroke render |

### 6.3 SQLDelight vs Room

| Database | Role | Fate |
|----------|------|------|
| SQLDelight `notes.db` | App indices + legacy smart book tables | **Keep** — consolidate Chronicle + search indices here |
| SQLDelight `chronicle_notes` | Chronicle index | **Keep** |
| Room `NoteText.db` | Legacy OCR, relations, handwritten metadata | **Delete** after migration |

---

## 7. UI & Navigation Convergence

### 7.1 Route simplification (target)

| Current route | Target |
|---------------|--------|
| `Route.Home` | Unchanged |
| `Route.InitNote(chronicleNotebookId)` | Primary create flow |
| `Route.InitNote(workingPath)` without Chronicle ID | **Remove** — always create Chronicle notebook first |
| `Route.SmartNotebook(bookId)` | **Remove** — replace with `ChronicleNoteDetail` / list in notebook |
| `Route.NoteDetail(bookId, …)` | **Remove** — handwritten/text via Chronicle routes only |
| `Route.ChronicleHandwrittenNoteDetail` | Keep |
| `Route.ChronicleNoteDetail` | Keep |
| `Route.RelatedNotes(bookId: Long)` | `RelatedNotes(notebookId: String)` |
| `Route.ChronicleTest` | Dev-only; remove from production nav |

### 7.2 Platform-specific UI

| Concern | Approach |
|---------|----------|
| Handwritten rendering | `DrawingSurface` (Compose Multiplatform) — **delete** `DrawingView` / `HandwrittenNoteContentAndroid` after parity |
| Toast / permissions | Host callbacks (already pattern) |
| ML Kit OCR | Android `InkRecognitionPort` impl only |

### 7.3 State holders

State holders remain valid for **read models**. They should:

- Depend on CoreSystem **read APIs** or query interfaces — not DAOs directly where avoidable.
- `NotebookListStateHolder` — Chronicle-only; drop `SmartNotebookRepository` fallback.
- `RelatedNotesStateHolder` — `notebookId: String` + `RelationDiscoverySystem`.

---

## 8. Background Work Strategy

### 8.1 Two schedulers (already established)

| Scheduler | Use when |
|-----------|----------|
| `BackgroundScheduler` | In-process, same session, < few seconds, must complete before exit |
| `PlatformWorkScheduler` | Durable, OS-managed, survives process death (Android WorkManager) |

### 8.2 Work units become idempotent commands

Legacy workers embed business logic. Target:

```
WorkManager Worker.doWork()
  → parse work spec (notebookId, noteId)
  → noteTextSystem.dispatch(ExtractText(...)).await()
  → return Result from ChronicleCommandResult equivalent
```

Worker contains **no** Room, no TF-IDF math, no relation graph logic.

### 8.3 Proposal: unified work spec

```kotlin
data class DomainWorkSpec(
    val kind: WorkKind,  // ExtractText, IndexNote, DiscoverRelations
    val notebookId: String,
    val noteId: Long,
    val contentHash: String? = null,
)
```

Android enqueues JSON-encoded spec; router or worker dispatches to the right CoreSystem.

---

## 9. Implementation Phases

Estimates assume one engineer familiar with the codebase. Parallelize cautiously — identity migration (Phase 1) blocks most downstream work.

### Phase 0 — Freeze & instrument (1 week) ✅ largely done

- [x] Unified bootstrap (`InkWiseBootstrap`)
- [x] Isolate `legacyModule`
- [x] `InkWiseAppConfig` port
- [x] `PlatformWorkScheduler` + `ChronicleHandwrittenOcrWorker` (OCR only)
- [ ] Add metrics/logging on `ChronicleCore.events` and legacy EventBus to measure legacy traffic before cutover

### Phase 1 — Identity & home convergence (2–3 weeks)

**Goal:** Single notebook list; Chronicle IDs everywhere in Compose nav.

1. Add `legacy_book_map` SQLDelight migration (if legacy data must be preserved).
2. `NotebookListScreen` — remove legacy list branch; always Chronicle.
3. `InitNoteScreen` — remove SmartNotebook create path.
4. Extend `Route.RelatedNotes` to accept `notebookId: String` (parallel route during migration).
5. **Do not delete Room yet** — read-only import tool optional.

**Exit criteria:** New users never touch `bookId: Long` routes.

### Phase 2 — HandwrittenNoteSystem (2 weeks)

1. Extract commit logic from `ChronicleHandwrittenNoteScreen` into `HandwrittenNoteSystem`.
2. Replace `onHandwrittenNoteSaved` callback with `HandwrittenNoteCommitted` event on system `SharedFlow`.
3. UI: screen calls `handwrittenSystem.saveStrokes(...)` instead of direct `StrokeStorage` + `chronicleCore.updateNote`.
4. Delete duplicate save logic in screen.

**Exit criteria:** Handwritten saves flow through one command API; tests cover FS + Chronicle index consistency.

### Phase 3 — NoteTextSystem + OCR unification (3 weeks)

1. Implement `NoteTextSystem` with `note_text` SQLDelight persistence.
2. `InkRecognitionPort` on Android; inject into system.
3. Refactor `ChronicleHandwrittenOcrWorker` to call `NoteTextSystem`.
4. Bridge legacy: `TextParsingWorker` delegates to same system with `legacy_book_map` lookup (temporary).
5. Emit `NoteTextExtracted(noteId, notebookId, textHash)`.

**Exit criteria:** Chronicle handwritten save → searchable text in SQLDelight without Room.

### Phase 4 — SearchIndexSystem (1–2 weeks)

1. Actor wrapper over `NoteTfIdfLogic`.
2. Subscribe in `DomainEventRouter` to `NoteTextExtracted`.
3. Wire `SearchScreen` to query index (replace Room search ViewModel).
4. Delete Android duplicate `NoteTfIdfLogic` in legacy module.

**Exit criteria:** TF-IDF updates on Chronicle path end-to-end.

### Phase 5 — RelationDiscoverySystem (2 weeks)

1. Migrate `note_relation` schema to string notebook IDs (or note-pair with notebook context).
2. Implement discovery commands; port `NoteRelationWorker` logic into system.
3. Update `RelatedNotesScreen` + state holder.
4. Router: `IndexUpdated` → discovery command → `RelationsUpdated` event.

**Exit criteria:** Related notes work from Chronicle home notebook.

### Phase 6 — Legacy retirement (2–3 weeks)

1. Remove `HandwrittenNoteContentAndroid`, `DrawingView`, legacy handwritten fragments.
2. Remove `SmartHomeActivity`, `AppMainActivity`, View-based notebooks from manifest.
3. Delete `legacyModule` (Room, EventBus listeners, legacy ViewModels).
4. Drop `note_ocr_text` Room schema; remove `AppState` LiveData bridge.
5. Archive one-time import from Room → Chronicle FS if needed.

**Exit criteria:** `androidApp` has no Room dependency; `grep EventBus` only in tests/history.

### Phase 7 — Desktop & iOS parity (ongoing)

- Desktop: `BackgroundScheduler`-only pipeline (no WorkManager).
- iOS: bootstrap + `InkRecognitionPort` (Vision framework) when targeting iOS host.

---

## 10. Testing Strategy

| Layer | Approach |
|-------|----------|
| CoreSystem | In-memory `ChronicleFileSystem` fake + SQLite in-memory driver; command/reply integration tests |
| DomainEventRouter | Test collector on event flows; verify routing table |
| PlatformWorkScheduler | Fake recording scheduler; assert specs enqueued |
| UI | Compose tests on screens with fake systems injected via Koin test module |
| Migration | Fixture notebooks in legacy SQLDelight; assert Chronicle FS + index after import |

**ChronicleCore already sets the bar:** tests should dispatch commands, never poke DAOs from UI tests.

---

## 11. Risks & Mitigations

| Risk | Impact | Mitigation |
|------|--------|------------|
| Identity migration data loss | High | FS export + `legacy_book_map`; destructive migration only with user consent |
| OCR parity (ML Kit vs Azure) | Medium | `InkRecognitionPort` with fallback chain like legacy worker |
| Relation schema change | Medium | Versioned SQLDelight migration; backfill from TF-IDF recompute |
| Scope creep on DrawingSurface | Medium | Phase 2 defers View deletion until stroke UX parity verified |
| WorkManager ordering | Low | Use unique work names per `(notebookId, noteId, kind)` |
| Dual-boot memory cost until Phase 6 | Low | `legacyModule` lazy-load optional — only start if legacy activity launched |

---

## 12. Decision Log (open items)

| # | Question | Recommendation |
|---|----------|----------------|
| D1 | Global `noteId` allocation — Chronicle uses FS max+1? | Keep current ChronicleCore allocator; document in ADR |
| D2 | Store OCR only in SQLDelight or keep `.ocr.txt`? | Both: SQLDelight for queries; sidecar for FS backup/export |
| D3 | One `notes.db` or separate Chronicle index DB? | Single SQLDelight database (already the case) |
| D4 | EventBus bridge during migration? | No new EventBus posts; one-way adapter from legacy worker to `NoteTextSystem` only |
| D5 | Smart book **pages** model vs flat Chronicle dirs? | Flat Chronicle dirs are canonical; pages become notebook-internal ordering via filename or frontmatter if needed later |

---

## 13. Summary: ChronicleCore as Template

When implementing any feature, ask:

1. **What is the source of truth?** → Filesystem or explicit user-facing artifact.
2. **What is the index?** → SQLDelight table keyed by Chronicle identity.
3. **What are the commands?** → Typed sealed interface with `CompletableDeferred` replies.
4. **What events does success/failure emit?** → `SharedFlow`, consumed by router — not EventBus.
5. **What is platform-specific?** → Port + adapter (OCR, durable scheduler) — not business rules in `androidApp`.
6. **Can UI call this directly?** → Only through system suspend APIs; screens never touch storage.

Following this checklist for OCR, search, relations, and queries completes the migration **without inventing a second architecture**. ChronicleCore already proved the pattern works in production code — the remaining work is **mechanical expansion**, not greenfield design.

---

## 14. Key References

| Topic | Location |
|-------|----------|
| ChronicleCore actor | `shared/.../systems/chroniclecore/ChronicleCore.kt` |
| Markdown facade | `shared/.../systems/markdownnote/MarkdownNoteSystem.kt` |
| Handwritten UI (to slim) | `shared/.../ui/screen/ChronicleHandwrittenNoteScreen.kt` |
| TF-IDF (reuse) | `shared/.../tfidf/NoteTfIdfLogic.kt` |
| OCR sidecar worker | `androidApp/.../ocr/worker/ChronicleHandwrittenOcrWorker.kt` |
| Bootstrap | `shared/.../bootstrap/InkWiseBootstrap.kt` |
| Legacy stack (delete target) | `androidApp/.../di/LegacyModule.kt` |
| Boot lifecycle | [BOOTSTRAP.md](./BOOTSTRAP.md) |
| Layer stack | [ARCHITECTURE.md](./ARCHITECTURE.md) |
