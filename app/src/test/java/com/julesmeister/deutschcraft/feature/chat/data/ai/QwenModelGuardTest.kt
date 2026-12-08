package com.julesmeister.deutschcraft.feature.chat.data.ai

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Fails when the configured QWEN_MODEL has not been verified end to end.
 * List: harness/contracts/qwen-verified-models.txt
 *
 * A failure here means "unverified", not "proven broken". Run a live
 * smoke test, inspect any backend error body, then update the list.
 */
class QwenModelGuardTest {

    private fun configuredModel(): String {
        val gradleFile =
            listOf(File("build.gradle.kts"), File("app/build.gradle.kts"))
                .firstOrNull { it.isFile && it.readText().contains("QWEN_MODEL") }
                ?: error("app build.gradle.kts with QWEN_MODEL not found (cwd=${File(".").absolutePath})")

        val text = gradleFile.readText()
        val tail = text.substring(text.indexOf("\"QWEN_MODEL\""))

        return Regex("qwen[A-Za-z0-9.\\-]+").find(tail)?.value
            ?: error("Could not read the QWEN_MODEL value.")
    }

    private fun verifiedModels(): List<String> {
        val file =
            listOf(
                File("../harness/contracts/qwen-verified-models.txt"),
                File("harness/contracts/qwen-verified-models.txt")
            ).firstOrNull { it.isFile }
                ?: error("qwen-verified-models.txt not found (cwd=${File(".").absolutePath})")

        return file.readLines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
    }

    @Test
    fun verifiedModelListIsNotEmpty() {
        assertFalse(verifiedModels().isEmpty())
    }

    @Test
    fun configuredModelIsOnTheVerifiedList() {
        val model = configuredModel()
        val verified = verifiedModels()

        assertTrue(
            "QWEN_MODEL '$model' is not on the verified list $verified. " +
                "Before accepting this model: (1) run a live smoke test, " +
                "(2) inspect the backend response body for any HTTP 4xx, " +
                "(3) review harness/contracts/qwen.md, " +
                "(4) then add it to harness/contracts/qwen-verified-models.txt " +
                "or revert QWEN_MODEL.",
            model in verified
        )
    }
}
