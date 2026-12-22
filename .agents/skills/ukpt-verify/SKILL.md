---
name: ukpt-verify
description: >-
  Compile and build every platform (client + server) and run tests — the
  six-target compile sweep, architecture rule verification, validateTemplate and
  template integrity, Paparazzi snapshot golden recording/verification,
  per-module unit tests, iOS compile caveats, and the CI workflow that runs the same sweep. Use before opening a
  pull request, to verify correctness across all targets.
---

# ukpt-verify

Identifiers here use the template's UKPT identity (`UkptPreviewFrame`, `feature.ukpt`); projects rename these — the map is in `.ukpt/template.json`.

This is the sweep to run once, before a pull request. While iterating, run only the tests the
change affects: the `ukpt-testing` skill, "Development loop".

## CI

`.github/workflows/ci.yml` runs the sweep on every pull request and every push to `main`, in four
parallel jobs:

| Job | Runs |
| --- | --- |
| Rules and tests | `validateTemplate`, `verifyArchitecture`, `:build-logic:test`, every test category except snapshots, the Subcutaneous harness's own tests on the JVM, wasm and JS |
| Snapshots | `snapshotTest` |
| Android, desktop, web and server builds | the Android AAR metadata check and compile, the desktop compile, the wasm development bundle, `:app:client:web-html:check`, `:app:server:smokeTestFatJar` |
| iOS targets (macOS) | `:app:client:common` for the iOS simulator and device targets, the Subcutaneous harness's own tests on the iOS simulator |

CI may run one host that `ukpt.subcutaneousHosts` lists, such as `subcutaneousJvmTest` when the
list contains `jvm`; a project removes the other host tasks from the tests job. A project that
runs `ios`, `wasmJs` or `js` in CI adds that host's task (`subcutaneousIosSimulatorArm64Test` to
the iOS job, `subcutaneousWasmJsTest` or `subcutaneousJsTest` to the tests job). A project adds its own jobs and deploy steps to the same file.

Each job runs its tasks in one Gradle call with `--continue`, so the job's one report has every
failure. The step's `BUILD_REPORT_TITLE` is the report's title. A project's own job sets the variable
on its Gradle step and ends with the `.github/actions/upload-build-report` action.

## Reading a failed build

A failed build writes a report, locally and in CI: compile errors, broken architecture rules, failed
tests, failed snapshots and other failed tasks. The report is written by the
`dev.isaacudy.udytils.build-report` plugin, which the root `build.gradle.kts` applies.

- **Locally:** the end of the build output lists the failures. The folder `build-failures` under the root
  project's `build/reports/` contains `summary.md` and `build-failures.html`. The HTML file has the
  snapshot images and stack traces. A passing build deletes the folder. Read `summary.md` before the
  build log.
- **In CI:** the run's summary page shows the same Markdown and a link to the HTML file, which opens in
  the browser. The `evidence-<job>` artifact contains Gradle's results of the failed test tasks and the
  snapshot images. The pull request diff shows an annotation for each compile error, broken
  architecture rule and failed snapshot, at most 10 for each step.
- **No report:** a build that fails before the root project applies the plugin writes no report. An
  example is a plugin download that fails while Gradle reads `settings.gradle.kts`. Read the step's
  log.

For web/wasm bundle and runtime verification, use the `ukpt-verify-web` skill — it covers the four
wasm-only failure modes that compilation misses. The Compose HTML client is covered below and in
`ukpt-html-web`.

## Compiling

Compile every platform (client + server) to verify correctness:
```
./gradlew :app:client:android:compileDebugKotlin \
          :app:client:android:checkDebugAarMetadata \
          :app:client:desktop:compileKotlin \
          :app:client:web:compileKotlinWasmJs \
          :app:client:web-html:compileKotlinJs \
          :app:client:common:compileKotlinIosArm64 \
          :app:client:common:compileKotlinIosSimulatorArm64 \
          :app:server:compileKotlin
```
`checkDebugAarMetadata` enforces each Android dependency's minimum AGP and compileSdk;
`compileDebugKotlin` does not run that check. `checkDebugAarMetadata` is cheap, and is the only gate
on the sweep that a Compose or androidx bump can fail (`assembleDebug` also runs the check, as part
of a full build).
`:app:client:web-html:compileKotlinJs` runs Enro's code generator, which fails for a Compose UI
screen with no Compose HTML twin. A project that deleted one of the web clients drops its line.

The common module's Android / JVM / wasm targets compile transitively via the per-platform app
modules; the iOS targets are built directly from `:app:client:common`. There is no
`:app:client:ios` **Gradle** module — the iOS app is an Xcode project at `app/client/ios`, which
consumes `App.framework` from `:app:client:common`. Compiling the iOS targets does **not** exercise
the app: the Compose/Enro entry point (`iosMain/MainViewController.kt`) is only executed when the
Xcode app runs, so a change to it must be verified by actually launching the app.

**Web (wasm) caveat — compiling is not enough.** `compileKotlinWasmJs` only type-checks; it does
**not** catch failures at wasm bundle time or runtime. For any web change, use the `ukpt-verify-web`
skill to bundle and serve the app in a browser.

## Compose HTML client

Run, one at a time:
```
./gradlew :feature:core:client:jsTest
./gradlew :app:client:web-html:check
./gradlew :platform:client:design-html:jvmTest
```
`jsTest` runs the common tests on Kotlin/JS and the `[Name]HtmlScreenContent` tests in `src/jsTest/`.
`check` builds the production bundle and runs `verifyHtmlBundle`. `UkptDesignCssTest` fails when
`ukpt-design.css` differs from the Compose design tokens. The `ukpt-html-web` skill covers the
failure messages. Skip this section if the project deleted `app/client/web-html`.

## Testing

### By category

Every test class has one category annotation (the `ukpt-testing` skill). A category task
given without a module path runs in every module that has it:
```
./gradlew unitTest wiringTest checkTest adapterTest componentTest
./gradlew snapshotTest
```
`componentTest` also runs each `:client` module's `jsTest`, which includes its commonTest classes
compiled to JS. The JVM `test`/`jvmTest` tasks still run every category.

### Template integrity

`./gradlew validateTemplate` checks the marker and migration ordering/sections, shared agent
guidance, Codex skill metadata, Claude compatibility links, and that every file path, markdown link
and architecture rule ID a skill cites still resolves. Skills cite code they don't contain, so
moving code silently invalidates them — `validateTemplate` catches that.
`./gradlew -p build-logic test` runs the validator and safe project-rename planner's unit tests.

### Architecture rules

`./gradlew :platform:common:architecture:verifyArchitecture` is a standalone task that always
re-executes (no `--rerun-tasks` needed; the module's plain `test` task runs nothing — the test
classes are plugin-generated from the `UkptArchitecture` definition, not checked in). The suite
reports **one nested test per rule** (`<Layer> > <Construct> > <rule>`), so a failure names the
exact rule.

`verifyArchitecture` proves enforced rules and prints a one-line advisory audit summary.
`./gradlew auditArchitecture` prints the full advisory report (written to
the build directory as `audit.md` under `reports/architecture/`). Advisory findings are review
prompts, not build failures.
Semantic review of unverifiable rules — async state discipline, domain read projections,
loading/error rendering — is the `ukpt-architecture-review` skill. Ordinary build verification
stays separate from semantic review.

After changing a rule or an examples file, regenerate the generated documentation (README +
`docs/`):
```
./gradlew :platform:common:architecture:updateArchitectureDocumentation
```

### Dependency graph

```
./gradlew :app:server:test :app:client:common:jvmTest
```
`ServerDependenciesTest` and `ClientDependenciesTest` run koin-test's `verify()` over one module
including the list the shell installs (`serverDependencies(...)` in `ServerDependencies.kt`,
`clientDependencies` in `ClientDependencies.kt`): every registered constructor parameter must have
a definition, checked by reflection without instantiating anything or opening a database. Keep
the single including module: `verifyAll()` checks each module alone, so a dependency bound by
another module reads as missing. A parameter with a default
value only warns here while `singleOf` resolves it at runtime — `verifyArchitecture` fails it
(`ProjectRules.injectableConstructorsHaveNoDefaults`). An entry point the server resolves lazily (a
scheduled job, a worker) also needs a test that resolves it from a running graph; a server start
or health check does not prove it.

### UI snapshots

UI snapshots are preview-driven: every `@Preview` composable is discovered by
`PreviewSnapshotTest` and snapshotted with Paparazzi (`ClientUi.Composable.screenContentPreview`
requires a `@Preview` per ScreenContent). Screen previews wrap their content in the design module's
`UkptPreviewFrame`, and each module's `PreviewSnapshotTest` renders in `RenderingMode.SHRINK`,
cropping the golden to that frame — so a screen golden reads as a device screenshot, not a render
padded to the harness canvas.

Record then verify goldens, per client module:
```
./gradlew :feature:core:client:recordPaparazzi
./gradlew :feature:core:client:snapshotTest
```

Goldens are **directory-grouped** by the preview's declaring package and function name, so the golden
for a preview in `feature.ukpt.client.ui` is written to
`src/androidHostTest/snapshots/images/feature/ukpt/client/ui/UkptScreenPreview.png`.
`DirectorySnapshotHandler` implements this layout (stock Paparazzi only emits flat filenames). Two
previews resolving to the same golden path fail fast at test-parameter creation.

The snapshot test JVM runs in a fixed locale and time zone, so a golden that renders a date or a
time is identical on every machine. Two Gradle properties in `gradle.properties` select the values:
`ukpt.snapshotLocale` (`language-COUNTRY`, default `en-US`) and `ukpt.snapshotTimeZone` (a time
zone ID, default `UTC`). Changing either property requires re-recording the affected goldens.

### Unit tests

Per KMP module via the umbrella task, e.g.:
```
./gradlew :feature:core:api:allTests :feature:core:client:allTests
```

Server coverage lives in **two** modules:
```
./gradlew :feature:core:server:test :app:server:test
```
The feature module contains nearly all of the server coverage; `:app:server:test` alone runs only the shell's own tests.
