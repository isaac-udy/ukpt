plugins {
    id("ukpt.compose-library")
    alias(libs.plugins.kotlinKsp)
}

private val projectNamespace = providers.gradleProperty("ukpt.projectNamespace").get()

kotlin {
    @Suppress("UnstableApiUsage")
    android {
        // Distinct from the application module's namespace (AGP 9 requires unique namespaces).
        namespace = "$projectNamespace.common"
    }

    // iOS framework consumed by the iOS application (an Xcode project consuming `App.framework`).
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "App"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.feature.core.client)

            // The design system: App() installs UkptTheme once, above navigation.
            implementation(projects.platform.client.design)

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.components.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)

            // Exposed as `api` because this module's public API surface includes Enro types
            // (the @NavigationComponent object and the generated installNavigationController).
            api(libs.enro.core)
            implementation(libs.udytils.ui)
            implementation(libs.udytils.traceEnro)
            implementation(projects.app.client.telemetry)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.composeViewmodel)

            implementation(projects.platform.client.network)
        }
        wasmJsMain.dependencies {
            implementation(libs.kotlinx.browser)
        }
        commonTest.dependencies {
            implementation(projects.platform.common.testing)
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            implementation(libs.koin.test)
        }
    }
}

dependencies {
    add("kspCommonMainMetadata", libs.enro.processor)
    add("kspAndroid", libs.enro.processor)
    add("kspJvm", libs.enro.processor)
    add("kspWasmJs", libs.enro.processor)
    add("kspIosArm64", libs.enro.processor)
    add("kspIosSimulatorArm64", libs.enro.processor)
}
