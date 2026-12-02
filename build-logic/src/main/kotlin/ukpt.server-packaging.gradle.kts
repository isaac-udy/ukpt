import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import ukpt.server.DevDatabaseEnvironment
import ukpt.server.DevDatabaseSubgraph
import ukpt.server.SmokeTestFatJarTask
import ukpt.server.VerifyFatJarServiceFilesTask

/**
 * Convention plugin for the deployable server jar (`:app:server`).
 *
 * Applies: nothing
 * Configures: the Ktor/Shadow `shadowJar` task, and adds `verifyFatJarServiceFiles` and
 * `smokeTestFatJar`.
 *
 * `verifyFatJarServiceFiles` checks the built jar's ServiceLoader manifests against the packaged
 * dependencies' manifests, and `smokeTestFatJar` boots the built jar: a manifest that lost entries
 * passes `run` and every test, which read the unmerged classpath.
 */

// Ktor applies Shadow in response to the application plugin and registers `buildFatJar` after it.
pluginManager.withPlugin("com.gradleup.shadow") {
    tasks.withType<ShadowJar>().configureEach {
        mergeServiceFiles()
        dependencies {
            DevDatabaseSubgraph.moduleNotations.forEach { exclude(dependency(it)) }
            DevDatabaseSubgraph.projectPaths.forEach { exclude(project(it)) }
        }
    }

    // Read out here rather than inside the task-configuration action, where `the<…>()` would look
    // the extension up on the task instead of on the project.
    val applicationMainClass = the<JavaApplication>().mainClass
    val fatJarFile = tasks.named<ShadowJar>("shadowJar").flatMap { it.archiveFile }
    val packagedClasspath = configurations.named("runtimeClasspath").map { configuration ->
        configuration.incoming
            .artifactView { componentFilter { !DevDatabaseSubgraph.componentFilter().isSatisfiedBy(it) } }
            .files
    }
    val developmentClasspath = configurations.named("runtimeClasspath").map { configuration ->
        configuration.incoming
            .artifactView { componentFilter(DevDatabaseSubgraph.componentFilter()) }
            .files
    }

    val serviceFileCheck = tasks.register<VerifyFatJarServiceFilesTask>("verifyFatJarServiceFiles") {
        group = LifecycleBasePlugin.VERIFICATION_GROUP
        description = "Fails when the fat jar's META-INF/services manifests omit a provider that a " +
            "packaged dependency declares."
        fatJar.set(fatJarFile)
        this.packagedClasspath.from(packagedClasspath)
        report.set(layout.buildDirectory.file("reports/packaging/fat-jar-service-files.txt"))
    }
    tasks.named { it == "check" || it == "buildFatJar" }.configureEach { dependsOn(serviceFileCheck) }

    tasks.register<SmokeTestFatJarTask>("smokeTestFatJar") {
        group = LifecycleBasePlugin.VERIFICATION_GROUP
        description = "Builds the fat jar and boots it against a throwaway database, the way a " +
            "container would."
        dependsOn("buildFatJar")
        fatJar.set(fatJarFile)
        this.developmentClasspath.from(developmentClasspath)
        mainClass.set(applicationMainClass)
        forbiddenJarEntryPatterns.set(DevDatabaseSubgraph.forbiddenJarEntryPatterns)
        environment.put(DevDatabaseEnvironment.MODE, DevDatabaseEnvironment.MODE_EPHEMERAL)
        portVariable.set(DevDatabaseEnvironment.PORT)
        expectedLogFragments.set(
            listOf(
                // The two clobbered-manifest failure modes: Flyway throws, or finds nothing to do
                // and reports success.
                "Flyway migration complete:",
                // The dev database the jar itself does not contain came up off the added classpath.
                "Dev database: embedded-ephemeral",
            ),
        )
        bootTimeoutSeconds.set(90L)
        javaHome.set(providers.systemProperty("java.home"))
        report.set(layout.buildDirectory.file("reports/packaging/fat-jar-smoke-test.txt"))
    }
}
