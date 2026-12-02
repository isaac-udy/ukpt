package ukpt.server

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServiceFileMergeTest {

    private val flywayPlugin = "META-INF/services/org.flywaydb.core.extensibility.Plugin"
    private val exposedDialect = "META-INF/services/org.jetbrains.exposed.Dialect"

    private val core = ServiceFileDeclarations("flyway-core-13.13.0.jar", mapOf(flywayPlugin to setOf("a.Core", "b.Core")))
    private val postgres = ServiceFileDeclarations("flyway-database-postgresql-13.13.0.jar", mapOf(flywayPlugin to setOf("c.Postgres")))

    @Test
    fun passesWhenTheJarListsTheUnionOfEveryDeclaration() {
        val missing = ServiceFileMerge.missing(
            listOf(core, postgres),
            mapOf(flywayPlugin to setOf("a.Core", "b.Core", "c.Postgres")),
        )

        assertEquals(emptyList(), missing)
    }

    @Test
    fun reportsTheProvidersAndDeclarersALastWinsCopyDropped() {
        val missing = ServiceFileMerge.missing(
            listOf(core, postgres),
            mapOf(flywayPlugin to setOf("c.Postgres")),
        )

        assertEquals(
            listOf(MissingProviders(flywayPlugin, setOf("a.Core", "b.Core"), listOf("flyway-core-13.13.0.jar"))),
            missing,
        )
    }

    @Test
    fun reportsAManifestPathTheJarDoesNotContain() {
        val dialect = ServiceFileDeclarations("exposed-jdbc-1.6.1.jar", mapOf(exposedDialect to setOf("d.Dialect")))

        val missing = ServiceFileMerge.missing(listOf(dialect), emptyMap())

        assertEquals(listOf(exposedDialect), missing.map(MissingProviders::servicePath))
    }

    @Test
    fun acceptsProvidersTheJarAddsBeyondItsDependencies() {
        val missing = ServiceFileMerge.missing(
            listOf(postgres),
            mapOf(flywayPlugin to setOf("c.Postgres", "e.ModuleOwn")),
        )

        assertEquals(emptyList(), missing)
    }

    @Test
    fun parsesProvidersAsServiceLoaderDoes() {
        val manifest = "# comment\n a.Core \n\nb.Core # trailing comment\n"

        assertEquals(setOf("a.Core", "b.Core"), ServiceFileMerge.providers(manifest))
    }

    @Test
    fun treatsOnlyFlatServicesEntriesAsProviderFiles() {
        assertTrue(ServiceFileMerge.isProviderFile(flywayPlugin))
        assertFalse(ServiceFileMerge.isProviderFile("META-INF/services/"))
        assertFalse(ServiceFileMerge.isProviderFile("META-INF/services/nested/Thing"))
        assertFalse(ServiceFileMerge.isProviderFile("META-INF/MANIFEST.MF"))
    }

    @Test
    fun namesThePathDeclarerAndMissingProviderInTheFailureMessage() {
        val message = ServiceFileMerge.failureMessage(
            "server-all.jar",
            listOf(MissingProviders(flywayPlugin, setOf("a.Core"), listOf("flyway-core-13.13.0.jar"))),
        )

        assertTrue("server-all.jar" in message)
        assertTrue(flywayPlugin in message)
        assertTrue("flyway-core-13.13.0.jar" in message)
        assertTrue("missing a.Core" in message)
    }
}
