package ukpt.server

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File
import java.util.zip.ZipException
import java.util.zip.ZipFile

/** Fails when the fat jar's `META-INF/services` manifests omit a provider that a packaged dependency declares. */
abstract class VerifyFatJarServiceFilesTask : DefaultTask() {

    /** The dependencies packaged into [fatJar], without the ones the jar excludes. */
    @get:Classpath
    abstract val packagedClasspath: ConfigurableFileCollection

    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val fatJar: RegularFileProperty

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun verify() {
        val dependencies = packagedClasspath.files
            .map { ServiceFileDeclarations(origin = it.name, providersByPath = providersIn(it)) }
            .filter { it.providersByPath.isNotEmpty() }
        val jar = fatJar.get().asFile
        val missing = ServiceFileMerge.missing(dependencies, providersInArchive(jar))

        val text = if (missing.isEmpty()) {
            "${jar.name} lists every provider its dependencies declare in " +
                "${dependencies.flatMap { it.providersByPath.keys }.toSet().size} ServiceLoader manifest path(s).\n"
        } else {
            ServiceFileMerge.failureMessage(jar.name, missing)
        }
        report.get().asFile.apply {
            parentFile.mkdirs()
            writeText(text)
        }
        if (missing.isNotEmpty()) throw GradleException(text)
    }

    private fun providersIn(entry: File): Map<String, Set<String>> = when {
        entry.isDirectory -> providersInDirectory(entry)
        entry.isFile -> providersInArchive(entry)
        else -> emptyMap()
    }

    private fun providersInDirectory(root: File): Map<String, Set<String>> =
        File(root, ServiceFileMerge.SERVICES_PREFIX).listFiles().orEmpty()
            .filter(File::isFile)
            .associate { "${ServiceFileMerge.SERVICES_PREFIX}${it.name}" to ServiceFileMerge.providers(it.readText()) }

    private fun providersInArchive(archive: File): Map<String, Set<String>> = try {
        ZipFile(archive).use { zip ->
            zip.entries().asSequence()
                .filter { !it.isDirectory && ServiceFileMerge.isProviderFile(it.name) }
                .associate { entry ->
                    entry.name to ServiceFileMerge.providers(zip.getInputStream(entry).bufferedReader().readText())
                }
        }
    } catch (_: ZipException) {
        // A classpath entry that is not an archive declares no providers.
        emptyMap()
    }
}
