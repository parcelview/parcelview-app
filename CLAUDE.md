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
| Networking | Ktor client (`core-network`), kotlinx.serialization |
| Storage | multiplatform-settings + Android Keystore / iOS Keychain (`core-storage`) |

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
| `feature-public.module-template.yaml` | serialization + `navigation-public` (exported) | `feature/*/*-public` |
| `feature-impl.module-template.yaml` | compose, compose resources, `core-ui`, `koin-compose-viewmodel`, lifecycle-viewmodel, icons | `feature/*/*-impl` |
| `feature-wiring.module-template.yaml` | compose, `koin-core`, `koin-compose-viewmodel` | `feature/*/*-wiring` |

- Templates cannot declare `product:`, so every `kmp/lib` module declares `platforms: [ android, iosArm64, iosSimulatorArm64, wasmJs ]` itself.
- Library versions live in `gradle/libs.versions.toml` (referenced as `$libs.<key>`). Compose libraries come from the built-in `$compose.*` catalog; Kotlin/Compose versions are set in the templates. Never put literal Maven coordinates in a `module.yaml`.
- **Module names are directory basenames and must be unique** across the project. That's why feature modules are `<feature>-public` / `<feature>-impl` / `<feature>-wiring`, not `public` / `impl` / `wiring`.
- Module dependencies use root-relative paths: `- //feature/parcels/parcels-public`. Mark a dependency `exported` only when its types appear in this module's public API.
- Source layout: `src/` (common), `src@android/`, `src@ios/`, `src@wasmJs/`, `test/`. Compose resources go in `composeResources/` at the module root.
- Inside a module, group files into sub-packages by concern; never leave them all in the module's root package. Directories match packages, and tests mirror the package of the code they test. E.g. `core-network`: `api/`, `auth/`, `client/`, `server/`, `di/` (the Koin module). One top-level type per file, apart from small private helpers.
- iOS: `iosApp/module.xcodeproj` is required by the Toolchain (its `Build Kotlin` phase calls `kotlin tool xcode-integration`). Swift code lives in `iosApp/src/` and imports the `KotlinModules` framework.
- Strings shown to users are compose resources (`composeResources/values/strings.xml`, accessed as `Res.string.*` from `<module_name>.generated.resources`). ViewModels expose error types, never text; the screen maps them to strings.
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
│   ├── core-common/                # Result<T, E>, AppError, DataError
│   ├── core-storage/               # SecureStore (secrets), PreferencesStore (plain settings); coreStorageModule
│   ├── core-network/               # shared HttpClient, ApiClient, ServerConfig, AuthTokenProvider seam; coreNetworkModule
│   ├── core-testing/               # core fakes (test-dependencies only)
│   └── core-ui/                    # ParcelViewTheme, design system components
└── feature/
    ├── auth/                       # auth-public / -impl / -wiring / -testing (see Authentication)
    ├── navigation/                 # app-wide navigation (see Navigation)
    │   ├── navigation-public/      # Navigator, EntryProviderInstaller, navigationEntries(); exports the Nav3 runtime (NavKey)
    │   ├── navigation-impl/        # NavigatorReal
    │   ├── navigation-wiring/      # navigationModule(startDestination)
    │   └── navigation-testing/     # NavigatorFake (test-dependencies only)
    ├── parcels/
    │   ├── parcels-public/         # shared contract: NavKeys (ParcelsList, ParcelDetail), domain models, repository interfaces
    │   ├── parcels-impl/           # ViewModels, use cases, screens, repository implementations, internal mappers
    │   └── parcels-wiring/         # Koin module, incl. the feature's navigationEntries(ParcelsNavKey.FEATURE_NAME) { }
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
- **`<feature>-wiring`** — integration glue only: the feature's Koin module, holding its DI bindings and its navigation entries (`navigationEntries(<Feature>NavKey.FEATURE_NAME) { entry<Key> { Screen() } }`, mapping its NavKeys to impl screens). Keep it thin: no business logic, no UI beyond calling impl screens.

A feature may also have a **`<feature>-testing`** module with its test doubles (`<Interface>Fake`), which other modules use under `test-dependencies:` only. Fakes can't live in impl (other features may not depend on it) and don't belong in public (they'd ship in the app).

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
- No module may create a circular dependency. `core` modules have no knowledge of `feature` modules. `*-impl` modules depend on `core-ui`; `*-public` modules export `navigation-public` (via the template), so every feature sees `NavKey` and `Navigator`.

### Core modules

- Core modules don't use the public/impl/wiring split. A core module with bindings exposes its own Koin module (`val core<Name>Module`, e.g. `coreStorageModule`, `coreNetworkModule`), registered in `initKoin()`. Implementations stay `internal`; only interfaces and the Koin module are public.
- Platform implementations use an `internal expect val platform<Name>Module: Module` with an actual per platform (see `core-storage`).
- Core test doubles (`SecureStoreFake`, `PreferencesStoreFake`, `ServerConfigRepositoryFake`, `ServerProbeFake`) live in `core/core-testing`, used under `test-dependencies:` only.

### Errors (`core-common`)

Expected failures are returned, never thrown: `Result<T, E : AppError>` (`Success` / `Failure`) with `map`, `mapError`, `flatMap`, `onSuccess`, `onFailure`. Network calls fail with `DataError.Network` (`Unreachable`, `Timeout`, `Serialization`, `Http(status, code)`, `Unknown`). `Http.code` is the backend's stable error `code` (e.g. `INVALID_CREDENTIALS`): features map it to their own `AppError` types. Never map on, or show, the server's `message`.

### Networking (`core-network`)

- **The server is chosen at runtime** (cloud or self-hosted, Bitwarden-style), so never hardcode a base URL. `ServerConfigRepository.serverConfig` is the selected server; requests resolve against it at send time. Check a self-hosted server with `ServerProbe` before `select`ing it.
- Features call the API through `ApiClient` with an `ApiRoute` template: `apiClient.get<TrackingDto>(ApiRoute("/v1/tracking/{courier}/{trackingNumber}", "courier" to c, "trackingNumber" to n))`. Routes start with `/v1/...` (the `/api` context path is part of the server's `apiBaseUrl`). Use `Unit` as the response type for 204s.
- Calls are authenticated by default. Public endpoints (sign-in, register, refresh) pass `authenticated = false`: no token is attached and a 401 is never answered with a refresh.
- Tokens come from `AuthTokenProvider` (implemented by the auth feature). They are sent only to the selected server; refresh runs once for concurrent 401s.
- DTOs are hand-written `@Serializable` classes in the feature's impl, mapped to domain models. Unknown JSON fields are ignored.
- Other modules extend the client by binding an `HttpClientContributor` in Koin (e.g. future telemetry). **Anything recorded or sent off-device must be anonymous**: use the `ApiRouteTemplate` request attribute, never the URL (it holds tracking numbers and ids), never bodies, and never `SensitiveHeaders`. Check opt-in on each request, not when contributing.

---

## MVI Pattern (ViewModel)

Every feature screen has exactly one ViewModel with **three sealed interfaces**:

```kotlin
class ParcelsViewModel(
    private val repo: ParcelsRepository,
    private val navigator: Navigator,
) : ViewModel() {

    // 1. UiState — what the UI renders
    sealed interface UiState {
        data object Loading : UiState
        data class Success(val parcels: List<Parcel>) : UiState
        data class Error(val message: String) : UiState
    }

    // 2. UiEvent — inputs from the UI (clicks, text changes, etc.)
    sealed interface UiEvent {
        data class ParcelClicked(val trackingId: String) : UiEvent
        data object RefreshRequested : UiEvent
    }

    // 3. UiAction — one-time UI side effects (toast, dialog). NOT navigation.
    //    Always has a NoAction default; UI resets to NoAction after consuming
    sealed interface UiAction {
        data object NoAction : UiAction
        data class ShowToast(val message: String) : UiAction
    }

    private val _uiState = MutableStateFlow<UiState>(UiState.Loading)
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _uiAction = MutableStateFlow<UiAction>(UiAction.NoAction)
    val uiAction: StateFlow<UiAction> = _uiAction.asStateFlow()

    fun onEvent(event: UiEvent) {
        when (event) {
            is UiEvent.ParcelClicked -> navigator.navigateTo(ParcelDetail(event.trackingId))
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
- `UiEvent` is the only way the UI communicates with the ViewModel. Screens take no navigation callbacks; they send a `UiEvent`.
- **Navigation happens in the ViewModel:** inject `Navigator` and call it from `onEvent` (see Navigation). Never model navigation as a `UiAction`.
- `UiAction` is for **one-time UI** side effects only (toast, dialog). Always call `onActionConsumed()` immediately after handling.
- Never expose mutable state from a ViewModel (`_uiState` stays private).
- ViewModels that need a NavKey argument take it through Koin parameters: `koinViewModel<ParcelDetailViewModel> { parametersOf(trackingId) }`.

---

## Koin DI

### Dependencies

Declared in `gradle/libs.versions.toml` (`koin-core`, `koin-compose`, `koin-compose-viewmodel`). `*-impl` modules get `koin-compose-viewmodel` (for `koinViewModel()`) from `feature-impl.module-template.yaml`; `*-wiring` modules get `koin-core` + `koin-compose-viewmodel` from `feature-wiring.module-template.yaml`; `composeApp` adds `koin-core`.

### Each `wiring` module exports the feature's Koin module

Bindings live in wiring, never in impl. Prefer the constructor-reference forms (`viewModelOf`, `singleOf`, `factoryOf`):

```kotlin
// feature/parcels/parcels-wiring/src/.../ParcelsModule.kt
val parcelsModule = module {
    singleOf(::ParcelsRepositoryReal) { bind<ParcelsRepository>() }
    viewModelOf(::ParcelsViewModel)
    navigationEntries(ParcelsNavKey.FEATURE_NAME) { /* see Navigation */ }
}
```

### `composeApp` collects and starts all modules

```kotlin
// composeApp/src/.../di/AppDI.kt
fun initKoin(config: KoinAppDeclaration = {}) {
    if (KoinPlatform.getKoinOrNull() != null) return   // already started
    startKoin {
        config()
        modules(
            coreStorageModule,
            coreNetworkModule,
            navigationModule(startDestination = SignIn),   // the session picks the real root
            authModule,
            parcelsModule,
            scannerModule,
            settingsModule,
        )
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

Navigation uses `androidx.navigation3`, wrapped by the app-wide **navigation feature** (`feature/navigation/`). Features never touch the back stack: they inject `Navigator` and navigate by `NavKey`.

### NavKeys

Each feature's **public** module defines its `NavKey` types:

```kotlin
// feature/parcels/parcels-public/src/.../ParcelsNavKeys.kt
sealed interface ParcelsNavKey : NavKey {
    companion object {
        const val FEATURE_NAME = "parcels"
    }
}

@Serializable data object ParcelsList : ParcelsNavKey
@Serializable data class ParcelDetail(val trackingId: String) : ParcelsNavKey
```

Every feature's NavKeys implement a sealed `<Feature>NavKey : NavKey` whose companion holds `const val FEATURE_NAME`, the name its entries are registered under. Reference it (`ParcelsNavKey.FEATURE_NAME`), never a string literal. The companion lives on the sealed interface because a `data object` can't have one.

`NavKey` comes from the Nav3 runtime, which `navigation-public` exports; every `*-public` module exports `navigation-public` via `feature-public.module-template.yaml`.

### Navigator (`navigation-public`)

```kotlin
interface Navigator {
    val backStack: List<NavKey>                  // read-only; root first
    fun navigateTo(destination: NavKey)          // push; ignored if destination is already on top
    fun mainNavigation(destination: NavKey)      // clear the stack; destination becomes the only entry
    fun popBackStack(): Boolean                  // pop; false + no-op when only the root is left
}
```

- `NavigatorReal` (`navigation-impl`) holds the stack in a private `SnapshotStateList<NavKey>`, so `NavDisplay` recomposes on change. It's a Koin `single` registered by `navigationModule(startDestination)` (`navigation-wiring`).
- The stack is never empty: it starts at the start destination, `popBackStack()` never removes the root, and `mainNavigation` leaves exactly one key.
- Call it on the main thread only (ViewModel `onEvent` / `viewModelScope` is fine).
- The back stack lives in memory only: it survives configuration changes but not process death.
- The **session decides the root** (see Authentication). `navigationModule(startDestination = SignIn)` is only the initial key; `App` shows a splash until the session is restored.

### Navigating from a feature

Inject `Navigator` into the ViewModel and navigate from `onEvent` (see MVI). `*-impl` already sees `Navigator` through its `*-public` module.

```kotlin
is UiEvent.ParcelClicked -> navigator.navigateTo(ParcelDetail(event.trackingId))
is UiEvent.BackClicked -> navigator.popBackStack()
```

### Registering screens (`*-wiring`)

Each feature owns its entries: its wiring module registers them inside its Koin module with `navigationEntries(feature)` (the Koin equivalent of a Hilt `@IntoSet` entry installer):

```kotlin
// feature/parcels/parcels-wiring/src/.../ParcelsModule.kt
val parcelsModule = module {
    viewModelOf(::ParcelsViewModel)
    viewModelOf(::ParcelDetailViewModel)

    navigationEntries(ParcelsNavKey.FEATURE_NAME) {
        entry<ParcelsList> { ParcelsListScreen() }
        entry<ParcelDetail> { key -> ParcelDetailScreen(trackingId = key.trackingId) }
    }
}
```

`navigationEntries` registers an `EntryProviderInstaller` (a `fun interface` over `EntryProviderScope<NavKey>`) under a Koin qualifier built from `feature`, so **`FEATURE_NAME` must be unique across features**: Koin has no multibindings, and two definitions with the same type and qualifier override each other.

### The app (`composeApp/App.kt`)

`App()` gets the `Navigator` and every installer from Koin; it never lists features or imports screens:

```kotlin
val navigator: Navigator = koinInject()
val koin = getKoin()
val installers = remember { koin.getAll<EntryProviderInstaller>() }

NavDisplay(
    backStack = navigator.backStack,
    onBack = { navigator.popBackStack() },
    entryDecorators = listOf(
        rememberSaveableStateHolderNavEntryDecorator(),
        rememberViewModelStoreNavEntryDecorator(),   // ViewModels scoped to their entry
    ),
    entryProvider = entryProvider {
        installers.forEach { installer -> with(installer) { install() } }
    },
)
```

**Key rules:**
- `Navigator` is the single source of truth for nav state; nothing else mutates the back stack.
- A feature's `navigationEntries(...)` in `*-wiring` is the **only** place that maps its NavKeys → screen Composables. An unknown key fails at runtime.
- NavKeys are `@Serializable data object` / `data class` in the feature's **public** module.
- Bottom tabs call `navigator.mainNavigation(tab.root)`; the selected tab is derived from `navigator.backStack.first()`. The tabs are **temporary** and will be reworked once a home screen exists. The `Tab` enum lives in `composeApp` (app-shell state, not a NavKey — no feature module should reference it).
- Back (system gesture or an in-screen back button via `UiEvent`) calls `popBackStack()`; at the root it does nothing, so the system handles back (Android closes the app).
- The bottom bar only shows on a tab root (`Tab.forRoot(root) != null`), so auth screens have none.

---

## Authentication

- `auth-public` exposes `SessionRepository` (`session: StateFlow<SessionState>`: `Restoring` / `SignedOut` / `SignedIn(user)`, `signOut()`), `AccountRepository` (`deleteAccount()`) and the `SignIn` / `CreateAccount` NavKeys. Features that need the user depend on `auth-public` only; tests use `SessionRepositoryFake` / `AccountRepositoryFake` from `auth-testing`.
- **The session navigates, nothing else does.** `App` calls `requiredRoot(session, root)` (`composeApp/.../navigation/SessionRoot.kt`): signed out → `SignIn`; signed in on an auth screen → `SignedInRoot` (TEMPORARY: `ParcelsList` until a home screen exists). Sign-in, sign-out, account deletion and a rejected refresh token only change the session; no ViewModel navigates for them.
- `SessionStore` (auth-impl) owns the tokens and the state. A session is bound to the server that issued it: a session for another server is dropped on restore or on a server switch. Startup never waits for the network (the stored user is shown; `/v1/me` refreshes it in the background).
- `AuthTokenProviderReal` implements core-network's `AuthTokenProvider`: one refresh at a time, a rejected refresh token ends the session, a network failure keeps it.
- **Adding a sign-in method** (Apple, Google, a self-hoster's OIDC provider): add a `Credential` subtype and its backend exchange in `AuthRepositoryReal.signIn`, and a `SignInOption` (its button and flow) bound in `auth-wiring`. The sign-in screen shows every registered option; the session, token handling and other features don't change.
- The server can only be changed while signed out (the picker is on the auth screens; Settings shows it read-only).

### Testing navigation

ViewModel tests use `NavigatorFake` from `navigation-testing` (same rules as `NavigatorReal`, on a plain list) and assert on its `backStack`:

```yaml
# feature/<name>/<name>-impl/module.yaml
test-dependencies:
  - //feature/navigation/navigation-testing
```

```kotlin
val navigator = NavigatorFake(startDestination = ParcelsList)
ParcelsViewModel(navigator).onEvent(UiEvent.ParcelClicked("TRK-1"))
assertEquals(listOf<NavKey>(ParcelsList, ParcelDetail("TRK-1")), navigator.backStack)
```

When comparing a `NavigatorReal` back stack, use `backStack.toList()`: on Kotlin/Native and Wasm a `SnapshotStateList` isn't `equals` to a plain list with the same contents.

---

## Naming Conventions

| Thing | Convention |
|---|---|
| ViewModel file | `<Feature>ViewModel.kt` |
| Screen Composable | `<Feature>Screen.kt` |
| Repository interface | `<Feature>Repository.kt` (in `public`) |
| Interface implementation | `<Interface>Real` (production) / `<Interface>Fake` (test double), e.g. `ParcelsRepositoryReal` (in `impl`), `NavigatorFake` (in `-testing`). Never `Impl`, never a `Fake` prefix |
| Koin module | `val <feature>Module = module { }` in `<Feature>Module.kt` (in `wiring`) |
| Feature NavKey parent | `sealed interface <Feature>NavKey : NavKey` with `companion object { const val FEATURE_NAME = "<feature>" }` (in `public`) |
| Navigation entries | `navigationEntries(<Feature>NavKey.FEATURE_NAME) { }` inside `<feature>Module` (in `wiring`) |
| Feature module dirs | `feature/<feature>/<feature>-public`, `-impl`, `-wiring` |
| Packages | `dev.parcelview.feature.<feature>` (public), `.impl`, `.wiring` |
| NavKey file | `<Feature>NavKeys.kt` (in `public`) |
| UiState / UiEvent / UiAction | Nested inside the ViewModel class |

---

## What Lives Where

| Code | Module |
|---|---|
| Theme, typography, colors | `core/core-ui` |
| `Result`, `AppError`, `DataError` | `core/core-common` |
| `SecureStore`, `PreferencesStore` | `core/core-storage` |
| `ApiClient`, `ServerConfig`, `AuthTokenProvider`, `HttpClientContributor` | `core/core-network` |
| Core fakes | `core/core-testing` |
| `Navigator`, `EntryProviderInstaller`, `navigationEntries()` (and the Nav3 runtime export) | `feature/navigation/navigation-public` |
| `NavigatorReal` / `NavigatorFake` | `navigation-impl` / `navigation-testing` |
| NavKeys, public entry contracts, shared domain models, repository interfaces | `feature/<name>/<name>-public` |
| ViewModels, use cases, screens, UI state, `*Real` implementations, internal mappers | `feature/<name>/<name>-impl` |
| Koin module, navigation entries | `feature/<name>/<name>-wiring` |
| Test doubles (`*Fake`) for other modules' tests | `feature/<name>/<name>-testing` |
| Root DI init, nav host (`App()`) | `composeApp` |
| Platform entry points | `androidApp`, `iosApp`, `webApp` |

---

## Current State

The build runs on the Kotlin Toolchain. The feature module structure (public/impl/wiring split), `core-ui` (`ParcelViewTheme`, used by `App`), Koin DI, the navigation feature (`Navigator`, with ViewModels navigating from `UiEvent`s), the core modules (`core-common`, `core-storage`, `core-network`) and the auth feature (email/password sign-in and account creation, self-hosted server selection, session restore/refresh, sign-out and account deletion in Settings) are in place. Parcels and scanner have stub ViewModels (business logic is a TODO). Temporary: the signed-in root (`ParcelsList`, until a home screen exists) and the bottom tabs.

When adding a new feature, always create all three modules from the start, even if the feature is simple:

1. `feature/<name>/<name>-public/module.yaml`: `kmp/lib` with the standard platforms, `apply: [//build-logic/feature-public.module-template.yaml]`. Add `<Name>NavKeys.kt` with `sealed interface <Name>NavKey : NavKey` (companion `FEATURE_NAME`) and the feature's keys.
2. `feature/<name>/<name>-impl/module.yaml`: `kmp/lib` with the standard platforms, `apply: [//build-logic/feature-impl.module-template.yaml]`, depending on `//feature/<name>/<name>-public`.
3. `feature/<name>/<name>-wiring/module.yaml`: `kmp/lib` with the standard platforms, `apply: [//build-logic/feature-wiring.module-template.yaml]`, depending on `//feature/<name>/<name>-impl` and `//feature/<name>/<name>-public` (neither `exported`). Add `<Name>Module.kt`: the Koin module, with `navigationEntries(<Name>NavKey.FEATURE_NAME) { }` for its screens.
4. Add `-public` and `-wiring` (never `-impl`) to `composeApp/module.yaml` and register the Koin module in `initKoin()`. `App.kt` needs no change: it picks up the feature's entries from Koin.
5. ViewModels that navigate inject `Navigator`; their tests use `NavigatorFake` (`test-dependencies: [//feature/navigation/navigation-testing]`).
