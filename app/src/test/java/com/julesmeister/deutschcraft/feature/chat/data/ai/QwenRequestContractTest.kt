package com.julesmeister.deutschcraft.feature.chat.data.ai

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Wire-format contract for Qwen chat-completion requests and responses.
 * Contract: harness/contracts/qwen.md
 *
 * These tests prove field names and structure only. They cannot prove
 * that a provider accepts a particular model or parameter combination.
 */
class QwenRequestContractTest {

    private val wireJson = Json { encodeDefaults = true }

    private val lenientJson = Json { ignoreUnknownKeys = true }

    private fun sampleRequest(): QwenChatCompletionRequest {
        return QwenChatCompletionRequest(
            model = "qwen-test-model",
            messages = listOf(
                QwenMessage(role = "system", content = "Du bist Emil."),
                QwenMessage(role = "user", content = "Hallo!")
            ),
            enableThinking = false,
            temperature = 0.62,
            maxTokens = 321,
            responseFormat = QwenResponseFormat(type = "json_object")
        )
    }

    private fun encode(
        request: QwenChatCompletionRequest,
        json: Json
    ): JsonObject {
        val text =
            json.encodeToString(
                QwenChatCompletionRequest.serializer(),
                request
            )

        return json.parseToJsonElement(text).jsonObject
    }

    // ---------------- request wire names ----------------

    @Test
    fun requestUsesSnakeCaseWireNames() {
        val body = encode(sampleRequest(), wireJson)

        listOf(
            "model",
            "messages",
            "enable_thinking",
            "temperature",
            "max_tokens",
            "response_format"
        ).forEach { key ->
            assertTrue("Request is missing wire field '$key'. Keys=${body.keys}", body.containsKey(key))
        }
    }

    @Test
    fun requestNeverUsesCamelCaseWireNames() {
        val body = encode(sampleRequest(), wireJson)

        listOf("enableThinking", "maxTokens", "responseFormat").forEach { key ->
            assertFalse("Request leaked Kotlin property name '$key'.", body.containsKey(key))
        }
    }

    @Test
    fun responseFormatSerializesAsTypeObject() {
        val body = encode(sampleRequest(), wireJson)

        val format = body["response_format"]!!.jsonObject

        assertEquals("json_object", format["type"]!!.jsonPrimitive.content)
        assertEquals(setOf("type"), format.keys)
    }

    @Test
    fun valuesRoundTripUnchanged() {
        val body = encode(sampleRequest(), wireJson)

        assertEquals("qwen-test-model", body["model"]!!.jsonPrimitive.content)
        assertEquals("false", body["enable_thinking"]!!.jsonPrimitive.content)
        assertEquals(0.62, body["temperature"]!!.jsonPrimitive.content.toDouble(), 0.0001)
        assertEquals(321, body["max_tokens"]!!.jsonPrimitive.content.toInt())
    }

    @Test
    fun messagesKeepRoleAndContentInOrder() {
        val messages = encode(sampleRequest(), wireJson)["messages"]!!.jsonArray

        assertEquals(2, messages.size)
        assertEquals("system", messages[0].jsonObject["role"]!!.jsonPrimitive.content)
        assertEquals("Du bist Emil.", messages[0].jsonObject["content"]!!.jsonPrimitive.content)
        assertEquals("user", messages[1].jsonObject["role"]!!.jsonPrimitive.content)
        assertEquals("Hallo!", messages[1].jsonObject["content"]!!.jsonPrimitive.content)
    }

    @Test
    fun defaultJsonOmitsDefaultValuedFields_whichIsWhyEncodeDefaultsMatters() {
        // Characterizes kotlinx.serialization: with encodeDefaults=false,
        // enableThinking=false (the declared default) is not written.
        val body = encode(sampleRequest(), Json)

        assertFalse(
            "With default Json settings enable_thinking is omitted. " +
                "If the backend needs it explicitly, the app Json must set encodeDefaults=true.",
            body.containsKey("enable_thinking")
        )
        assertTrue(body.containsKey("model"))
        assertTrue(body.containsKey("messages"))
    }

    // ---------------- response parsing ----------------

    @Test
    fun parsesTypicalCompatibleResponse() {
        val raw =
            """
            {
              "id": "chatcmpl-1",
              "object": "chat.completion",
              "created": 1700000000,
              "model": "qwen-test-model",
              "choices": [
                {
                  "index": 0,
                  "message": {"role": "assistant", "content": "{\"reply\":\"Hallo\"}"},
                  "finish_reason": "stop"
                }
              ],
              "usage": {
                "prompt_tokens": 12,
                "completion_tokens": 5,
                "total_tokens": 17,
                "prompt_tokens_details": {"cached_tokens": 3}
              }
            }
            """.trimIndent()

        val response =
            lenientJson.decodeFromString(
                QwenChatCompletionResponse.serializer(),
                raw
            )

        assertEquals("chatcmpl-1", response.id)
        assertEquals(1, response.choices.size)
        assertEquals("assistant", response.choices[0].message.role)
        assertEquals("{\"reply\":\"Hallo\"}", response.choices[0].message.content)
        assertEquals("stop", response.choices[0].finishReason)
        assertEquals(17, response.usage!!.totalTokens)
        assertEquals(3, response.usage!!.promptTokenDetails!!.cachedTokens)
    }

    @Test
    fun parsesMinimalResponseWithoutUsageOrId() {
        val raw =
            """{"choices":[{"message":{"role":"assistant","content":"Hi"}}]}"""

        val response =
            lenientJson.decodeFromString(
                QwenChatCompletionResponse.serializer(),
                raw
            )

        assertNull(response.id)
        assertNull(response.usage)
        assertEquals("Hi", response.choices.single().message.content)
    }

    @Test
    fun parsesResponseWithNullContent() {
        val raw =
            """{"choices":[{"message":{"role":"assistant","content":null}}]}"""

        val response =
            lenientJson.decodeFromString(
                QwenChatCompletionResponse.serializer(),
                raw
            )

        assertNull(response.choices.single().message.content)
    }

    @Test
    fun missingChoicesParsesAsEmptyList() {
        val response =
            lenientJson.decodeFromString(
                QwenChatCompletionResponse.serializer(),
                """{"id":"x"}"""
            )

        assertTrue(response.choices.isEmpty())
    }
}
