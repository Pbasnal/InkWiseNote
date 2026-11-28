# InkWiseNote Boot-Up Architecture

This document describes what runs when the app starts, in what order, and which layer each piece belongs to. It complements [ARCHITECTURE.md](./ARCHITECTURE.md) with a process-lifecycle view.

---

## 1. High-Level Boot Phases

| Phase | When | Owner | Purpose |
|-------|------|-------|---------|
| **A. Platform pre-Application** | Before `Application.onCreate` | Android framework | Content providers, manifest wiring |
| **B. Platform bootstrap** | `Application.onCreate` | `androidApp` | Context, WorkManager, config, DI |
| **C. DI graph ready** | After `startKoin` | `shared` + host modules | Repositories, state holders, domain systems |
| **D. Side-effect wiring** | Eager Koin resolution | `androidApp` (legacy) | EventBus listeners, WorkManager workers |
| **E. UI host** | Activity / Window `onCreate` | Host (`ComposeHostActivity`, `Main.kt`) | Navigation stack, Compose tree |
| **F. Screen load** | First composition | `shared` UI | `LaunchedEffect` data refresh |

Desktop skips phases A, B (partial), and D. It runs **C → E → F** only.

---

## 2. Android Boot Sequence

```mermaid
sequenceDiagram
    participant Sys as Android System
    participant Prov as InitializationProvider
    participant App as InkWiseApplication
    participant Holders as Global Holders
    participant WM as WorkManager
    participant CFG as ConfigReader / AppState
    participant Koin as Koin Container
    participant EL as Event Listeners
    participant Act as ComposeHostActivity
    participant UI as RootNavGraph / Screens

    Sys->>Prov: ContentProvider.onCreate (WorkManager init disabled)
    Sys->>App: Application.onCreate

    App->>Holders: setAppStorageRoot(context)
    App->>Holders: setDriverContext(context)
    App->>Holders: setAppSecrets(BuildConfig)

    App->>WM: WorkManager.initialize(KoinWorkerFactory)
    Note over WM: Factory needs Koin at worker execution time,<br/>not at initialize time

    App->>CFG: ConfigReader.fromContext + runtime settings
    App->>CFG: AppState.updateState()

    App->>Koin: startKoin(sharedActualsModule, sharedModule, appModule)

    App->>EL: KoinJavaComponent.get(5 EventListeners)
    Note over EL: init { EventBus.register(this) }

    Sys->>Act: LAUNCHER intent → onCreate
    Act->>Koin: get(StateHolders, ChronicleCore, …)
    Act->>UI: setContent { RootNavGraph(...) }
    UI->>UI: LaunchedEffect → refreshChronicleNotebooks / collect Flows
```

### 2.1 Entry points (manifest)

| Component | Role | Launcher? |
|-----------|------|-----------|
| `InkWiseApplication` | Process-wide bootstrap | — |
| `ComposeHostActivity` | Compose + shared `RootNavGraph` | **Yes** (MAIN/LAUNCHER) |
| `AppMainActivity` | Legacy redirect to `SmartHomeActivity` | No |
| `SmartHomeActivity` | Legacy View-based home | No (reachable via `AppMainActivity`) |

WorkManager auto-init is **disabled** in the manifest; the app calls `WorkManager.initialize()` manually in `InkWiseApplication`.

---

## 3. Component Inventory by Layer

### 3.1 Android platform layer (`androidApp`)

| Component | File | Boot responsibility |
|-----------|------|---------------------|
| `InkWiseApplication` | `InkWiseApplication.kt` | Orchestrates full bootstrap |
| Global context holders | `AppStorage.android.kt`, `DatabaseDriver.android.kt`, `AppSecrets.android.kt` | Bridge `Context` / secrets into shared `expect` APIs |
| `ConfigReader` | `config/ConfigReader.kt` | Load `R.raw.config`, feature flags, Azure secrets |
| `AppState` | `config/AppState.kt` | Singleton LiveData mirror of config (OCR flag, note relations) |
| `appModule` | `AppModules.kt` | **Room** DB, Android repositories, ViewModels, Workers, EventBus listeners |
| Event listeners | `*EventListener.kt`, `TextNoteListener.kt` | Register on EventBus in `init`; trigger WorkManager / cleanup |
| `WorkManagerBus` | `backgroundjobs/WorkManagerBus.kt` | Enqueue OCR / TF-IDF / relation workers |
| `BackgroundOps` | `backgroundjobs/BackgroundOps.kt` | Fixed thread pool + main-thread handler (legacy) |
| `ComposeHostActivity` | `ComposeHostActivity.kt` | Resolve Koin deps, host navigation + Compose |
| Legacy activities | `SmartHomeActivity`, fragments, etc. | View-system UI; uses Room + EventBus path |

### 3.2 Shared domain / application layer (`shared`)

| Component | File | Boot responsibility |
|-----------|------|---------------------|
| `sharedActualsModule` / `desktopActualsModule` | `di/SharedActualsModule.kt`, `DesktopActualsModule.kt` | SQLDelight driver, `NotesDatabase`, platform services |
| `sharedModule()` | `di/SharedKoinModule.kt` | Repository bindings, state holders, `NoteTfIdfLogic` |
| `ChronicleCore` | `systems/chroniclecore/ChronicleCore.kt` | Starts command processor coroutine in `init` |
| `MarkdownNoteSystem` | `systems/markdownnote/MarkdownNoteSystem.kt` | Thin domain facade over ChronicleCore |
| State holders | `state/*StateHolder.kt` | Expose `Flow` / `StateFlow`; no Android types |
| `RootNavGraph` + screens | `ui/nav`, `ui/screen` | Pure Compose; receives deps from host |
| `BackgroundScheduler` | `BackgroundScheduler.kt` | In-process coroutine scheduling (not WorkManager) |

### 3.3 Desktop platform layer (`desktopApp`)

| Component | File | Boot responsibility |
|-----------|------|---------------------|
| `main()` | `desktop/Main.kt` | `startKoin` → Compose `Window` → `RootNavGraph` |
| `desktopActualsModule` | `DesktopActualsModule.kt` | JVM driver, ChronicleCore wiring (mirrors Android actuals) |

---

## 4. Dependency Injection Load Order (Android)

```
1. sharedActualsModule
   ├── createDriver()          → needs setDriverContext()
   ├── NotesDatabase (SQLDelight)
   ├── PlatformLogger, AppSecrets, BackgroundScheduler
   ├── ChronicleCoreDb, ChronicleFileSystem
   ├── ChronicleCore             → starts actor loop in init
   └── MarkdownNoteSystem

2. sharedModule()
   ├── *RepositoryImpl → SQLDelight NotesDatabase
   ├── NoteTfIdfLogic
   └── *StateHolder

3. appModule (android-only)
   ├── Room NotesDatabase ("NoteText.db")   ← separate from SQLDelight
   ├── Room DAOs
   ├── Android SmartNotebookRepository, etc.
   ├── Event listeners (EventBus side effects)
   ├── ViewModels
   └── WorkManager Workers
```

Koin creates most bindings **lazily**. Boot explicitly **eager-resolves** the five EventBus listeners in `InkWiseApplication.initializeEventListeners()` so their `init` blocks run at startup.

---

## 5. UI Host Boot (Compose path)

After DI is ready, `ComposeHostActivity.onCreate`:

1. Resolves from Koin: six state holders + `ChronicleCore`, `ChronicleFileSystem`, `MarkdownNoteSystem`
2. Computes `notesRoot = appStorageRoot() + "/notes"`
3. Maps launch `Intent` extras → initial `List<Route>` back stack
4. Calls `setContent { RootNavGraph(...) }`
5. Screens use `LaunchedEffect` to load data (e.g. `NotebookListStateHolder.refreshChronicleNotebooks()`)

Desktop `Main.kt` follows the same pattern minus Intent routing and Android-specific callbacks (`Toast`, `HandwrittenNoteContentAndroid`).

---

## 6. Parallel Legacy Pipeline (Android only)

The legacy stack is **still initialized at boot** even when the launcher is `ComposeHostActivity`:

```
Room repository mutation
    → EventBus.post(SmartNotebookSaved | HandwrittenNoteSaved | …)
        → *EventListener @Subscribe
            → WorkManagerBus.enqueue(TextParsingWorker | TextProcessingWorker | NoteRelationWorker)
                → Workers use Room DAOs + android SmartNotebookRepository
```

The new Compose / Chronicle path uses:

```
ChronicleCore.dispatch(command)
    → ChronicleEvent (SharedFlow)
    → (optional) HandwrittenNoteSaved in shared package — NOT wired to WorkManager today
```

These are **two separate event and persistence pipelines** that coexist after boot.

---

## 7. Boot Comparison: Android vs Desktop

| Concern | Android | Desktop |
|---------|---------|---------|
| Storage root | `setAppStorageRoot(context)` | Default `user.home/.inkwisenote` |
| Database | SQLDelight + **Room (legacy)** | SQLDelight only |
| DI modules | `sharedActualsModule + sharedModule + appModule` | `desktopActualsModule + sharedModule` |
| Background work | WorkManager + EventBus + BackgroundOps | `BackgroundScheduler` only |
| Config / feature flags | `ConfigReader`, `AppState` | None at boot |
| UI entry | `ComposeHostActivity` | `main()` Window |

---

## 8. Target Layer Model (recommended direction)

```
┌─────────────────────────────────────────────────────────┐
│  Platform shell (androidApp / desktopApp / iosApp)      │
│  Application, Activity, WorkManager, Context, Intents   │
└──────────────────────────┬──────────────────────────────┘
                           │ BootstrapConfig + PlatformServices
┌──────────────────────────▼──────────────────────────────┐
│  Composition root (shared/bootstrap)                    │
│  startInkWise(config): KoinApplication / AppContainer    │
└──────────────────────────┬──────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────┐
│  Domain (shared/domain, shared/systems)                 │
│  ChronicleCore, use cases, domain events, repositories  │
└──────────────────────────┬──────────────────────────────┘
                           │
┌──────────────────────────▼──────────────────────────────┐
│  Infrastructure (shared/data, platform actuals)         │
│  SQLDelight, file I/O, OCR adapters, schedulers         │
└─────────────────────────────────────────────────────────┘
```

Platform shell should **only** translate OS concepts (Context, BuildConfig, WorkManager) into domain-neutral interfaces. Domain logic must not import `android.*`, EventBus, or Room.

---

## 9. Key Source Files

| File | Layer |
|------|-------|
| `androidApp/.../InkWiseApplication.kt` | Android bootstrap orchestrator |
| `androidApp/.../AppModules.kt` | Android DI (legacy stack) |
| `androidApp/.../di/SharedActualsModule.kt` | Platform actuals + domain systems |
| `shared/.../di/SharedKoinModule.kt` | Shared DI |
| `shared/.../systems/chroniclecore/ChronicleCore.kt` | Domain command processor |
| `androidApp/.../ComposeHostActivity.kt` | Compose UI host |
| `desktopApp/.../Main.kt` | Desktop UI host |
| `androidApp/src/main/AndroidManifest.xml` | Process entry, WorkManager disable |


Boot-Up Review: InkWiseNote
Full boot documentation is in docs/BOOTSTRAP.md. Below is a staff-level review focused on design quality, separation of concerns, and how to pull domain logic out of the Android layer.
What Happens Today (Summary)
Android boot is a single imperative script in InkWiseApplication.onCreate() with no explicit phases or failure boundaries:
override fun onCreate() {
super.onCreate()

        // Phase 2: provide platform actuals to shared module
        setAppStorageRoot(this)
        setDriverContext(this)
        setAppSecrets(BuildConfig.VISION_API_KEY, BuildConfig.VISION_API_ENDPOINT)

        // Initialize WorkManager with Koin factory before any other initialization
        // This prevents the "WorkManager is already initialized" error
        val workManagerConfiguration = Configuration.Builder()
            .setWorkerFactory(getKoinWorkManagerFactory())
            .build()
        WorkManager.initialize(this, workManagerConfiguration)

        registerConfigs()

        AppState.updateState()

        startKoin {
            androidContext(applicationContext)
            modules(sharedActualsModule, sharedModule(), appModule)
        }

        // WorkManager is now initialized in InkWiseApplication.onCreate() to prevent double initialization
        // Initialize event listeners after Koin is started so they can use dependency injection
        initializeEventListeners()
    }
Desktop is much leaner — Koin, then UI:
fun main() {
startKoin {
modules(desktopActualsModule, sharedModule())
}
The launcher is ComposeHostActivity, not the legacy AppMainActivity → SmartHomeActivity path.
Layer Map: What Belongs Where
Concern
Should live in
Currently lives in
File storage root, DB driver, secrets
Platform adapter → inject into shared
Global holders (setAppStorageRoot, setDriverContext, setAppSecrets)
Note CRUD, invariants, events
shared domain (ChronicleCore, use cases)
Split: ChronicleCore in shared; legacy repos in androidApp
Persistence
One DB abstraction in shared
Two DBs on Android: SQLDelight (notes.db) + Room (NoteText.db)
Background OCR / TF-IDF
Domain commands + platform scheduler port
EventBus + WorkManager + Room DAOs in androidApp
Feature flags / config
Domain AppConfig port; platform loads JSON
ConfigReader + AppState singletons (Android-only, LiveData)
UI navigation
Host owns back stack
Correct in ComposeHostActivity / Main.kt
Reactive UI state
Shared state holders (Flow)
Correct for Compose path; legacy uses ViewModels + LiveData
Critical Design Issues
1. Two parallel application stacks boot together
   At startup Koin registers both:
   •
   New stack: SQLDelight → shared repositories → state holders → ChronicleCore
   •
   Legacy stack: Room → android repositories → EventBus listeners → WorkManager workers
   val appModule = module {
   // 1. Single instance of the Database
   single {
   Room.databaseBuilder(get(), NotesDatabase::class.java, "NoteText.db")
   .fallbackToDestructiveMigration()
   .build()
   }
   // ...
   // 4. Single instances of Event Listeners
   single { HandwrittenNoteEventListener(get()) }
   single { SmartNotebookEventListener(get()) }
   // ...
   }
   vs.
   val sharedActualsModule = module {
   single { createDriver() }
   single { NotesDatabase(get()) }
   // ...
   single<ChronicleCore> { ChronicleCore(...) }
   }
   Impact: Two sources of truth, double memory/IO cost at boot, and no clear “system of record” for the Compose UI path. Industry practice is one persistence boundary per bounded context, with a migration path — not both live indefinitely.
2. Side effects hidden in DI init blocks
   Event listeners register on EventBus in their constructors:
   class SmartNotebookEventListener(private val smartNotebookRepository: SmartNotebookRepository) {
   init {
   // Inject SmartNotebookRepository via Koin
   EventBus.getDefault().register(this)
   }
   Boot then forces their creation by resolving them from Koin and storing them in unused fields:
   private fun initializeEventListeners() {
   // Get event listeners from Koin DI
   notebookEventListner =
   KoinJavaComponent.get<SmartNotebookEventListener?>(SmartNotebookEventListener::class.java)
   // ...
   }
   Problems:
   •
   Constructing a singleton silently wires global pub/sub — hard to test and reason about
   •
   Application holds references only to prevent GC; that’s a smell
   •
   Industry pattern: explicit AppCoordinator.start() or Koin createdAtStart with a named bootstrap module, not “resolve to trigger init”
3. Global mutable singletons instead of injected ports
   Platform setup uses process-wide holders:
   fun setAppStorageRoot(context: Context) {
   AppStorageRootHolder.path = context.filesDir?.absolutePath ?: ...
   }

actual fun appStorageRoot(): String =
AppStorageRootHolder.path ?: error("App storage root not set...")
Same pattern for driver context, secrets, ConfigReader, AppState, BackgroundOps.
Impact: Order-dependent boot, no test isolation, hidden coupling. KMP best practice: pass a BootstrapConfig (or interface) into a shared AppBootstrap.start() and bind via Koin — no globals.
4. Compose path and legacy pipeline are disconnected
   Shared emits org.basnalcorp.shared.systems.handwritten.HandwrittenNoteSaved. Legacy OCR listens to a different Android EventBus type with Context and AtomicNoteEntity. Compose never bridges them — so OCR/TF-IDF workers may not run for Chronicle/Compose notes.
   That’s a boot/wiring gap, not just a feature gap: the legacy listeners start at boot but serve the wrong event stream for the new UI.
5. Fragile initialization order
   Step
   Depends on
   Risk
   WorkManager.initialize(KoinWorkerFactory)
   Koin not started yet
   Works only because factory resolves workers lazily; confusing and brittle
   AppState.updateState()
   ConfigReader.fromContext
   OK if order preserved
   startKoin
   holders set in step 1
   OK
   ChronicleCore init
   appStorageRoot() inside Koin module
   Must run after setAppStorageRoot
   Event listeners
   Koin + EventBus
   Eager get required because of init side effects
   Industry practice: one ordered bootstrap API with explicit phases and typed errors, e.g. PlatformBootstrap → DomainBootstrap → InfrastructureBootstrap → UiBootstrap.
6. UI host is a manual service locator
   ComposeHostActivity pulls ten dependencies by hand:
   val notebookListStateHolder = get<NotebookListStateHolder>(...)
   val queryListStateHolder = get<QueryListStateHolder>(...)
   // ... 8 more get<> calls
   Every new system means another line in the Activity. Prefer a single AppShellDependencies or ComposeAppController registered in Koin.
7. Defensive null handling in shared DI
   single { NotebookListStateHolder(get(), try { get<ChronicleCore>() } catch (_: Exception) { null }) }
   Catching missing bindings at graph build time hides configuration errors until runtime. ChronicleCore should always be present once actuals module is loaded, or be an explicit optional type (ChronicleCore? binding).
   What’s Working Well
1.
ChronicleCore — actor-style command processor, domain events via SharedFlow, FS + index DB — solid domain boundary and matches your CoreSystem spec.
2.
Host-owned navigation — back stack in Activity/Window, shared RootNavGraph is stateless w.r.t. navigation. Good KMP pattern.
3.
Shared actuals modules — Android and Desktop mirror each other (SharedActualsModule / DesktopActualsModule); clear template for iOS.
4.
WorkManager auto-init disabled — correct when using a custom factory; manifest change is intentional and documented.
5.
State holders — no Android types in shared state layer; screens collect Flow/StateFlow.
Recommended Target Architecture
Phase A — Introduce a shared bootstrap contract
// shared/commonMain
data class BootstrapConfig(
val storageRoot: String,
val notesRoot: String,
val secrets: AppSecrets,
val platform: PlatformInfo,
)

interface PlatformServices {
fun schedulePersistentWork(work: DomainWork)
fun log(tag: String, message: String)
}

object InkWiseBootstrap {
fun start(config: BootstrapConfig, platformModule: Module): KoinApplication
}
Android adapter:
// androidApp
fun Application.toBootstrapConfig() = BootstrapConfig(
storageRoot = filesDir.absolutePath,
notesRoot = filesDir.absolutePath + "/notes",
secrets = AppSecrets(BuildConfig.VISION_API_KEY, ...),
platform = PlatformInfo.Android,
)
Replace all setXxx() globals with Koin bindings created from BootstrapConfig.
Phase B — Collapse to one persistence + one event bus
Legacy (remove over time)
Domain (keep / grow)
Room NoteText.db
SQLDelight NotesDatabase
EventBus
ChronicleCore.events + shared domain events
*EventListener classes
DomainEventDispatcher + platform WorkScheduler
Android SmartNotebookRepository
SmartNotebookRepositoryImpl or Chronicle-only path
BackgroundOps thread pool
BackgroundScheduler + WorkManager for durable work
Boot should register one pipeline:
ChronicleCore commit
→ DomainEvent (shared)
→ PlatformEventBridge (androidApp only)
→ WorkManager.enqueue(OcrWork(noteId))
Phase C — Split Koin modules by concern
platformModule     // Context, WorkManager factory, BuildConfig → secrets
infrastructureModule // Driver, file I/O actuals, OCR adapters
domainModule       // ChronicleCore, MarkdownNoteSystem, use cases, TfIdf
dataModule         // Repository impls
presentationModule // State holders (or fold into domainModule)
legacyModule       // Room + EventBus — delete when migration done
InkWiseApplication.onCreate() becomes:
InkWiseBootstrap.start(config, listOf(platformModule, infrastructureModule, domainModule, dataModule, presentationModule))
(platformServices as AndroidPlatformServices).startBackgroundWorkers()
Phase D — Config and feature flags as a port
Move feature flags into shared:
interface FeatureFlags { fun isEnabled(feature: Feature): Boolean }
Android ConfigReader implements it. Drop AppState singleton; expose StateFlow from a small AppConfigStore if UI needs reactive flags.
Migration Priority
Priority
Action
Why
P0
Document and freeze legacy boot path scope
Avoid adding Room/EventBus dependencies to Compose features
P1
Single BootstrapConfig + remove global holders
Unblocks testing and iOS
P2
Wire HandwrittenNoteSaved (shared) → platform WorkManager bridge
Restores OCR pipeline on Compose path
P3
Retire Room + EventBus listeners from appModule
Eliminates dual DB
P4
AppShellDependencies facade for UI host
Stops Activity service-locator growth
P5
Align Android boot with Desktop (main ≈ 3 lines)
Same mental model on all platforms
Mental Model for the Team