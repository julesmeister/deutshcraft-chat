package com.julesmeister.deutschcraft.core.database

import androidx.room.migration.Migration
import com.julesmeister.deutschcraft.core.database.migration.DatabaseMigrations
import com.julesmeister.deutschcraft.core.database.migration.MissionSyncDatabaseMigration
import com.julesmeister.deutschcraft.core.database.migration.SyncDatabaseMigration
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Static guards for the Room migration chain and schema exports.
 * Contract: harness/contracts/room.md
 *
 * These tests do not execute SQL. Real data-preservation tests
 * require an instrumented MigrationTestHelper run.
 */
class RoomMigrationContractTest {

    private val migrationPackage =
        "src/main/java/com/julesmeister/deutschcraft/core/database/migration"

    private val syncColumnsPerTable =
        setOf(
            "syncStatus",
            "remoteVersion",
            "lastSyncedAt",
            "updatedAt",
            "isDeleted",
            "deletedAt"
        )

    private val missionSyncColumns =
        setOf(
            "syncStatus",
            "remoteVersion",
            "lastSyncedAt",
            "isDeleted",
            "deletedAt"
        )

    private fun moduleFile(relative: String): File {
        return listOf(File(relative), File("app", relative))
            .firstOrNull { it.exists() }
            ?: error(
                "Not found: $relative (cwd=${File(".").absolutePath})"
            )
    }

    private fun schemaDirectory(): File {
        return moduleFile("schemas")
            .walkTopDown()
            .filter { it.isDirectory }
            .firstOrNull { directory ->
                directory.listFiles()
                    ?.any { it.name.endsWith(".json") } == true
            }
            ?: error("No schema export directory found.")
    }

    private fun schemaRoot(version: Int) =
        Json.parseToJsonElement(
            File(schemaDirectory(), "${version}.json").readText()
        ).jsonObject

    private fun columns(version: Int, table: String): Set<String> {
        val entities =
            schemaRoot(version)["database"]!!
                .jsonObject["entities"]!!
                .jsonArray
                .map { it.jsonObject }

        val entity =
            entities.firstOrNull {
                it["tableName"]!!.jsonPrimitive.content == table
            } ?: return emptySet()

        return entity["fields"]!!
            .jsonArray
            .map { it.jsonObject["columnName"]!!.jsonPrimitive.content }
            .toSet()
    }

    private fun declaredVersion(): Int {
        val source =
            moduleFile(
                "src/main/java/com/julesmeister/deutschcraft/core/database/DeutschCraftDatabase.kt"
            ).readText()

        val match =
            Regex("""\bversion\s*=\s*(\d+)""").find(source)
                ?: error("Database version declaration not found.")

        return match.groupValues[1].toInt()
    }

    private fun registeredMigrations(): List<Migration> {
        return DatabaseMigrations.ALL.toList() +
            SyncDatabaseMigration.MIGRATION_19_20 +
            MissionSyncDatabaseMigration.MIGRATION_20_21
    }

    // ---------------- schema exports ----------------

    @Test
    fun declaredDatabaseVersionHasMatchingSchemaExport() {
        val version = declaredVersion()

        val exported =
            schemaRoot(version)["database"]!!
                .jsonObject["version"]!!
                .jsonPrimitive.content.toInt()

        assertEquals(version, exported)
    }

    @Test
    fun everySchemaFileNameMatchesItsInternalVersion() {
        val files =
            schemaDirectory().listFiles()!!
                .filter { it.name.endsWith(".json") }

        assertTrue("No schema exports found.", files.isNotEmpty())

        files.forEach { file ->
            val internal =
                Json.parseToJsonElement(file.readText())
                    .jsonObject["database"]!!
                    .jsonObject["version"]!!
                    .jsonPrimitive.content.toInt()

            assertEquals(
                "Schema ${file.name} declares version $internal",
                file.nameWithoutExtension.toInt(),
                internal
            )
        }
    }

    @Test
    fun syncEraSchemaHistoryIsPreserved() {
        val directory = schemaDirectory()

        listOf(19, 20, 21).forEach { version ->
            assertTrue(
                "Schema export $version.json was removed.",
                File(directory, "$version.json").exists()
            )
        }

        assertTrue(declaredVersion() >= 21)
    }

    // ---------------- migration chain ----------------

    @Test
    fun registeredMigrationsMoveForwardAndAreUnique() {
        val migrations = registeredMigrations()

        migrations.forEach {
            assertTrue(
                "Migration ${it.startVersion}->${it.endVersion} does not move forward.",
                it.endVersion > it.startVersion
            )
        }

        val pairs = migrations.map { it.startVersion to it.endVersion }

        assertEquals(
            "Duplicate migration registered: $pairs",
            pairs.size,
            pairs.toSet().size
        )
    }

    @Test
    fun syncMigrationsAreSingleVersionSteps() {
        assertEquals(19, SyncDatabaseMigration.MIGRATION_19_20.startVersion)
        assertEquals(20, SyncDatabaseMigration.MIGRATION_19_20.endVersion)
        assertEquals(20, MissionSyncDatabaseMigration.MIGRATION_20_21.startVersion)
        assertEquals(21, MissionSyncDatabaseMigration.MIGRATION_20_21.endVersion)
    }

    @Test
    fun migrationPathExistsFrom19ToCurrentVersion() {
        val edges = registeredMigrations().groupBy { it.startVersion }
        val target = declaredVersion()

        println(
            "Registered migrations: " +
                registeredMigrations()
                    .sortedBy { it.startVersion }
                    .joinToString { "${it.startVersion}->${it.endVersion}" }
        )

        val visited = mutableSetOf(19)
        val queue = ArrayDeque(listOf(19))

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            edges[current].orEmpty().forEach { migration ->
                if (visited.add(migration.endVersion)) {
                    queue.addLast(migration.endVersion)
                }
            }
        }

        assertTrue(
            "No migration path from 19 to $target. Reachable: $visited",
            target in visited
        )
    }

    // ---------------- sync columns ----------------

    @Test
    fun version20AddsConversationAndMessageSyncColumns() {
        assertFalse(columns(19, "conversations").contains("isDeleted"))
        assertFalse(columns(19, "conversations").contains("deletedAt"))
        assertFalse(columns(19, "messages").contains("updatedAt"))
        assertFalse(columns(19, "messages").contains("isDeleted"))
        assertFalse(columns(19, "messages").contains("deletedAt"))

        assertTrue(columns(20, "conversations").containsAll(setOf("isDeleted", "deletedAt")))
        assertTrue(columns(20, "messages").containsAll(setOf("updatedAt", "isDeleted", "deletedAt")))
    }

    @Test
    fun version21AddsConversationMissionSyncColumns() {
        val before = columns(20, "conversation_missions")
        val after = columns(21, "conversation_missions")

        missionSyncColumns.forEach { column ->
            assertFalse("v20 unexpectedly has $column", before.contains(column))
            assertTrue("v21 is missing $column", after.contains(column))
        }
    }

    @Test
    fun currentSchemaKeepsSyncColumnsOnEverySyncedTable() {
        val version = declaredVersion()

        listOf("conversations", "messages", "conversation_missions").forEach { table ->
            val actual = columns(version, table)

            assertTrue(
                "Table $table is missing sync columns: ${syncColumnsPerTable - actual}",
                actual.containsAll(syncColumnsPerTable)
            )
        }
    }

    // ---------------- source guards ----------------

    @Test
    fun migrationSqlDeclaresEverySyncColumn() {
        val v20 = moduleFile("$migrationPackage/SyncDatabaseMigration.kt").readText()
        val v21 = moduleFile("$migrationPackage/MissionSyncDatabaseMigration.kt").readText()

        listOf("isDeleted", "deletedAt", "updatedAt").forEach { column ->
            assertTrue(
                "v20 migration SQL does not add $column",
                Regex("""ADD COLUMN\s+$column\b""").containsMatchIn(v20)
            )
        }

        missionSyncColumns.forEach { column ->
            assertTrue(
                "v21 migration SQL does not add $column",
                Regex("""ADD COLUMN\s+$column\b""").containsMatchIn(v21)
            )
        }
    }

    @Test
    fun databaseModuleRegistersAllSyncMigrations() {
        val module =
            moduleFile(
                "src/main/java/com/julesmeister/deutschcraft/core/di/DatabaseModule.kt"
            ).readText()

        assertTrue(module.contains("DatabaseMigrations.ALL"))
        assertTrue(module.contains("SyncDatabaseMigration.MIGRATION_19_20"))
        assertTrue(module.contains("MissionSyncDatabaseMigration.MIGRATION_20_21"))
    }

    @Test
    fun productionSourceNeverFallsBackToDestructiveMigration() {
        val offenders =
            moduleFile("src/main/java")
                .walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .flatMap { file ->
                    file.readLines()
                        .map { it.trim() }
                        .filter { line ->
                            line.contains("fallbackToDestructiveMigration") &&
                                !line.startsWith("//") &&
                                !line.startsWith("*") &&
                                !line.startsWith("/*")
                        }
                        .map { "${file.name}: $it" }
                        .asSequence()
                }
                .toList()

        assertTrue(
            "Destructive migration fallback found: $offenders",
            offenders.isEmpty()
        )
    }
}
