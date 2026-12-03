package ukpt.server

/** The providers one classpath entry declares, keyed by `META-INF/services/…` path. [origin] names the entry in a report. */
data class ServiceFileDeclarations(
    val origin: String,
    val providersByPath: Map<String, Set<String>>,
)

/** Providers that dependencies declare at [servicePath] and the fat jar's copy of that path does not list. */
data class MissingProviders(
    val servicePath: String,
    val providers: Set<String>,
    val declaredBy: List<String>,
)

/**
 * Compares the fat jar's ServiceLoader manifests with the manifests of the dependencies packaged into it.
 *
 * A fat jar contains one file per path, so two dependencies that declare the same manifest path must be merged
 * into one file. A manifest that lost a dependency's lines still loads, so only this comparison or a boot of the
 * jar finds the loss.
 */
object ServiceFileMerge {

    const val SERVICES_PREFIX: String = "META-INF/services/"

    /** Only the flat provider files are ServiceLoader's; a deeper path is another tool's use of the directory. */
    fun isProviderFile(entryName: String): Boolean =
        entryName.startsWith(SERVICES_PREFIX) &&
            entryName.length > SERVICES_PREFIX.length &&
            entryName.count { it == '/' } == 2

    /** The provider class names in a manifest, without comments and blank lines, as ServiceLoader parses them. */
    fun providers(manifest: String): Set<String> =
        manifest.lineSequence()
            .map { it.substringBefore('#').trim() }
            .filter { it.isNotEmpty() }
            .toSet()

    fun missing(
        dependencies: List<ServiceFileDeclarations>,
        fatJarProvidersByPath: Map<String, Set<String>>,
    ): List<MissingProviders> {
        val originsByProviderByPath = sortedMapOf<String, MutableMap<String, MutableSet<String>>>()
        dependencies.forEach { dependency ->
            dependency.providersByPath.forEach { (path, providers) ->
                val originsByProvider = originsByProviderByPath.getOrPut(path) { mutableMapOf() }
                providers.forEach { originsByProvider.getOrPut(it) { sortedSetOf() } += dependency.origin }
            }
        }
        return originsByProviderByPath.mapNotNull { (path, originsByProvider) ->
            val packaged = fatJarProvidersByPath[path].orEmpty()
            val absent = originsByProvider.filterKeys { it !in packaged }
            if (absent.isEmpty()) return@mapNotNull null
            MissingProviders(
                servicePath = path,
                providers = absent.keys.toSortedSet(),
                declaredBy = absent.values.flatten().distinct().sorted(),
            )
        }
    }

    fun failureMessage(fatJarName: String, missing: List<MissingProviders>): String = buildString {
        appendLine(
            "$fatJarName is missing providers from ${missing.size} ServiceLoader manifest(s) that its " +
                "dependencies declare. ServiceLoader in the deployed jar does not find these providers.",
        )
        appendLine()
        missing.forEach { entry ->
            appendLine("  ${entry.servicePath}")
            appendLine("    declared by ${entry.declaredBy.joinToString()}")
            entry.providers.forEach { appendLine("    missing $it") }
        }
        appendLine()
        appendLine(
            "Fix: delete the module's own copy of each listed manifest under src/main/resources/META-INF/services, " +
                "or add the missing providers to that copy. shadowJar must call mergeServiceFiles() " +
                "(ukpt.server-packaging).",
        )
    }
}
