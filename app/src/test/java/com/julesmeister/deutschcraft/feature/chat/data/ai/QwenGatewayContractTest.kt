package com.julesmeister.deutschcraft.feature.chat.data.ai

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Source-level guards for every class that builds a Qwen request.
 * Contract: harness/contracts/qwen.md
 *
 * Presence checks only. They do not prove runtime behavior.
 */
class QwenGatewayContractTest {

    private fun productionRoot(): File {
        return listOf(File("src/main/java"), File("app/src/main/java"))
            .firstOrNull { it.isDirectory }
            ?: error("Production source not found (cwd=${File(".").absolutePath})")
    }

    private fun kotlinFiles(): List<File> {
        return productionRoot()
            .walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .toList()
    }

    private fun requestBuilders(): List<File> {
        return kotlinFiles().filter { file ->
            file.readLines().any { line ->
                val trimmed = line.trim()

                trimmed.contains("QwenChatCompletionRequest(") &&
                    !trimmed.contains("data class") &&
                    !trimmed.startsWith("import ")
            }
        }
    }

    @Test
    fun requestBuildersAreDiscovered() {
        val builders = requestBuilders()

        println("Qwen request builders (${builders.size}):")
        builders.forEach { println("  ${it.name}") }

        assertTrue(
            "Expected at least 5 request-building classes; found ${builders.size}. " +
                "Scan path may be wrong, or request construction moved.",
            builders.size >= 5
        )
    }

    @Test
    fun everyBuilderReadsModelFromBuildConfig() {
        val offenders =
            requestBuilders()
                .filter { !it.readText().contains("BuildConfig.QWEN_MODEL") }
                .map { it.name }

        assertTrue(
            "These classes build requests without BuildConfig.QWEN_MODEL: $offenders",
            offenders.isEmpty()
        )
    }

    @Test
    fun everyBuilderRequestsStructuredJsonOutput() {
        val offenders =
            requestBuilders()
                .filter { !it.readText().contains("QwenResponseFormat(") }
                .map { it.name }

        assertTrue(
            "These classes build requests without a response format: $offenders",
            offenders.isEmpty()
        )
    }

    @Test
    fun everyBuilderSetsThinkingModeExplicitly() {
        val offenders =
            requestBuilders()
                .filter { !it.readText().contains("enableThinking") }
                .map { it.name }

        assertTrue(
            "These classes never set enableThinking: $offenders",
            offenders.isEmpty()
        )
    }

    @Test
    fun noProductionClassHardcodesAModelIdentifier() {
        val literal = Regex("\"qwen[0-9][^\"]*\"")

        val offenders =
            kotlinFiles().flatMap { file ->
                file.readLines()
                    .withIndex()
                    .filter { (_, line) ->
                        literal.containsMatchIn(line) &&
                            !line.trim().startsWith("//") &&
                            !line.trim().startsWith("*")
                    }
                    .map { (index, line) -> "${file.name}:${index + 1}: ${line.trim()}" }
            }

        assertTrue(
            "Hardcoded model identifiers bypass BuildConfig.QWEN_MODEL: $offenders",
            offenders.isEmpty()
        )
    }
}
