# Compose Multiplatform 1.13, AGP 9.4.1, JVM 17 and the fat-jar service-file check

The template builds with Compose Multiplatform 1.13.0, AGP 9.4.1, Gradle 9.9.3, KSP 2.3.14 and
compileSdk 37.1, and targets JVM 17. androidx Compose 1.13 declares a minimum compileSdk of 37.1
in its AAR metadata, so `checkDebugAarMetadata` fails on a module that compiles against 37.0.
Other version changes in `gradle/libs.versions.toml`: Ktor 3.6.2, logback 1.6.8, JUnit 6.1.3,
Konsist 0.18.1, Paparazzi 2.0.0-alpha05.1, ComposablePreviewScanner 0.11.0, kotlinx-serialization
1.13.0, kotlinx-io 0.9.3, androidx core 1.19.1 and appcompat 1.8.0. The `embedded-udytils` pin
moves to Flyway 13.13.0 and Exposed 1.6.1.

The `embedded-enro` and `embedded-udytils` pins require AGP 9.4.1, because Gradle refuses two AGP
versions in one composite build. The published Enro and Udytils artifacts in these pins target
JVM 17, so a JVM 11 consumer of either artifact fails to compile. Sync both pins, the catalog,
the Gradle wrapper and build-logic in one step.

The server's fat jar no longer contains a hand-merged
`app/server/src/main/resources/META-INF/services/org.flywaydb.core.extensibility.Plugin`. Shadow
merges the ServiceLoader manifests of the packaged dependencies. The new
`verifyFatJarServiceFiles` task (from `ukpt.server-packaging`, run by `check` and `buildFatJar`)
fails when the fat jar's copy of a manifest omits a provider that a packaged dependency declares.
`verifyFatJarServiceFiles` replaces `verifyRuntimeServiceFiles`.

## Detection

- `grep -rn "androidLibrary {" --include=build.gradle.kts .` lists module build files that use the
  old Android KMP accessor. The template build-logic configures the target as `android {}`.
- `grep -rn "JVM_11\|VERSION_11" --include='*.kts' .` lists project-owned build files that still
  target JVM 11.
- `grep -rn "compileSdk = " --include=build.gradle.kts .` lists Android application modules that
  set compileSdk without the minor API level.
- `grep -rn "Xcontext-parameters\|Xexplicit-backing-fields" --include=build.gradle.kts .` lists
  module build files that still pass the preview flags. Kotlin 2.4 enables both features.
- `grep -n "android-minSdk" gradle/libs.versions.toml` shows the project's minSdk. The Enro and
  Udytils pins require minSdk 24, so a lower value fails the Android manifest merge.
- `grep -rn "compose.web.targets\|useLegacyRenderNodeLayers\|AlignedToScreen\|CenteredOnScreen\|areWindowInsetsRulersEnabled\|PointerIcon.fromKeyword" --include='*.kt' --include='*.kts' .`
  lists project code that uses an API that Compose Multiplatform 1.13 renamed or removed. The
  Compose Multiplatform 1.13.0 release notes name each replacement.
- `grep -n "junit5" gradle/libs.versions.toml` finds the old catalog version key. The key is now
  `junit`.
- `ls app/server/src/main/resources/META-INF/services/` lists the hand-merged manifest and its
  README, if the project still has them.
- `grep -rn "verifyRuntimeServiceFiles" .` lists CI steps, scripts and docs that call the removed
  task.
- `grep -rn "no-configuration-cache" .github docs .agents` lists Paparazzi and `allTests` commands
  that still pass the flag. `recordPaparazzi`, `verifyPaparazzi`, `snapshotTest` and `allTests`
  work with the configuration cache.

## Migration

1. Sync `embedded-enro`, `embedded-udytils`, `gradle/libs.versions.toml`, the Gradle wrapper
   (`gradle/wrapper/`, `gradlew`, `gradlew.bat`) and `build-logic/` from the template. Delete
   `build-logic/gradle.properties` if the project's copy contains only
   `org.gradle.kotlin.dsl.skipMetadataVersionCheck`. In the catalog, rename the `junit5` version
   key to `junit` and update each `version.ref = "junit5"`.
2. Raise `android-minSdk` to 24 if Detection found a lower value. Fix each Compose 1.13 API use
   that Detection found. Run `./gradlew kotlinUpgradeYarnLock kotlinWasmUpgradeYarnLock` to
   rewrite `kotlin-js-store/yarn.lock` and `kotlin-js-store/wasm/yarn.lock` for Ktor 3.6.2.
3. In each module build file found in Detection, rename `androidLibrary {` to `android {`.
4. In `app/client/android/build.gradle.kts` and each other Android application module, replace
   `compileSdk = androidCompileSdk` with:
   ```kotlin
   compileSdk {
       version = release(androidCompileSdk) { minorApiLevel = androidCompileSdkMinor }
   }
   ```
   and declare `androidCompileSdkMinor` from `libs.versions.android.compileSdkMinor` next to
   `androidCompileSdk`.
5. Replace `JVM_11` with `JVM_17` and `VERSION_11` with `VERSION_17` in each file found in
   Detection.
6. Delete the `-Xcontext-parameters` and `-Xexplicit-backing-fields` flags and the comment above
   them from `app/client/android`, `app/client/web` and `app/client/web-html`. Delete a
   `compilerOptions {}` block that the deletion leaves empty.
7. Delete `app/server/src/main/resources/META-INF/services/org.flywaydb.core.extensibility.Plugin`
   and the `README.md` beside it. A project file at a `META-INF/services/` path replaces the
   dependencies' copies in the fat jar, so a hand-merged copy omits each provider that a later
   dependency version adds. Keep a project-owned manifest that declares the project's own
   providers. Replace each `verifyRuntimeServiceFiles` call with `verifyFatJarServiceFiles`.
8. Remove `--no-configuration-cache` from each Paparazzi and `allTests` command found in
   Detection.
9. Run `./gradlew snapshotTest`. Paparazzi 2.0.0-alpha05.1 draws a dialog centred over the scrim;
   alpha05 drew the dialog at the top left of the canvas, so each dialog preview's golden fails.
   Re-record the failing modules with `recordPaparazzi`, and open each changed golden before
   committing it.

## Verification

- `./gradlew :app:client:android:checkDebugAarMetadata` passes.
- The `ukpt-verify` sweep passes, including `verifyArchitecture` on Konsist 0.18.1 and every test
  category on JUnit 6.
- `./gradlew :app:server:smokeTestFatJar` passes. The report at
  `app/server/build/reports/packaging/fat-jar-service-files.txt` states that `server-all.jar` lists
  every provider its dependencies declare.
- `./gradlew snapshotTest` passes with the configuration cache on.
