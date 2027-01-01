# ParcelView — Architecture Guide for Claude

This file is the primary reference for all architecture decisions in this project. Read it before writing any code.

---

## Project Overview

ParcelView is a Kotlin Multiplatform app targeting **Android** and **iOS** (primary), with **Web (Wasm) as best-effort**. The UI is built entirely with Compose Multiplatform. The build uses the **Kotlin Toolchain** (formerly Amper), not Gradle.

---

## Tech Stack

| Concern | Library |
|---|---|
| Build | Kotlin Toolchain 0.15.0 (`./kotlin`), `module.yaml` per module |
| UI | Compose Multiplatform |
| Navigation | `androidx.navigation3` (already integrated) |
| DI | Koin (`koin-core`, `koin-compose`, `koin-compose-viewmodel`) |
| State management | MVI — ViewModel + StateFlow |
| Async | Kotlin Coroutines |

---

## Build (Kotlin Toolchain)

There is **no Gradle**. Do not run `gradle`/`./gradlew` or add `build.gradle.kts` files.

```shell
./kotlin build                 # build everything
./kotlin test                  # run tests (Wasm tests are not supported by the Toolchain yet)
./kotlin show modules          # list modules
./kotlin run -m androidApp     # or iosApp / webApp
```

- `project.yaml` lists modules; `core/*` and `feature/*/*` are globs, so a new feature or core module only needs a `module.yaml`.
- Each module has a `module.yaml`. Shared configuration lives in templates in `build-logic/`, applied with `apply: [ //build-logic/<name>.module-template.yaml ]`. Put new templates there too:

| Template | Contents | Applied by |
|---|---|---|
| `common.module-template.yaml` | Kotlin version | everything (via other templates) |
| `android.module-template.yaml` | Android `compileSdk` / `minSdk` | `androidApp`, `kmp-lib` |
| `kmp-lib.module-template.yaml` | base for `kmp/lib` modules | `composeApp`, `core/*`, feature templates |
| `compose.module-template.yaml` | Compose version + foundation/material3/ui | every module with UI |
| `feature-public.module-template.yaml` | serialization + `core-navigation` (exported) | `feature/*/*-public` |
| `feature-impl.module-template.yaml` | compose, `core-ui`, `koin-compose-viewmodel`, lifecycle-viewmodel, icons | `feature/*/*-impl` |
| `feature-wiring.module-template.yaml` | compose, `koin-core`, `koin-compose-viewmodel` | `feature/*/*-wiring` |

- Templates cannot declare `product:`, so every `kmp/lib` module declares `platforms: [ android, iosArm64, iosSimulatorArm64, wasmJs ]` itself.
- Library versions live in `gradle/libs.versions.toml` (referenced as `$libs.<key>`). Compose libraries come from the built-in `$compose.*` catalog; Kotlin/Compose versions are set in the templates. Never put literal Maven coordinates in a `module.yaml`.
- **Module names are directory basenames and must be unique** across the project. That's why feature modules are `<feature>-public` / `<feature>-impl` / `<feature>-wiring`, not `public` / `impl` / `wiring`.
- Module dependencies use root-relative paths: `- //feature/parcels/parcels-public`. Mark a dependency `exported` only when its types appear in this module's public API.
- Source layout: `src/` (common), `src@android/`, `src@ios/`, `src@wasmJs/`, `test/`. Compose resources go in `composeResources/` at the module root.
- iOS: `iosApp/module.xcodeproj` is required by the Toolchain (its `Build Kotlin` phase calls `kotlin tool xcode-integration`). Swift code lives in `iosApp/src/` and imports the `KotlinModules` framework.
- IDE: Android Studio (2026.2+) or IntelliJ IDEA (EAP), with the Kotlin Toolchain plugin. Open the project via `project.yaml`. If the IDE tries a Gradle sync, delete the stale Gradle files in `.idea/` (`gradle.xml`, old `*.iml` / `modules.xml`) and reopen. Shared run configurations for `androidApp`, `iosApp`, `webApp` and `build all` live in `.run/`.

---

## Module Structure

```
parcelview-app/
├── project.yaml
├── build-logic/                    # *.module-template.yaml: shared module configuration
├── gradle/libs.versions.toml       # version catalog (kept; no Gradle build)
├── androidApp/                     # android/app: ParcelViewApplication (starts Koin), MainActivity, AndroidManifest, res/
├── iosApp/                         # ios/app: module.xcodeproj, SwiftUI entry, MainViewController.kt
├── webApp/                         # wasm-js/app: main(), resources/index.html
├── composeApp/                     # kmp/lib: App() nav host, root Koin init (initKoin); depends on public + wiring only
├── core/
│   ├── core-ui/                    # ParcelViewTheme, design system components
│   └── core-navigation/            # exports the Nav3 runtime (NavKey); shared nav utilities
└── feature/
    ├── parcels/
    │   ├── parcels-public/         # shared contract: NavKeys (ParcelsList, ParcelDetail), domain models, repository interfaces
    │   ├── parcels-impl/           # ViewModels, use cases, screens, repository impl, internal mappers
    │   └── parcels-wiring/         # Koin module + Nav3 entry installer (parcelsEntries)
    ├── scanner/
    │   ├── scanner-public/
    │   ├── scanner-impl/
    │   └── scanner-wiring/
    └── settings/
        ├── settings-public/
        ├── settings-impl/
        └── settings-wiring/
```

### Public / Impl / Wiring split

Every feature has three modules:

- **`<feature>-public`** — the shared contract: `NavKey` types and public entry contracts, domain models needed outside the feature, repository interfaces. Keep this minimal.
- **`<feature>-impl`** — the feature itself: ViewModels, use cases, screen Composables, UI state, repository implementations, internal mappers, business logic.
- **`<feature>-wiring`** — integration glue only: the feature's Koin module (DI bindings) and its Nav3 entry installer (`EntryProviderScope<NavKey>.<feature>Entries(...)`, mapping its NavKeys to impl screens). Keep it thin: no business logic, no UI beyond calling impl screens.

### Dependency direction

```
androidApp / iosApp / webApp → composeApp → feature/*/*-wiring → feature/*/*-impl → feature/*/*-public → core/*
                                    │                 └──────────────────────────────────→ feature/*/*-public
                                    └──→ feature/*/*-public
```

- `composeApp` (the app) depends on `*-public` and `*-wiring` only, **never `*-impl`**. This is enforced by the build: each wiring module depends on its impl without `exported`, so impl classes aren't on `composeApp`'s compile classpath.
- `*-impl` may depend on other features' `*-public`, never on their `*-impl` or `*-wiring`.
- `*-wiring` depends on its own `*-public` and `*-impl` only.
- Because wiring is a separate module, anything it registers or renders (ViewModels, screens) must be `public` in impl. Keep everything else in impl `internal`.
- No module may create a circular dependency. `core` modules have no knowledge of `feature` modules. `*-impl` modules depend on `core-ui`; `*-public` modules depend on `core-navigation`.

---

## MVI Pattern (ViewModel)

Every feature screen has exactly one ViewModel with **three sealed classes**:

```kotlin
class ParcelsViewModel(private val repo: ParcelsRepository) : ViewModel() {

    // 1. UiState — what the UI renders
    sealed class UiState {
        object Loading : UiState()
        data class Success(val parcels: List<Parcel>) : UiState()
        data class Error(val message: String) : UiState()
    }

    // 2. UiEvent — inputs from the UI (clicks, text changes, etc.)
    sealed class UiEvent {
        data class ParcelClicked(val trackingId: String) : UiEvent()
        object RefreshRequested : UiEvent()
    }

    // 3. UiAction — one-time side effects (navigate, toast, dialog)
    //    Always has a NoAction default; UI resets to NoAction after consuming
    sealed class UiAction {
        object NoAction : UiAction()
        data class NavigateToDetail(val trackingId: String) : UiAction()
        data class ShowToast(val message: String) : UiAction()
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _uiAction = MutableStateFlow<UiAction>(UiAction.NoAction)
    val uiAction: StateFlow<UiAction> = _uiAction.asStateFlow()

    fun onEvent(event: UiEvent) {
        when (event) {
            is UiEvent.ParcelClicked -> _uiAction.value = UiAction.NavigateToDetail(event.trackingId)
            is UiEvent.RefreshRequested -> loadParcels()
        }
    }

    fun onActionConsumed() { _uiAction.value = UiAction.NoAction }
}
```

### UiAction consumption in Composables

```kotlin
val action by viewModel.uiAction.collectAsState()
LaunchedEffect(action) {
    when (val a = action) {
        is UiAction.NavigateToDetail -> {
            navController.push(ParcelDetail(a.trackingId))
            viewModel.onActionConsumed()
        }
        is UiAction.ShowToast -> {
            /* show toast */
            viewModel.onActionConsumed()
        }
        is UiAction.NoAction -> Unit
    }
}
```

**Rules:**
- `UiState` drives all rendering — use `when()` exhaustively in the Composable.
- `UiEvent` is the only way the UI communicates with the ViewModel.
- `UiAction` is for **one-time** side effects only. Always call `onActionConsumed()` immediately after handling.
- Never expose mutable state from a ViewModel (`_uiState` stays private).

---

## Koin DI

### Dependencies

Declared in `gradle/libs.versions.toml` (`koin-core`, `koin-compose`, `koin-compose-viewmodel`). `*-impl` modules get `koin-compose-viewmodel` (for `koinViewModel()`) from `feature-impl.module-template.yaml`; `*-wiring` modules get `koin-core` + `koin-compose-viewmodel` from `feature-wiring.module-template.yaml`; `composeApp` adds `koin-core`.

### Each `wiring` module exports the feature's Koin module

Bindings live in wiring, never in impl. Prefer the constructor-reference forms (`viewModelOf`, `singleOf`, `factoryOf`):

```kotlin
// feature/parcels/parcels-wiring/src/.../ParcelsModule.kt
val parcelsModule = module {
    singleOf(::ParcelsRepositoryImpl) { bind<ParcelsRepository>() }
    viewModelOf(::ParcelsViewModel)
}
```

### `composeApp` collects and starts all modules

```kotlin
// composeApp/src/.../AppDI.kt
fun initKoin(config: KoinAppDeclaration = {}) {
    if (KoinPlatform.getKoinOrNull() != null) return   // already started
    startKoin {
        config()
        modules(parcelsModule, scannerModule, settingsModule)
    }
}
```

Each platform starts Koin once, before showing `App()`:
- **Android:** `ParcelViewApplication.onCreate()` calls `initKoin { androidContext(...) }` (registered in `AndroidManifest.xml`). Never start Koin from `MainActivity`: activities are recreated on config changes, and starting Koin twice throws `KoinApplicationAlreadyStartedException`.
- **iOS:** `MainViewController`. **Web:** `main()`.

`initKoin()` ignores repeat calls, so an entry point created more than once is safe.

### Injecting into Composables

```kotlin
@Composable
fun ParcelsScreen() {
    val viewModel: ParcelsViewModel = koinViewModel()
    // ...
}
```

---

## Navigation

Navigation uses `androidx.navigation3`. Each feature's **public** module defines its `NavKey` types:

```kotlin
// feature/parcels/parcels-public/src/.../ParcelsNavKeys.kt
@Serializable data object ParcelsList : NavKey
@Serializable data class ParcelDetail(val trackingId: String) : NavKey
```

Each feature's **wiring** module maps its NavKeys to its screens with an entry installer, and `composeApp` assembles the installers into one `NavDisplay`. `NavKey` comes from the Nav3 runtime, which `core-navigation` exports to every `*-public` module.

```kotlin
// feature/parcels/parcels-wiring/src/.../ParcelsEntries.kt
fun EntryProviderScope<NavKey>.parcelsEntries(
    onNavigate: (NavKey) -> Unit,
    onBack: () -> Unit,
) {
    entry<ParcelsList> { ParcelsListScreen(onParcelClick = { id -> onNavigate(ParcelDetail(id)) }) }
    entry<ParcelDetail> { key -> ParcelDetailScreen(trackingId = key.trackingId, onBack = onBack) }
}
```

### Nav3 Actual Usage Patterns

Navigation is driven by a `SnapshotStateList<NavKey>` backStack that is the single source of truth:

```kotlin
val backStack = remember { mutableStateListOf<NavKey>(ParcelsList) }

NavDisplay(
    backStack = backStack,
    onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
    entryProvider = entryProvider {
        parcelsEntries(
            onNavigate = { key -> backStack.add(key) },
            onBack = { backStack.removeLastOrNull() },
        )
        scannerEntries()
        settingsEntries()
    }
)
```

**Key rules:**
- `NavDisplay` + the `entryProvider { }` DSL, filled by each feature's installer. An unknown key fails at runtime.
- `backStack: SnapshotStateList<NavKey>` is the single source of truth for nav state.
- `entry<Key> { Composable }` (inside an installer) wraps each screen.
- NavKeys are `@Serializable data object` / `data class` in the feature's **public** module.
- Tab switching clears the backStack entirely, then adds the tab root key.
- Back navigation pops the backStack (remove last item).
- `Tab` enum lives in `composeApp` (it is app-shell state, not a NavKey — no feature module should reference it).
- A feature's `<feature>Entries` installer in `*-wiring` is the **only** place that maps its NavKeys → screen Composables. `App.kt` calls installers and never imports screens (it can't: impl isn't on its classpath).

---

## Naming Conventions

| Thing | Convention |
|---|---|
| ViewModel file | `<Feature>ViewModel.kt` |
| Screen Composable | `<Feature>Screen.kt` |
| Repository interface | `<Feature>Repository.kt` (in `public`) |
| Repository impl | `<Feature>RepositoryImpl.kt` (in `impl`) |
| Koin module | `val <feature>Module = module { }` in `<Feature>Module.kt` (in `wiring`) |
| Entry installer | `fun EntryProviderScope<NavKey>.<feature>Entries(...)` in `<Feature>Entries.kt` (in `wiring`) |
| Feature module dirs | `feature/<feature>/<feature>-public`, `-impl`, `-wiring` |
| Packages | `dev.parcelview.feature.<feature>` (public), `.impl`, `.wiring` |
| NavKey file | `<Feature>NavKeys.kt` (in `public`) |
| UiState / UiEvent / UiAction | Nested inside the ViewModel class |

---

## What Lives Where

| Code | Module |
|---|---|
| Theme, typography, colors | `core/core-ui` |
| NavKey base type, nav utilities | `core/core-navigation` |
| NavKeys, public entry contracts, shared domain models, repository interfaces | `feature/<name>/<name>-public` |
| ViewModels, use cases, screens, UI state, repo impl, internal mappers | `feature/<name>/<name>-impl` |
| Koin module, Nav3 entry installer | `feature/<name>/<name>-wiring` |
| Root DI init, nav host (`App()`) | `composeApp` |
| Platform entry points | `androidApp`, `iosApp`, `webApp` |

---

## Current State

The build runs on the Kotlin Toolchain. The feature module structure (public/impl/wiring split), `core-ui` (`ParcelViewTheme`, used by `App`), `core-navigation` and Koin DI are in place. All three features (parcels, scanner, settings) have stub ViewModels (MVI structure in place, business logic is a TODO). Nav3 is fully wired in `composeApp/App.kt`. Screens currently use callback parameters for navigation (not yet wired through UiAction); full MVI navigation is a future task.

When adding a new feature, always create all three modules from the start, even if the feature is simple:

1. `feature/<name>/<name>-public/module.yaml`: `kmp/lib` with the standard platforms, `apply: [//build-logic/feature-public.module-template.yaml]`.
2. `feature/<name>/<name>-impl/module.yaml`: `kmp/lib` with the standard platforms, `apply: [//build-logic/feature-impl.module-template.yaml]`, depending on `//feature/<name>/<name>-public`.
3. `feature/<name>/<name>-wiring/module.yaml`: `kmp/lib` with the standard platforms, `apply: [//build-logic/feature-wiring.module-template.yaml]`, depending on `//feature/<name>/<name>-impl` and `//feature/<name>/<name>-public` (neither `exported`). Add `<Name>Module.kt` (Koin) and `<Name>Entries.kt` (entry installer).
4. Add `-public` and `-wiring` (never `-impl`) to `composeApp/module.yaml`, register the Koin module in `initKoin()`, and call the installer inside `entryProvider { }` in `App.kt`.
