plugins {
    // Compose library + Paparazzi host-test wiring: the design-system docs are backed by
    // preview-driven doc-surface snapshots (see design-system/README.md).
    id("ukpt.snapshot-testing")
    id("ukpt.html-web")
}

tasks.withType<Test>().matching { it.name == "jvmTest" || it.name == "checkTest" }.configureEach {
    inputs.files(fileTree("design-system"), fileTree("src/androidHostTest/snapshots/images"))
        .withPropertyName("designDocumentation").withPathSensitivity(PathSensitivity.RELATIVE)
}

kotlin {
    @Suppress("UnstableApiUsage")
    android {
        namespace = "platform.design"
    }
    sourceSets {
        commonMain.dependencies {
            // `api` for anything whose types appear in the token surface: UkptColors exposes
            // Color, UkptTypography exposes TextStyle, and callers construct both.
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui)

            // material3 is an implementation detail *while primitives are built from foundation*:
            // UkptTheme wraps a MaterialTheme so raw material internals (text-field decoration,
            // dividers, LocalContentColor) inherit the tokens, but no Ukpt* type exposes a
            // material3 type. A project that bases its primitives on Material3 instead — see
            // design-system/README.md, "What to build primitives on" — should promote this to
            // `api`, since material types then appear in the primitives' own surface.
            implementation(libs.compose.material3)

            // Bundled design-system assets (fonts, drawables) live in commonMain/composeResources.
            implementation(libs.compose.components.resources)
        }
        commonTest.dependencies {
            implementation(projects.platform.common.testing)
            implementation(libs.kotlin.test)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.udytils.snapshot)
            // Unified @Preview for the doc surfaces — discovered by PreviewSnapshotTest and
            // rendered inside DocSurface's fixed-size container.
            implementation(libs.compose.uiToolingPreview)
        }
    }
}
