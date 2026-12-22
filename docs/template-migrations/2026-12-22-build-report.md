# Build report for failed builds

The root project applies the `dev.isaacudy.udytils.build-report` plugin. A failed build writes one
report of its compile errors, broken architecture rules, failed tests, failed snapshots and other
failed tasks to `build/reports/build-failures/`. In GitHub Actions the plugin also writes the step
summary and pull request annotations.

`.github/workflows/ci.yml` runs each job's tasks in one Gradle call with `--continue`. The
`.github/actions/upload-build-report` action uploads the report. The action replaces the
`test-reports` and `snapshot-failures` artifacts.

## Detection

`grep -n 'udytils.build-report' build.gradle.kts` prints no line when the project does not apply the
plugin.

## Migration

1. Move `embedded-udytils` to the template's commit.
2. Add the `build-report-core` and `build-report-gradle-plugin` substitutions to
   `settings.gradle.kts`, the `udytils-buildReportGradlePlugin` library to
   `gradle/libs.versions.toml`, and the `classpath(...)` and `apply(plugin = ...)` lines to the root
   `build.gradle.kts`. Copy each line from the template.
3. Copy `.github/actions/upload-build-report/action.yml`.
4. In each workflow job that runs Gradle, merge the job's Gradle steps into one call with
   `--continue`. Set `BUILD_REPORT_TITLE` on that step, and add the `upload-build-report` step with
   `if: failure()` after the step. A second failed Gradle call in one job replaces the first
   call's report.
5. Replace `./gradlew -p build-logic test` with the `:build-logic:test` task in the merged call.
6. Delete the project's own code that writes test, snapshot or compile failures to
   `GITHUB_STEP_SUMMARY`, and the steps that upload `test-reports` and `snapshot-failures`. Keep
   summaries of other data, such as a table of verification phases.
7. Search scripts and docs for the two removed artifact names.

Applying the plugin changes the build cache keys of the compile tasks once.

## Verification

Change an expected value in one unit test and run `./gradlew unitTest --continue`. The output ends
with "Build failed", the command and the failed test, and `build/reports/build-failures/` contains
`summary.md` and `build-failures.html`. Restore the test and run the command again: the build passes
and deletes the folder.
