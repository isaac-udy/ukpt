# UKPT

This project is based on the [UKPT template](https://github.com/isaac-udy/ukpt). This file is
template-owned: it is synced by the `ukpt-template-update` skill, so don't edit it in downstream
projects — project-specific guidance belongs in AGENTS.md.

UKPT is a Kotlin Multiplatform project **template** — Compose UI, Enro navigation, Koin DI, urpc for the client/server contract, and a Ktor server. It targets Android, Desktop (JVM), Web, and iOS, plus a JVM server. The template has two web clients: `:app:client:web` renders the Compose UI screens to a canvas (wasmJs), and `:app:client:web-html` renders Compose HTML twins of them as DOM elements (Kotlin/JS). A project keeps one or both. It starts minimal; build features out from the documented patterns — `:feature:core` is the worked example to copy.

This file contains operational guidance (commands, toolchain, submodules) and pointers to the rules. The architecture rules are the source of truth in [`platform/common/architecture/README.md`](./platform/common/architecture/README.md) — don't restate the rules here. Each embedded build has its own repository guidance.

## Template versioning

Downstream projects update via the `ukpt-template-update` skill. When a change affects code that only exists downstream — a convention change, an architecture rule added/renamed/tightened, a structural change — bump `templateVersion` in [`.ukpt/template.json`](./.ukpt/template.json) and add a [`docs/template-migrations/`](./docs/template-migrations/README.md) entry in the same commit. Version bumps and template-owned file changes don't need an entry. Before committing any template change, run `./gradlew validateTemplate`.

## Architecture

Follow the rules in [`platform/common/architecture/README.md`](./platform/common/architecture/README.md), enforced by Konsist tests. Orientation:

- **Module groups**: `:app` (executable shells + DI wiring), `:feature` (vertical slices — `:api` contract, `:client` UI/logic, `:server` implementation, `:tests` Subcutaneous Tests), `:platform` (reusable infrastructure).
- **Feature packages are side-first**: `feature.<name>` contains the shared wire vocabulary; below `feature.<name>` a side, then a layer — client: `client.ui`, `client.domain`, `client.data`; server: `server.services` (the `@Urpc` contract in `:api`, its `ServiceImpl` on `:server`), `server.domain`, `server.data`. Publication to `:api` is a module move that never changes the package.
- **Domain interfaces name capabilities.** A `fun interface` in `client.domain` or `server.domain` is a capability a consumer calls or a domain model a consumer reads, never one storage call, one field, or one implementation step; the Repository that owns the storage returns facts a consumer reads together as one model. Guidance: `ClientDomain.DomainInterface.namesACapability`, `.readProjections`, `.collapsedUpdateFamilies`, and their `ServerDomain` twins.
- **No `_[name]` backing properties.** A read-only property whose stored type is narrower than its exposed type declares an explicit backing field (`val items: StateFlow<T>` over `field = MutableStateFlow(…)`; Stable in Kotlin 2.4, no flag); a value the class reassigns is a `var` with a `private set`. Rule: `ProjectRules.noBackingProperties`.
- **Injectable constructors have no defaults.** A class a Koin module registers is bound by constructor reference (`singleOf`, `factoryOf`, `scopedOf`, `viewModelOf`) and takes every dependency as a required parameter; a fixed setting is a private property, a setting that varies is a typed `[Name]Config` the dependency module assembles. The `:app` shells keep their module lists in `ClientDependencies.kt` and `ServerDependencies.kt`, which `ClientDependenciesTest`/`ServerDependenciesTest` verify. Rules: `ProjectRules.constructorReferenceBindings`, `ProjectRules.injectableConstructorsHaveNoDefaults`.
- The rules are a machine-readable **object catalog** in [`platform/common/architecture/src/main/kotlin/architecture/rules/`](./platform/common/architecture/src/main/kotlin/architecture/rules) (a `RuleGroup` object per layer in its own sub-package; one top-level `Construct<Group>` object per construct in its own file, listed in the group's `constructs`; a rule per property; the engine is the `dev.isaacudy.udytils:architecture-core` artifact from `embedded-udytils`). Rules shared by the client/server twins of one construct are declared once on abstract base classes in [`rules/shared/`](./platform/common/architecture/src/main/kotlin/architecture/rules/shared) and instantiated per side. Every rule has a stable **path ID** — the object/property path, e.g. `ClientDomain.UseCase.noOverridingDefaults` — and an enforcement tag; [`docs/rule-index.md`](./platform/common/architecture/docs/rule-index.md) lists them all.
- The README and everything under `platform/common/architecture/docs/` are **generated**: rule statements and narrative come from `@Describe` annotations in the catalog; example blocks come from `<Construct>.examples.md` files in the group's package. Edit the catalog or an examples file — never the generated files — then regenerate with `./gradlew :platform:common:architecture:updateArchitectureDocumentation`.
- Exemptions require human sign-off: `@ArchitectureException(ruleIds = ["..."])` ([docs/exceptions.md](./platform/common/architecture/docs/exceptions.md)).

## Toolchain & constraints

- JDK target **17** (`jvmTarget = JVM_17`); Gradle **9.9.3** (wrapper); Kotlin **2.5.0**. Exact dependency versions live in [`gradle/libs.versions.toml`](./gradle/libs.versions.toml). JetBrains tests Kotlin 2.5.0 against Gradle 8.14 to 9.8.1 and AGP 8.8.2 to 9.4.1; the template's Gradle 9.9.3 is above that range.
- Kotlin 2.5 reports an ignored return value as a warning. Write `val _ = call()` where a call's result is discarded on purpose, and `forEach`, not `onEach`, for a loop whose result is unused.
- **AGP follows Compose** (9.4.1). Compose Multiplatform 1.13 maps to androidx Compose 1.13, whose AAR metadata requires AGP 9.1.0 and compileSdk 37.1 (`android-compileSdk` plus `android-compileSdkMinor`). AGP 9.5.x puts each plain JVM jar on the Android host-test classpath twice, which breaks the embedded Postgres in `subcutaneousAndroidHostTest`, so AGP stays on 9.4.x. IntelliJ IDEA 2026.1 syncs AGP only up to 9.0.0; Android work requires Android Studio.
- `embedded-enro` and `embedded-udytils` are **composite (`includeBuild`) builds**. Gradle refuses to load two AGP versions in one build, so the AGP pin must be identical in all three catalogs; a Kotlin / Compose / AGP bump is made across all three repos together, not in isolation.
- A Compose or androidx bump must run `:app:client:android:checkDebugAarMetadata`, not only `compileDebugKotlin`: the AAR metadata check is where minimum AGP and compileSdk are enforced, and it has no opt-out. The `ukpt-verify` sweep includes it.

## Submodules

`embedded-enro` (navigation) and `embedded-udytils` (core / ui / urpc / postgres utilities) are **git submodules** that are actively developed and depended upon. After pulling, always sync them:
```
git submodule update --init --recursive
```
New code may rely on APIs that only exist in a newer submodule commit. For a new git worktree, see **Fresh worktrees** under [Building as an agent](#building-as-an-agent).

## Working as an agent

**Comments.** Write none by default: a clearer name, a `require(...)` message, or a restructured flow usually states the point instead. A comment is one line, two at most, and states a constraint, invariant or trap that the names cannot. A comment addresses the next reader of the file, not the reviewer of the change, and describes the code as the code is now; history belongs in the commit message. Detail and examples: [docs/code-comments.md](./docs/code-comments.md).

**Wording.** Comments, docs, commit messages and PR descriptions state the component, the action and the condition, with literal verbs ("the parser requires a terminator", not "the parser wants a terminator") and the noun repeated in place of "it" or "this". The rules: [docs/code-comments.md](./docs/code-comments.md#wording).

**Before handing off a change**, re-read every comment the diff adds, including in work delegated to subagents, and delete each one that narrates the change, argues with the reviewer, or restates a name or type.

**Merging and releasing.** Open pull requests and watch CI freely, but stop at "CI is green — ready to merge". Merging, enabling auto-merge, dispatching a release or deploy, and changing cloud infrastructure or provider configuration each need the project owner's explicit go-ahead for that specific action; report the command instead of running it. A question from the owner, an approval of a different change, or the agent's own "I'll merge on green" is not that go-ahead.

## Building as an agent

Agents often run several at a time — subagents in one session, plus other sessions and other projects on the same machine. No process coordinates these builds, so each build has to limit its own memory and worker use. The failure is not a slow build but an unusable machine: once memory is oversubscribed the machine swaps, and swapping stalls every process, not only Gradle.

**Memory is the binding constraint, not CPU.** Each concurrent build needs its own daemon pair — the Gradle daemon (`org.gradle.jvmargs`) and the *separate* Kotlin compile daemon (`kotlin.daemon.jvmargs`), both 3 GB in [`gradle.properties`](./gradle.properties) — plus out-of-process Kotlin/Native for the iOS targets and a test JVM for Paparazzi. A daemon serves one build at a time, so a second concurrent build forks a second pair instead of sharing the first. At roughly 6 GB a build, a 16 GB machine tops out near two.

In order of leverage:

1. **Don't build what you don't need.** A docs, comment, or guidance-only change has no runtime surface, so a compile verifies no part of the change. Skip the build.
2. **Scope the build to the change.** Prefer one module's task (`:feature:core:client:compileKotlin`) over the full six-target sweep (see `ukpt-verify`). `verifyArchitecture` and `validateTemplate` are cheap; `assembleDebug`, the full sweep, `recordPaparazzi`, and anything Kotlin/Native are not. Never `clean` unless the task genuinely depends on it — the configuration and build caches are on, and `clean` discards exactly what makes a rebuild cheap.
3. **Don't run heavy builds concurrently.** When orchestrating subagents, let them read, analyse, and edit in parallel — that part is cheap — then run compilation and verification one at a time. Parallelism belongs in the editing phase, not the build phase.
4. **Throttle a background build** with `--max-workers=2`. Use a small *fixed* cap rather than a fraction of the core count: you can't know how many agents are running, and a per-agent fraction still multiplies by the number of agents, whereas a fixed cap bounds what each one contributes. A **foreground** build — one the user is waiting on — should not be throttled; it should finish fast.
5. **Never override daemon memory on an invocation.** Passing `org.gradle.jvmargs` or `kotlin.daemon.jvmargs` on the command line means the running daemon no longer matches, so a new one is forked — asking for less memory gets you more of it. Those belong in `gradle.properties`, one value shared by everyone. For the same reason keep flags identical across agents doing the same kind of work: daemons are matched on their JVM args, so inconsistent flags fragment the daemon pool.

**Fresh worktrees.** A new git worktree starts without the gitignored `local.properties`, and unless whoever created it ran it, without the submodules checked out (`git submodule status` shows a leading `-` and the `embedded-*` directories are empty). Before the first build in a worktree, run `git submodule update --init --recursive`, and make sure `ANDROID_HOME` is exported (`export ANDROID_HOME=$HOME/Library/Android/sdk` on macOS): the variable covers the root build and both composite builds, so no `local.properties` is needed. Never copy the main checkout's `local.properties` into a worktree — besides `sdk.dir`, `local.properties` may contain tokens or signing secrets.

## Checking architecture rules as an agent

For most changes, don't start in the rule catalog. `./gradlew verifyArchitecture` runs in seconds, is incremental, and its failure output is scoped to the violation: the rule ID, its statement, its rationale, and one line per violating declaration. Membership and exhaustiveness failures also list the closest Constructs with a per-requirement checklist of what the declaration missed.

1. **Write the code by copying the nearest existing example.** `:feature:core` is the worked example; the neighbours in the module being edited are the next best thing.
2. **Run `./gradlew verifyArchitecture`.** Cheap enough to run speculatively.
3. **Look up only the rule ID that failed.** [`docs/rule-index.md`](./platform/common/architecture/docs/rule-index.md) maps the ID to its declaring source, and the layer page explains it with examples.

`verifyArchitecture` also prints a one-line advisory audit summary; `./gradlew auditArchitecture` prints the full advisory report. Advisory findings are review prompts, not build failures. Substantial ViewModel/State work — new screens, async-state refactors, domain projection changes — should consult the Client UI State rules and use the `ukpt-architecture-review` skill. A change that adds several domain interfaces at once runs that skill's domain contract inventory before the interfaces are written.

Read more widely when the change is shaped by the rules — a new feature slice or subsystem, a Construct the catalog does not have yet, a refactor that moves declarations between layers — and stop once the shape is clear. For small and medium edits it does not pay: the index states rules, while only the engine states how they are tested, so a front-to-back read can still miss the answer (`ClientUi.exhaustive` reads "every top-level declaration must match exactly one Construct"; that `private` declarations are exempt appears only in the engine's classification code).

## Verification

For a combined run of a module's JVM tests, use its `jvmTest` (multiplatform) or `test`
(plain JVM). Gradle's default worker runs all selected classes in that task. For separate
category test reports and line coverage, use `testCoverageReport`.
Kover writes one coverage file per test task. Category tasks share an index of the compiled
host tests' JUnit tags, so an empty Jupiter category needs no test worker. Plain and
instrumented test results have separate build-cache entries.

Coverage runs instrument classes under `feature`, `platform`, `app` and `ukpt.projectNamespace`.
Add other production packages in the root `testCoverage { }` block with
`instrumentedPackages("ukpt.tools.*")`. The report names a source file for each missing
package root. After adding a root, rerun `./gradlew testCoverageReport` to measure those classes.
In a warm UKPT run with two Gradle workers and the build cache disabled,
`:platform:client:design:testAndroidHostTest` took 4.74 s without Kover, 5.39 s with package
includes and 7.62 s with unrestricted instrumentation. Both coverage runs produced identical
`coverage.json` files for the module.

While iterating, run only the tests the change affects: `ukpt-testing`, "Development loop", maps each kind of change to its tasks. Before handing back a feature, run the feature's own categories. Before opening a pull request, compile every platform (client + server) and run every category: the `ukpt-verify` sweep. CI (`.github/workflows/ci.yml`) runs the same sweep on every pull request.

A failed build lists its failures at the end of the output and writes `summary.md` and an HTML report to `build/reports/build-failures/`. Read the summary before the build log. Details: `ukpt-verify`, "Reading a failed build".

## Reference

- `ukpt-run` — per-platform run commands, dev database setup and env switches.
- `ukpt-testing` — test categories and their annotations, where each test lives, per-category tasks, which tests to run while iterating, the Subcutaneous Test harness and coverage, robots, `Testing.*` rule failures.
- `ukpt-test-audit` — mutation testing: `./gradlew runMutants`, the `mutation { }` catalog, and triage of survived and uncovered mutants.
- `ukpt-drive-app` — drive the running desktop app through the Compose Hot Reload MCP server: semantic tree, clicks, screenshots, hot reload, runtime errors.
- `ukpt-traces` — (beta) record traces in a local Jaeger (`traceViewerStart`, `UKPT_TRACE_EXPORT`) and print a trace as a tree across client and server.
- `ukpt-verify-web` — wasm bundle and runtime verification.
- `ukpt-web-deploy` — serving the web client: brotli-compressed wasm, headers, cache policy, host recipes.
- `ukpt-html-web` — the Compose HTML web client: HTML screens, design tokens, gates, removing it.
- `ukpt-ui-atlas` — `./gradlew generateUiAtlas`, manifest schema.
- `ukpt-server-packaging` — fat jar build, service-file checks, smoke test.
- `ukpt-feature-slice` — scaffold `:feature:<name>:{api,client,server}`.
- `ukpt-urpc-service` — add or change a `@Urpc` service end-to-end.
- `ukpt-design-system` — design system tokens and primitives.
