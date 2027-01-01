# ParcelView

A Kotlin Multiplatform package-tracking app targeting Android, iOS, and Web (Wasm, best-effort). The UI is built with Compose Multiplatform.

Built with the [Kotlin Toolchain](https://kotlin-toolchain.org/) (formerly Amper). There is no Gradle build:
each module is described by a `module.yaml`, shared settings live in `*.module-template.yaml` files in [`build-logic/`](./build-logic), and
library versions live in [`gradle/libs.versions.toml`](./gradle/libs.versions.toml).

### Prerequisites

- macOS with Xcode installed (for iOS; run `xcodebuild -runFirstLaunch` once).
- Nothing else: `./kotlin` downloads the pinned Toolchain (0.15.0), a JDK, and the Android SDK on first use.
- IDE: Android Studio (2026.2+) or IntelliJ IDEA (EAP) with the **Kotlin Toolchain** plugin
  (in IntelliJ IDEA, also the **Kotlin Multiplatform** and **Android** plugins).
  Open the project via `project.yaml`. If the IDE tries a Gradle sync, delete the stale Gradle files in `.idea/`
  (`gradle.xml`, old `*.iml` / `modules.xml`) and reopen.

### Build and test

```shell
./kotlin build          # build every module
./kotlin test           # run tests
./kotlin show modules   # list modules
```

On Windows use `.\kotlin.bat` instead of `./kotlin`.

### Run

```shell
./kotlin run -m androidApp   # installs and launches on a device/emulator (starts one if needed)
./kotlin run -m iosApp       # launches on an iOS simulator
./kotlin run -m webApp       # Wasm build, served locally and opened in a browser
```

In the IDE, use the shared run configurations in [`.run/`](./.run): `androidApp`, `iosApp`, `webApp` and `build all`.
The iOS app can also be opened and run from Xcode: [`iosApp/module.xcodeproj`](./iosApp).

---

## Architecture

> Full details for contributors and Claude: see [CLAUDE.md](./CLAUDE.md).

### Stack

| Concern | Choice |
|---|---|
| UI | Compose Multiplatform |
| Navigation | `androidx.navigation3` |
| DI | Koin (`koin-core`, `koin-compose`, `koin-compose-viewmodel`) |
| State | MVI — ViewModel + StateFlow |

### Module structure

```
parcelview-app/
├── androidApp/              # android/app: ParcelViewApplication + MainActivity
├── iosApp/                  # ios/app: SwiftUI entry point + MainViewController
├── webApp/                  # wasm-js/app: main() + index.html
├── composeApp/              # Shared app: App() nav host, root Koin setup (public + wiring deps only)
├── core/
│   └── core-ui/             # ParcelViewTheme and design system components
└── feature/
    ├── navigation/          # App-wide Navigator (public / impl / wiring / testing)
    ├── parcels/
    │   ├── parcels-public/  # Shared contract: NavKeys, domain models, repository interfaces
    │   ├── parcels-impl/    # ViewModels, use cases, screens, *Real implementations, internal mappers
    │   └── parcels-wiring/  # Koin module incl. the feature's navigation entries (thin glue)
    ├── scanner/
    │   ├── scanner-public/
    │   ├── scanner-impl/
    │   └── scanner-wiring/
    └── settings/
        ├── settings-public/
        ├── settings-impl/
        └── settings-wiring/
```

**Dependency direction:** `androidApp / iosApp / webApp → composeApp → feature/*/*-wiring → feature/*/*-impl → feature/*/*-public → core/*`

- `composeApp` depends on features' `*-public` and `*-wiring` modules, **never** `*-impl` (enforced by the build).
- Feature `*-impl` modules may depend on other features' `*-public` modules, but **never** on another feature's `*-impl` or `*-wiring`.
- `*-wiring` stays thin: DI bindings and navigation entries only.

### MVI pattern

Each screen has one ViewModel with three sealed interfaces: `UiState` (what to render), `UiEvent` (inputs from UI), and `UiAction` (one-time UI side effects like toasts or dialogs). ViewModels navigate by calling the injected `Navigator` from `onEvent`. See [CLAUDE.md](./CLAUDE.md) for the full pattern with code examples.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html),
[Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform/#compose-multiplatform),
[Kotlin/Wasm](https://kotl.in/wasm/)…

We would appreciate your feedback on Compose/Web and Kotlin/Wasm in the public Slack channel [#compose-web](https://slack-chats.kotlinlang.org/c/compose-web).
If you face any issues, please report them on [YouTrack](https://youtrack.jetbrains.com/newIssue?project=CMP).