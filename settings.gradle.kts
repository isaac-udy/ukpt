rootProject.name = providers.gradleProperty("ukpt.projectName").get()

check(System.getenv("GITHUB_JOB") != "snapshots") { "Deliberate settings failure" }

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

apply(from = "gradle/embedded-sdk-location.settings.gradle.kts")

include(":app:client:common")
include(":app:client:android")
include(":app:client:desktop")
include(":app:client:web")
include(":app:client:web-html")
include(":app:client:telemetry")
include(":app:client:telemetry:tests")
include(":app:server")

include(":feature:core:api")
include(":feature:core:client")
include(":feature:core:server")
include(":feature:core:tests")

include(":platform:client:design")
include(":platform:client:design-html")
include(":platform:client:network")
include(":platform:client:ui")
include(":platform:common:architecture")
include(":platform:common:robots")
include(":platform:common:subcutaneous")
include(":platform:common:subcutaneous-server")
include(":platform:common:testing")
include(":platform:server:postgres")
include(":platform:server:development")
include(":platform:server:host")

includeBuild("embedded-enro") {
    name = "embedded-enro"
    dependencySubstitution {
         substitute(module("dev.enro:enro-processor")).using(project(":enro-processor"))
         substitute(module("dev.enro:enro-annotations")).using(project(":enro-annotations"))
         substitute(module("dev.enro:enro-test")).using(project(":enro-test"))
         substitute(module("dev.enro:enro-lint")).using(project(":enro-lint"))
         substitute(module("dev.enro:enro")).using(project(":enro"))
         substitute(module("dev.enro:enro-common")).using(project(":enro-common"))
         substitute(module("dev.enro:enro-runtime")).using(project(":enro-runtime"))
         substitute(module("dev.enro:enro-ui")).using(project(":enro-ui"))
         substitute(module("dev.enro:enro-html")).using(project(":enro-html"))
         substitute(module("dev.enro:enro-compat")).using(project(":enro-compat"))
         substitute(module("dev.enro:tests:application")).using(project(":tests:application"))
         substitute(module("dev.enro:tests:module-one")).using(project(":tests:module-one"))
    }
}

includeBuild("embedded-udytils") {
    name = "embedded-udytils"
    dependencySubstitution {
        substitute(module("dev.isaacudy.udytils:core")).using(project(":core"))
        substitute(module("dev.isaacudy.udytils:mutation-runtime")).using(project(":mutation-runtime"))
        substitute(module("dev.isaacudy.udytils:mutation-compiler-plugin")).using(project(":mutation-compiler-plugin"))
        substitute(module("dev.isaacudy.udytils:mutation-junit-driver")).using(project(":mutation-junit-driver"))
        substitute(module("dev.isaacudy.udytils:mutation-gradle-plugin")).using(project(":mutation-gradle-plugin"))
        substitute(module("dev.isaacudy.udytils:trace-runtime")).using(project(":trace-runtime"))
        substitute(module("dev.isaacudy.udytils:trace-otlp")).using(project(":trace-otlp"))
        substitute(module("dev.isaacudy.udytils:trace-enro")).using(project(":trace-enro"))
        substitute(module("dev.isaacudy.udytils:trace-compiler-plugin")).using(project(":trace-compiler-plugin"))
        substitute(module("dev.isaacudy.udytils:trace-gradle-plugin")).using(project(":trace-gradle-plugin"))
        substitute(module("dev.isaacudy.udytils:viewmodel")).using(project(":viewmodel"))
        substitute(module("dev.isaacudy.udytils:ui")).using(project(":ui"))
        substitute(module("dev.isaacudy.udytils:ui-html")).using(project(":ui-html"))
        substitute(module("dev.isaacudy.udytils:snapshot")).using(project(":snapshot"))
        substitute(module("dev.isaacudy.udytils:htmx")).using(project(":htmx"))
        substitute(module("dev.isaacudy.udytils:html-snapshot")).using(project(":html-snapshot"))
        substitute(module("dev.isaacudy.udytils:urpc-protocol")).using(project(":urpc:protocol"))
        substitute(module("dev.isaacudy.udytils:urpc-client")).using(project(":urpc:client"))
        substitute(module("dev.isaacudy.udytils:urpc-client-rest")).using(project(":urpc:client-rest"))
        substitute(module("dev.isaacudy.udytils:urpc-server")).using(project(":urpc:server"))
        substitute(module("dev.isaacudy.udytils:urpc-koin")).using(project(":urpc:koin"))
        substitute(module("dev.isaacudy.udytils:urpc-processor")).using(project(":urpc:processor"))
        substitute(module("dev.isaacudy.udytils:postgres-core")).using(project(":postgres-core"))
        substitute(module("dev.isaacudy.udytils:postgres-koin")).using(project(":postgres-koin"))
        substitute(module("dev.isaacudy.udytils:postgres-embedded")).using(project(":postgres-embedded"))
        substitute(module("dev.isaacudy.udytils:postgres-gradle-plugin")).using(project(":postgres-gradle-plugin"))
        // Never declared by a build file — the postgres Gradle plugin resolves it in its own
        // detached `postgresCodegenEngine` configuration — so without this it goes to Maven Central.
        substitute(module("dev.isaacudy.udytils:postgres-codegen")).using(project(":postgres-codegen"))
        substitute(module("dev.isaacudy.udytils:architecture-core")).using(project(":architecture-core"))
        substitute(module("dev.isaacudy.udytils:architecture-annotations")).using(project(":architecture-annotations"))
        substitute(module("dev.isaacudy.udytils:architecture-gradle-plugin")).using(project(":architecture-gradle-plugin"))
        substitute(module("dev.isaacudy.udytils:atlas-core")).using(project(":atlas-core"))
        substitute(module("dev.isaacudy.udytils:atlas-gradle-plugin")).using(project(":atlas-gradle-plugin"))
        substitute(module("dev.isaacudy.udytils:build-report-core")).using(project(":build-report:core"))
        substitute(module("dev.isaacudy.udytils:build-report-gradle-plugin")).using(project(":build-report:gradle-plugin"))
    }
}
