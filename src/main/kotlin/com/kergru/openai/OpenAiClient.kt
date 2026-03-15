package com.kergru.openai

import com.kergru.config.OpenAiConfig
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class ChatMessage(
    val role: String,
    val content: String
)

@Serializable
data class OpenAiRequest(
    val model: String,
    val messages: List<ChatMessage>
)

@Serializable
data class OpenAiResponse(
    val choices: List<Choice>
) {
    @Serializable
    data class Choice(
        val message: Message
    )

    @Serializable
    data class Message(
        val content: String
    )
}

class OpenAiClient(
    private val config: OpenAiConfig
) {
    private val client = HttpClient {
        install(ContentNegotiation) {
            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    prettyPrint = false
                }
            )
        }

        defaultRequest {
            headers.append(HttpHeaders.Authorization, "Bearer ${config.apiKey}")
            headers.append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
        }
    }

    suspend fun ask(prompt: String, model: String): String {
        require(prompt.isNotBlank()) { "Prompt should not be empty." }

        val response = client.post("https://api.openai.com/v1/chat/completions") {
            setBody(
                OpenAiRequest(
                    model = model,
                    messages = listOf(
                        ChatMessage(
                            role = "user",
                            content = prompt
                        )
                    )
                )
            )
        }

        if (!response.status.isSuccess()) {
            throw IllegalStateException(
                "OpenAI API error (${response.status.value}): ${response.bodyAsText()}"
            )
        }

        val body: OpenAiResponse = response.body()
        return body.choices.firstOrNull()?.message?.content ?: "No answer received."
    }
}
