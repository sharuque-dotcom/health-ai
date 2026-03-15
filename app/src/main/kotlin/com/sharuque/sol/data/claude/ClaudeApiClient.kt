package com.sharuque.sol.data.claude

import com.sharuque.sol.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ClaudeApiClient @Inject constructor(
    private val httpClient: OkHttpClient
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    companion object {
        private const val BASE_URL = "https://api.anthropic.com/v1"
        private const val MODEL = "claude-sonnet-4-6"
        private const val MAX_TOKENS = 4096
        private const val API_VERSION = "2023-06-01"
    }

    /**
     * Send a message to Claude and receive a streaming response.
     * Yields text tokens as they arrive for a real-time feel.
     */
    fun sendMessageStream(
        systemPrompt: String,
        messages: List<ClaudeMessage>,
        tools: List<ClaudeTool> = emptyList()
    ): Flow<StreamEvent> = flow {
        val requestBody = ClaudeRequest(
            model = MODEL,
            maxTokens = MAX_TOKENS,
            system = systemPrompt,
            messages = messages,
            tools = tools.ifEmpty { null },
            stream = true
        )

        val request = Request.Builder()
            .url("$BASE_URL/messages")
            .post(json.encodeToString(requestBody).toRequestBody("application/json".toMediaType()))
            .header("x-api-key", BuildConfig.CLAUDE_API_KEY)
            .header("anthropic-version", API_VERSION)
            .header("content-type", "application/json")
            .build()

        val response = httpClient.newCall(request).execute()
        if (!response.isSuccessful) {
            throw IOException("Claude API error: ${response.code} ${response.body?.string()}")
        }

        response.body?.source()?.let { source ->
            val buffer = okio.Buffer()
            while (!source.exhausted()) {
                source.read(buffer, 8192)
                val chunk = buffer.readUtf8()
                chunk.lines()
                    .filter { it.startsWith("data: ") }
                    .map { it.removePrefix("data: ").trim() }
                    .filter { it.isNotEmpty() && it != "[DONE]" }
                    .forEach { dataLine ->
                        try {
                            val event = json.decodeFromString<StreamChunk>(dataLine)
                            when (event.type) {
                                "content_block_delta" -> {
                                    event.delta?.text?.let { text ->
                                        emit(StreamEvent.TextDelta(text))
                                    }
                                }
                                "content_block_start" -> {
                                    if (event.contentBlock?.type == "tool_use") {
                                        emit(StreamEvent.ToolUseStart(
                                            event.contentBlock.name ?: "",
                                            event.contentBlock.id ?: ""
                                        ))
                                    }
                                }
                                "message_stop" -> emit(StreamEvent.Done)
                            }
                        } catch (e: Exception) {
                            // Skip malformed chunks
                        }
                    }
            }
        }
    }

    /**
     * Non-streaming message for background agent work.
     */
    suspend fun sendMessage(
        systemPrompt: String,
        messages: List<ClaudeMessage>,
        tools: List<ClaudeTool> = emptyList()
    ): ClaudeResponse {
        val requestBody = ClaudeRequest(
            model = MODEL,
            maxTokens = MAX_TOKENS,
            system = systemPrompt,
            messages = messages,
            tools = tools.ifEmpty { null },
            stream = false
        )

        val request = Request.Builder()
            .url("$BASE_URL/messages")
            .post(json.encodeToString(requestBody).toRequestBody("application/json".toMediaType()))
            .header("x-api-key", BuildConfig.CLAUDE_API_KEY)
            .header("anthropic-version", API_VERSION)
            .build()

        val response = httpClient.newCall(request).execute()
        val body = response.body?.string() ?: throw IOException("Empty response")
        if (!response.isSuccessful) throw IOException("Claude API error: ${response.code} $body")

        return json.decodeFromString(body)
    }
}

// ─── Sealed Events ────────────────────────────────────────────────────────────

sealed class StreamEvent {
    data class TextDelta(val text: String) : StreamEvent()
    data class ToolUseStart(val toolName: String, val toolId: String) : StreamEvent()
    data object Done : StreamEvent()
}

// ─── Request/Response Models ──────────────────────────────────────────────────

@Serializable
data class ClaudeMessage(
    val role: String,
    val content: String
)

@Serializable
data class ClaudeTool(
    val name: String,
    val description: String,
    @SerialName("input_schema") val inputSchema: ToolSchema
)

@Serializable
data class ToolSchema(
    val type: String = "object",
    val properties: Map<String, ToolProperty> = emptyMap(),
    val required: List<String> = emptyList()
)

@Serializable
data class ToolProperty(
    val type: String,
    val description: String? = null,
    val enum: List<String>? = null
)

@Serializable
private data class ClaudeRequest(
    val model: String,
    @SerialName("max_tokens") val maxTokens: Int,
    val system: String,
    val messages: List<ClaudeMessage>,
    val tools: List<ClaudeTool>? = null,
    val stream: Boolean = false
)

@Serializable
data class ClaudeResponse(
    val id: String,
    val type: String,
    val role: String,
    val content: List<ContentBlock>,
    val model: String,
    @SerialName("stop_reason") val stopReason: String? = null
)

@Serializable
data class ContentBlock(
    val type: String,
    val text: String? = null,
    val name: String? = null,
    val id: String? = null,
    val input: kotlinx.serialization.json.JsonElement? = null
)

@Serializable
private data class StreamChunk(
    val type: String,
    val delta: StreamDelta? = null,
    val index: Int? = null,
    @SerialName("content_block") val contentBlock: ContentBlock? = null
)

@Serializable
private data class StreamDelta(
    val type: String? = null,
    val text: String? = null
)
